package com.oai.trafficdrone.modules.drone.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.integration.drone.DroneGateway;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import com.oai.trafficdrone.modules.drone.entity.DroneTelemetry;
import com.oai.trafficdrone.modules.drone.mapper.DroneInfoMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneMissionMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneTelemetryMapper;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.mapper.AccidentTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 无人机服务层 — 无人机远程控制与数据采集的核心业务逻辑
 *
 * 本类是无人机模块的核心服务，负责：
 * 1. 查询无人机列表和状态信息
 * 2. 接收并转发控制指令到无人机（通过 DroneGateway）
 * 3. 根据指令类型更新无人机状态、电量、心跳时间
 * 4. 联动更新飞行任务（DroneMission）和事故任务（AccidentTask）的状态
 * 5. 记录遥测数据（DroneTelemetry）
 * 6. 同步状态到 Redis 缓存
 *
 * 【核心设计思想】
 * "指令驱动状态流转"：每次操作员下发指令，系统会自动完成一系列联动操作：
 * 指令下发 → 无人机状态更新 → 电量扣减 → 心跳刷新 → Redis同步
 *          → 飞行任务状态更新 → 事故任务状态更新 → 遥测数据记录
 * 这种设计确保了数据的一致性和完整性。
 *
 * 【依赖注入】
 * 使用 @RequiredArgsConstructor（Lombok）自动生成构造函数，
 * Spring 通过构造函数注入所有 final 字段的依赖。
 *
 * @author TrafficDrone
 */
@Service            // Spring注解：标记为服务层Bean，由Spring容器管理
@RequiredArgsConstructor  // Lombok注解：为所有final字段生成构造函数，实现依赖注入
public class DroneService {

    /** 无人机信息Mapper，操作 drone_info 表 */
    private final DroneInfoMapper droneInfoMapper;

    /** 飞行任务Mapper，操作 drone_mission 表 */
    private final DroneMissionMapper droneMissionMapper;

    /** 遥测数据Mapper，操作 drone_telemetry 表 */
    private final DroneTelemetryMapper droneTelemetryMapper;

    /** 事故任务Mapper，操作 accident_task 表（用于联动更新任务状态） */
    private final AccidentTaskMapper accidentTaskMapper;

    /** 无人机通信网关（策略模式接口），当前注入的是 MockDroneGateway 模拟实现 */
    private final DroneGateway droneGateway;

    /** Redis操作模板，用于缓存无人机状态和任务状态 */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 查询所有无人机列表
     *
     * 按ID升序返回系统中所有注册的无人机信息。
     * 前端无人机控制台页面加载时调用，用于展示无人机列表供操作员选择。
     *
     * 【对应接口】GET /api/drones
     *
     * @return 无人机信息列表，按ID升序排列
     */
    public List<DroneInfo> list() {
        return droneInfoMapper.selectList(new LambdaQueryWrapper<DroneInfo>().orderByAsc(DroneInfo::getId));
    }

    /**
     * 查询单架无人机的详细状态
     *
     * 返回无人机的基本信息 + Redis缓存中的实时状态。
     * 前端选择某架无人机后调用，用于展示详细的状态面板。
     *
     * 【Redis缓存说明】
     * key格式：drone:status:{droneId}
     * value：无人机当前状态字符串（如 FLYING、IDLE）
     * 缓存的目的是提供更快的状态查询，避免频繁查库。
     * 在高并发场景下，多个前端页面同时查询状态时，Redis能显著降低数据库压力。
     *
     * 【对应接口】GET /api/drones/{droneId}/status
     *
     * @param droneId 无人机ID
     * @return 包含无人机详细信息和缓存状态的Map
     */
    public Map<String, Object> status(Long droneId) {
        // 从数据库查询无人机信息（不存在则抛出异常）
        DroneInfo drone = getDrone(droneId);

        // 构建响应数据Map
        Map<String, Object> result = new HashMap<>();
        result.put("id", drone.getId());
        result.put("droneCode", drone.getDroneCode());
        result.put("name", drone.getName());
        result.put("model", drone.getModel());
        result.put("status", drone.getStatus());                    // 数据库中的状态
        result.put("batteryLevel", drone.getBatteryLevel());
        result.put("longitude", drone.getLongitude());
        result.put("latitude", drone.getLatitude());
        result.put("lastHeartbeatAt", drone.getLastHeartbeatAt());
        // 从Redis读取缓存的状态（可能比数据库更新更快）
        result.put("cachedStatus", stringRedisTemplate.opsForValue().get("drone:status:" + droneId));
        return result;
    }

