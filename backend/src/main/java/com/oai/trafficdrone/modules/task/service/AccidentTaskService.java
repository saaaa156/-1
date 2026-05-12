package com.oai.trafficdrone.modules.task.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import com.oai.trafficdrone.modules.drone.mapper.DroneInfoMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneMissionMapper;
import com.oai.trafficdrone.modules.task.dto.CreateTaskRequest;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.mapper.AccidentTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 【文件16-3：AccidentTaskService.java — 事故任务服务】
 *
 * 核心业务逻辑：创建任务、查询任务、自动调度无人机、手动指派无人机。
 *
 * 自动调度算法：
 *   1. 查询所有空闲（IDLE/READY）的无人机，按电量降序排列
 *   2. 计算每架无人机与事故地点的距离（简化为欧几里得距离）
 *   3. 选择距离最近的无人机进行分配
 *
 * Redis 缓存：
 *   任务状态和无人机状态会缓存到 Redis，用于快速查询和实时展示
 */
@Service
@RequiredArgsConstructor
public class AccidentTaskService {

    private final AccidentTaskMapper accidentTaskMapper;
    private final DroneInfoMapper droneInfoMapper;
    private final DroneMissionMapper droneMissionMapper;
    private final StringRedisTemplate stringRedisTemplate; // Redis 操作模板

    /**
     * 创建事故任务
     *
     * 处理流程：
     *   1. 生成任务编号（AC + 时间戳）
     *   2. 设置初始状态为 NEW，调度方式为 PENDING
     *   3. 插入数据库
     *   4. 缓存任务状态到 Redis
     *
     * @param request    前端传来的任务信息
     * @param reporterId 报案交警的用户ID（从 JWT Token 中获取）
     * @return 创建的任务对象（包含自动生成的 id 和 taskNo）
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentTask create(CreateTaskRequest request, Long reporterId) {
        AccidentTask task = new AccidentTask();
        task.setTaskNo("AC" + System.currentTimeMillis()); // 生成唯一任务编号
        task.setReporterId(reporterId);
        task.setAccidentTime(request.getAccidentTime());
        task.setLicensePlate(request.getLicensePlate());
        task.setAccidentType(request.getAccidentType());
        task.setLocationName(request.getLocationName());
        task.setLongitude(request.getLongitude());
        task.setLatitude(request.getLatitude());
        task.setDescription(request.getDescription());
        task.setStatus("NEW");           // 初始状态：新建
        task.setDispatchMode("PENDING"); // 初始调度方式：待调度
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        accidentTaskMapper.insert(task);
        cacheTaskStatus(task.getId(), task.getStatus()); // 缓存到 Redis
        return task;
    }

    /** 查询所有任务列表（按ID倒序，最新的在前面） */
    public List<AccidentTask> list() {
        return accidentTaskMapper.selectList(new LambdaQueryWrapper<AccidentTask>().orderByDesc(AccidentTask::getId));
    }

    /** 查询任务详情，不存在则抛出异常 */
    public AccidentTask detail(Long id) {
        AccidentTask task = accidentTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("事故任务不存在");
        }
        return task;
    }

    /**
     * 自动调度无人机
     *
     * 算法：选择距离事故地点最近的空闲无人机
     *   1. 查询所有状态为 IDLE 或 READY 的无人机
     *   2. 按电量降序排列（优先选择电量充足的）
     *   3. 计算与事故地点的距离，选择最近的
     *   4. 调用 assign() 完成分配
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentTask autoDispatch(Long taskId) {
        AccidentTask task = detail(taskId);
        // 查询空闲无人机，按电量降序
        List<DroneInfo> drones = droneInfoMapper.selectList(new LambdaQueryWrapper<DroneInfo>()
                .in(DroneInfo::getStatus, List.of("IDLE", "READY"))
                .orderByDesc(DroneInfo::getBatteryLevel));
        if (drones.isEmpty()) {
            throw new BusinessException("当前无可调度无人机");
        }
        // 选择距离最近的无人机
        DroneInfo target = drones.stream()
                .min(Comparator.comparingDouble(drone -> distance(task.getLongitude(), task.getLatitude(), drone.getLongitude(), drone.getLatitude())))
                .orElseThrow(() -> new BusinessException("无人机自动调度失败"));
        return assign(task, target, "AUTO");
    }

    /**
     * 手动指派无人机
     * 操作员在前端选择具体的无人机进行指派
     */
    @Transactional(rollbackFor = Exception.class)
    public AccidentTask manualAssign(Long taskId, Long droneId) {
        AccidentTask task = detail(taskId);
        DroneInfo drone = droneInfoMapper.selectById(droneId);
        if (drone == null) {
            throw new BusinessException("无人机不存在");
        }
        return assign(task, drone, "MANUAL");
    }

    /**
     * 执行无人机分配（自动调度和手动指派的公共逻辑）
     *
     * 处理流程：
     *   1. 更新任务：设置分配的无人机ID、调度方式、状态改为 DISPATCHED
     *   2. 创建飞行任务（DroneMission）：记录任务-无人机-操作员的关联
     *   3. 更新无人机状态为 READY（准备起飞）
     *   4. 缓存任务状态和无人机状态到 Redis
     */
    private AccidentTask assign(AccidentTask task, DroneInfo drone, String mode) {
        // 更新任务
        task.setAssignedDroneId(drone.getId());
        task.setDispatchMode(mode);
        task.setStatus("DISPATCHED");
        task.setUpdatedAt(LocalDateTime.now());
        accidentTaskMapper.updateById(task);

        // 创建飞行任务
        DroneMission mission = new DroneMission();
        mission.setTaskId(task.getId());
        mission.setDroneId(drone.getId());
        mission.setOperatorId(drone.getOperatorId());
        mission.setMissionType("EVIDENCE_COLLECTION"); // 任务类型：证据采集
        mission.setRouteJson("[]");                     // 飞行路线（待规划）
        mission.setCommandJson("{\"mode\":\"" + mode + "\"}"); // 指令参数
        mission.setStatus("ASSIGNED");                  // 飞行任务状态：已分配
        mission.setResponseSeconds(120);                // 预计响应时间（秒）
        mission.setCreatedAt(LocalDateTime.now());
        droneMissionMapper.insert(mission);

        // 更新无人机状态
        drone.setStatus("READY");
        drone.setLastHeartbeatAt(LocalDateTime.now());
        droneInfoMapper.updateById(drone);

        // 缓存到 Redis
        cacheTaskStatus(task.getId(), task.getStatus());
        stringRedisTemplate.opsForValue().set("drone:status:" + drone.getId(), drone.getStatus());
        return task;
    }

    /** 缓存任务状态到 Redis，key 格式：task:status:{taskId} */
    private void cacheTaskStatus(Long taskId, String status) {
        stringRedisTemplate.opsForValue().set("task:status:" + taskId, status);
    }

    /**
     * 计算两点之间的距离（简化版，使用欧几里得距离的平方）
     * 在小范围内（同一城市）足够用于比较远近
     * 精确计算应使用 Haversine 公式
     */
    private double distance(Double lng1, Double lat1, Double lng2, Double lat2) {
        double dx = lng1 - lng2;
        double dy = lat1 - lat2;
        return dx * dx + dy * dy;
    }
}