    /**
     * 发送控制指令到无人机（核心方法）
     *
     * 这是无人机模块最核心的方法，实现了"指令驱动状态流转"的完整逻辑。
     * 使用 @Transactional 确保所有数据库操作在同一事务中，任何一步失败都会回滚。
     *
     * 【完整执行流程】
     * 1. 校验无人机是否存在
     * 2. 通过 DroneGateway 发送指令到无人机（模拟模式下直接返回成功）
     * 3. 根据指令类型计算无人机的下一个状态（nextStatus方法）
     * 4. 扣减电量（每次指令消耗1%，最低不低于5%）
     * 5. 刷新心跳时间为当前时间
     * 6. 更新数据库中的无人机信息
     * 7. 同步新状态到Redis缓存
     * 8. 联动更新飞行任务状态（updateMissionByCommand方法）
     * 9. 插入一条遥测数据记录（insertTelemetry方法）
     * 10. 返回指令执行结果（包含更新后的状态和电量）
     *
     * 【对应接口】POST /api/drones/{droneId}/command
     * 【权限要求】drone:control（仅无人机操作员和管理员可调用）
     *
     * @param droneId 目标无人机ID
     * @param command 控制指令（TAKEOFF/HOVER/ORBIT/RETURN_HOME/LAND）
     * @return 指令执行结果，包含 droneId、command、success、status、batteryLevel 等字段
     */
    @Transactional(rollbackFor = Exception.class)  // 开启事务，任何异常都回滚
    public Map<String, Object> sendCommand(Long droneId, String command) {
        // 第1步：校验无人机存在性
        DroneInfo drone = getDrone(droneId);

        // 第2步：通过网关发送指令（模拟模式下直接返回成功）
        Map<String, Object> response = droneGateway.sendCommand(droneId, command);

        // 第3步：根据指令计算新状态，并更新无人机信息
        drone.setStatus(nextStatus(command, drone.getStatus()));
        // 第4步：扣减电量，每次指令消耗1%，最低保持5%（防止电量为负数）
        drone.setBatteryLevel(Math.max(5, (drone.getBatteryLevel() == null ? 100 : drone.getBatteryLevel()) - 1));
        // 第5步：刷新心跳时间
        drone.setLastHeartbeatAt(LocalDateTime.now());
        // 第6步：持久化到数据库
        droneInfoMapper.updateById(drone);
        // 第7步：同步状态到Redis（key: drone:status:{id}）
        stringRedisTemplate.opsForValue().set("drone:status:" + droneId, drone.getStatus());

        // 第8步：联动更新飞行任务和事故任务的状态
        updateMissionByCommand(droneId, command);
        // 第9步：记录遥测数据
        insertTelemetry(drone);

        // 第10步：在网关响应基础上追加更新后的状态和电量，返回给前端
        response.put("status", drone.getStatus());
        response.put("batteryLevel", drone.getBatteryLevel());
        return response;
    }

    /**
     * 插入一条遥测数据记录
     *
     * 每次执行指令后调用，记录无人机当前的飞行参数。
     * 在模拟模式下，高度和速度使用固定值（32.0米、8.5m/s）。
     * 真实场景中这些数据应从无人机SDK实时获取。
     *
     * @param drone 当前无人机信息（包含最新的位置、电量、状态）
     */
    private void insertTelemetry(DroneInfo drone) {
        DroneTelemetry telemetry = new DroneTelemetry();
        telemetry.setDroneId(drone.getId());
        telemetry.setBatteryLevel(drone.getBatteryLevel());
        telemetry.setAltitude(32.0);                    // 模拟高度：32米
        telemetry.setSpeed(8.5);                         // 模拟速度：8.5m/s
        telemetry.setLongitude(drone.getLongitude());     // 使用无人机当前经度
        telemetry.setLatitude(drone.getLatitude());       // 使用无人机当前纬度
        telemetry.setFlightStatus(drone.getStatus());     // 记录当前飞行状态
        telemetry.setCollectedAt(LocalDateTime.now());    // 采集时间为当前时间
        droneTelemetryMapper.insert(telemetry);           // 插入数据库
    }

    /**
     * 根据指令类型联动更新飞行任务和事故任务的状态
     *
     * 这是实现"任务下发—飞行控制—证据回传—报告生成"全流程闭环的关键方法。
     * 通过指令类型自动推进任务状态，无需操作员手动更新。
     *
     * 【状态联动规则】
     * - TAKEOFF/HOVER/ORBIT 指令：
     *   飞行任务 → IN_PROGRESS，事故任务 → IN_PROGRESS
     *   如果是首次起飞，记录 takeoffAt 时间
     *
     * - RETURN_HOME/LAND 指令：
     *   飞行任务 → COMPLETED，事故任务 → COMPLETED
     *   记录 finishedAt 时间，同步任务状态到Redis
     *
     * @param droneId 无人机ID
     * @param command 控制指令
     */
    private void updateMissionByCommand(Long droneId, String command) {
        // 查询该无人机最新的飞行任务（按ID倒序取第一条）
        DroneMission mission = droneMissionMapper.selectOne(new LambdaQueryWrapper<DroneMission>()
                .eq(DroneMission::getDroneId, droneId)
                .orderByDesc(DroneMission::getId)
                .last("limit 1"));

        // 如果没有关联的飞行任务，直接返回（可能是测试指令）
        if (mission == null) {
            return;
        }

        // 起飞/悬停/环绕指令 → 任务进入执行中状态
        if (List.of("TAKEOFF", "HOVER", "ORBIT").contains(command)) {
            mission.setStatus("IN_PROGRESS");
            // 首次起飞时记录起飞时间
            if (mission.getTakeoffAt() == null) {
                mission.setTakeoffAt(LocalDateTime.now());
            }
            droneMissionMapper.updateById(mission);

            // 联动更新事故任务状态为"执行中"
            AccidentTask task = accidentTaskMapper.selectById(mission.getTaskId());
            if (task != null) {
                task.setStatus("IN_PROGRESS");
                task.setUpdatedAt(LocalDateTime.now());
                accidentTaskMapper.updateById(task);
            }
        }

        // 返航/降落指令 → 任务完成
        if (List.of("RETURN_HOME", "LAND").contains(command)) {
            mission.setStatus("COMPLETED");
            mission.setFinishedAt(LocalDateTime.now());  // 记录完成时间
            droneMissionMapper.updateById(mission);

            // 联动更新事故任务状态为"已完成"，并同步到Redis
            AccidentTask task = accidentTaskMapper.selectById(mission.getTaskId());
            if (task != null) {
                task.setStatus("COMPLETED");
                task.setUpdatedAt(LocalDateTime.now());
                accidentTaskMapper.updateById(task);
                // 同步任务状态到Redis缓存（key: task:status:{id}）
                stringRedisTemplate.opsForValue().set("task:status:" + task.getId(), task.getStatus());
            }
        }
    }

    /**
     * 根据指令类型计算无人机的下一个状态
     *
     * 使用 Java 17 的 switch 表达式（增强switch），简洁地实现状态映射。
     * 如果收到未知指令，保持当前状态不变。
     *
     * 【状态映射表】
     * TAKEOFF     → FLYING（飞行中）
     * HOVER       → HOVERING（悬停中）
     * ORBIT       → ORBITING（环绕拍摄中）
     * RETURN_HOME → RETURNING（返航中）
     * LAND        → IDLE（空闲，可接受新任务）
     *
     * @param command       控制指令
     * @param currentStatus 当前状态（未知指令时返回此值）
     * @return 新的无人机状态
     */
    private String nextStatus(String command, String currentStatus) {
        return switch (command) {
            case "TAKEOFF" -> "FLYING";       // 起飞 → 飞行中
            case "HOVER" -> "HOVERING";       // 悬停指令 → 悬停中
            case "ORBIT" -> "ORBITING";       // 环绕拍摄 → 环绕中
            case "RETURN_HOME" -> "RETURNING"; // 返航 → 返航中
            case "LAND" -> "IDLE";            // 降落 → 空闲（可接受新任务）
            default -> currentStatus;          // 未知指令 → 保持当前状态
        };
    }

    /**
     * 根据ID获取无人机信息（内部工具方法）
     *
     * 封装了"查询+空值校验"的通用逻辑，避免在多个方法中重复编写。
     * 如果无人机不存在，抛出 BusinessException，由全局异常处理器返回友好错误信息。
     *
     * @param droneId 无人机ID
     * @return 无人机信息实体
     * @throws BusinessException 当无人机不存在时抛出
     */
    private DroneInfo getDrone(Long droneId) {
        DroneInfo drone = droneInfoMapper.selectById(droneId);
        if (drone == null) {
            throw new BusinessException("无人机不存在");
        }
        return drone;
    }
}
