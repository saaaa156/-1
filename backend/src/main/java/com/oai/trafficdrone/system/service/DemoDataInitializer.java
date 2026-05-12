
package com.oai.trafficdrone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import com.oai.trafficdrone.modules.drone.entity.DroneTelemetry;
import com.oai.trafficdrone.modules.drone.mapper.DroneInfoMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneMissionMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneTelemetryMapper;
import com.oai.trafficdrone.modules.evidence.entity.EvidenceFile;
import com.oai.trafficdrone.modules.evidence.mapper.EvidenceFileMapper;
import com.oai.trafficdrone.modules.report.entity.AccidentReport;
import com.oai.trafficdrone.modules.report.entity.ReportApproval;
import com.oai.trafficdrone.modules.report.mapper.AccidentReportMapper;
import com.oai.trafficdrone.modules.report.mapper.ReportApprovalMapper;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.mapper.AccidentTaskMapper;
import com.oai.trafficdrone.system.entity.SysPermission;
import com.oai.trafficdrone.system.entity.SysRole;
import com.oai.trafficdrone.system.entity.SysRolePermission;
import com.oai.trafficdrone.system.entity.SysUser;
import com.oai.trafficdrone.system.entity.SysUserRole;
import com.oai.trafficdrone.system.mapper.SysPermissionMapper;
import com.oai.trafficdrone.system.mapper.SysRoleMapper;
import com.oai.trafficdrone.system.mapper.SysRolePermissionMapper;
import com.oai.trafficdrone.system.mapper.SysUserMapper;
import com.oai.trafficdrone.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 【文件15：DemoDataInitializer.java — 演示数据初始化器】
 *
 * 实现 CommandLineRunner 接口，在 Spring Boot 启动完成后自动执行 run() 方法。
 * 作用：向数据库中插入演示数据，让系统启动后就有可用的测试数据。
 *
 * 初始化顺序（有依赖关系，必须按顺序执行）：
 *   1. initRolesAndPermissions() — 创建角色和权限，建立角色-权限关联
 *   2. initUsers()              — 创建6个演示用户（1管理员+3交警+2操作员）
 *   3. initDrones()             — 创建5架无人机
 *   4. initTasks()              — 创建16个事故任务（覆盖近7天）
 *   5. initMissionsAndTelemetry() — 为任务创建飞行任务和遥测数据
 *   6. initEvidences()          — 为已完成任务创建证据文件
 *   7. initReports()            — 为已完成任务创建事故报告和审批记录
 *
 * 幂等性设计：每个方法都会先检查数据是否已存在，避免重复插入。
 * 使用 selectCount(null) > 0 或 selectOne + null 判断来实现。
 *
 * @Component — 注册为 Spring Bean，启动时自动加载
 * @RequiredArgsConstructor — Lombok 自动注入所有 final 字段（共13个 Mapper + 1个 PasswordEncoder）
 */
@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final DroneInfoMapper droneInfoMapper;
    private final DroneMissionMapper droneMissionMapper;
    private final DroneTelemetryMapper droneTelemetryMapper;
    private final AccidentTaskMapper accidentTaskMapper;
    private final EvidenceFileMapper evidenceFileMapper;
    private final AccidentReportMapper accidentReportMapper;
    private final ReportApprovalMapper reportApprovalMapper;
    private final PasswordEncoder passwordEncoder;

    /** 随机数生成器，固定种子42保证每次生成的数据一致 */
    private final Random random = new Random(42);

    /**
     * Spring Boot 启动完成后自动调用此方法
     * 按依赖顺序初始化所有演示数据
     */
    @Override
    public void run(String... args) {
        initRolesAndPermissions();
        initUsers();
        initDrones();
        initTasks();
        initMissionsAndTelemetry();
        initEvidences();
        initReports();
    }

    // ==================== 第1步：初始化角色与权限 ====================

    /**
     * 初始化 RBAC 权限数据
     *
     * 创建3个角色：ADMIN、TRAFFIC_POLICE、DRONE_OPERATOR
     * 创建8个权限：task:create、task:dispatch、drone:control、evidence:upload、
     *             report:edit、report:approve、stats:view、user:manage
     *
     * 角色-权限分配：
     *   ADMIN（管理员）：拥有全部8个权限
     *   TRAFFIC_POLICE（交警）：task:create, task:dispatch, evidence:upload, report:edit, report:approve, stats:view
     *   DRONE_OPERATOR（操作员）：drone:control, evidence:upload, stats:view
     */
    private void initRolesAndPermissions() {
        Map<String, String> roleMap = Map.of(
                "ADMIN", "管理员",
                "TRAFFIC_POLICE", "交警",
                "DRONE_OPERATOR", "无人机操作员"
        );
        roleMap.forEach((code, name) -> {
            if (sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, code).last("limit 1")) == null) {
                SysRole role = new SysRole();
                role.setCode(code);
                role.setName(name);
                role.setRemark(name + "角色");
                sysRoleMapper.insert(role);
            }
        });

        Map<String, String> permissionMap = new LinkedHashMap<>();
        permissionMap.put("task:create", "创建事故任务");
        permissionMap.put("task:dispatch", "调度无人机");
        permissionMap.put("drone:control", "控制无人机");
        permissionMap.put("evidence:upload", "上传证据");
        permissionMap.put("report:edit", "编辑报告");
        permissionMap.put("report:approve", "审批报告");
        permissionMap.put("stats:view", "查看统计");
        permissionMap.put("user:manage", "管理用户");

        permissionMap.forEach((code, name) -> {
            if (sysPermissionMapper.selectOne(new LambdaQueryWrapper<SysPermission>().eq(SysPermission::getCode, code).last("limit 1")) == null) {
                SysPermission permission = new SysPermission();
                permission.setCode(code);
                permission.setName(name);
                permission.setHttpMethod("*");
                permission.setApiPath("*");
                sysPermissionMapper.insert(permission);
            }
        });

        bindRolePermissions("ADMIN", List.of("task:create", "task:dispatch", "drone:control", "evidence:upload", "report:edit", "report:approve", "stats:view", "user:manage"));
        bindRolePermissions("TRAFFIC_POLICE", List.of("task:create", "task:dispatch", "evidence:upload", "report:edit", "report:approve", "stats:view"));
        bindRolePermissions("DRONE_OPERATOR", List.of("drone:control", "evidence:upload", "stats:view"));
    }

    /**
     * 绑定角色与权限的关联关系
     * 先查角色和权限是否存在，再检查关联是否已存在，避免重复插入
     */
    private void bindRolePermissions(String roleCode, List<String> permissionCodes) {
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, roleCode).last("limit 1"));
        if (role == null) return;
        for (String permissionCode : permissionCodes) {
            SysPermission permission = sysPermissionMapper.selectOne(new LambdaQueryWrapper<SysPermission>()
                    .eq(SysPermission::getCode, permissionCode).last("limit 1"));
            if (permission == null) continue;
            SysRolePermission exists = sysRolePermissionMapper.selectOne(new LambdaQueryWrapper<SysRolePermission>()
                    .eq(SysRolePermission::getRoleId, role.getId())
                    .eq(SysRolePermission::getPermissionId, permission.getId())
                    .last("limit 1"));
            if (exists == null) {
                SysRolePermission relation = new SysRolePermission();
                relation.setRoleId(role.getId());
                relation.setPermissionId(permission.getId());
                sysRolePermissionMapper.insert(relation);
            }
        }
    }

    // ==================== 第2步：初始化用户 ====================

    /**
     * 创建6个演示用户
     *
     * | 用户名     | 密码         | 角色            | 部门         |
     * |-----------|-------------|-----------------|-------------|
     * | admin     | admin123    | ADMIN           | 指挥中心      |
     * | police1   | police123   | TRAFFIC_POLICE  | 事故处理大队   |
     * | police2   | police123   | TRAFFIC_POLICE  | 交通巡逻支队   |
     * | police3   | police123   | TRAFFIC_POLICE  | 高速公路大队   |
     * | operator1 | operator123 | DRONE_OPERATOR  | 无人机中队    |
     * | operator2 | operator123 | DRONE_OPERATOR  | 无人机中队    |
     */
    private void initUsers() {
        createUserIfAbsent("admin", "admin123", "系统管理员", "13800000001", "ADMIN", "指挥中心");
        createUserIfAbsent("police1", "police123", "张建国", "13800000002", "TRAFFIC_POLICE", "事故处理大队");
        createUserIfAbsent("police2", "police123", "李明辉", "13800000003", "TRAFFIC_POLICE", "交通巡逻支队");
        createUserIfAbsent("police3", "police123", "王晓峰", "13800000004", "TRAFFIC_POLICE", "高速公路大队");
        createUserIfAbsent("operator1", "operator123", "陈飞宇", "13800000005", "DRONE_OPERATOR", "无人机中队");
        createUserIfAbsent("operator2", "operator123", "刘天翔", "13800000006", "DRONE_OPERATOR", "无人机中队");
    }

    /**
     * 创建用户（如果不存在）
     * 同时创建用户-角色关联，实现幂等性
     */
    private void createUserIfAbsent(String username, String password, String realName, String phone, String roleCode, String deptName) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username).last("limit 1"));
        if (user == null) {
            user = new SysUser();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRealName(realName);
            user.setPhone(phone);
            user.setDeptName(deptName);
            user.setStatus(1);
            user.setCreatedAt(LocalDateTime.now().minusDays(random.nextInt(30)));
            user.setUpdatedAt(LocalDateTime.now());
            sysUserMapper.insert(user);
        }
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, roleCode).last("limit 1"));
        if (role != null) {
            SysUserRole relation = sysUserRoleMapper.selectOne(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getUserId, user.getId())
                    .eq(SysUserRole::getRoleId, role.getId())
                    .last("limit 1"));
            if (relation == null) {
                relation = new SysUserRole();
                relation.setUserId(user.getId());
                relation.setRoleId(role.getId());
                sysUserRoleMapper.insert(relation);
            }
        }
    }

    // ==================== 第3步：初始化无人机 ====================

    /**
     * 创建5架演示无人机
     *
     * | 编号           | 名称     | 型号            | 操作员     | 状态        |
     * |---------------|---------|-----------------|-----------|------------|
     * | DJI-M30-001   | 取证一号 | Matrice 30T     | operator1 | IDLE(空闲)  |
     * | DJI-M3E-002   | 取证二号 | Mavic 3E        | operator1 | IDLE       |
     * | DJI-M350-003  | 巡查三号 | Matrice 350 RTK | operator2 | IDLE       |
     * | DJI-M30-004   | 取证四号 | Matrice 30T     | operator2 | IDLE       |
     * | DJI-AIR3-005  | 快巡五号 | Air 3           | operator1 | MAINTENANCE |
     *
     * 每架无人机都有 GPS 坐标（上海市区）、电量、视频流地址等信息
     */
    private void initDrones() {
        if (droneInfoMapper.selectCount(null) > 0) return;
        Long operatorId = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "operator1").last("limit 1")).getId();
        Long operator2Id = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "operator2").last("limit 1")).getId();

        insertDrone("DJI-M30-001", "取证一号", "Matrice 30T", "SN-2024-M30-001", operatorId, "IDLE", 85, 121.4737, 31.2304, "rtmp://live.example.com/drone/dji-m30-001");
        insertDrone("DJI-M3E-002", "取证二号", "Mavic 3E", "SN-2024-M3E-002", operatorId, "IDLE", 72, 121.4800, 31.2350, "rtmp://live.example.com/drone/dji-m3e-002");
        insertDrone("DJI-M350-003", "巡查三号", "Matrice 350 RTK", "SN-2024-M350-003", operator2Id, "IDLE", 93, 121.4600, 31.2200, "rtmp://live.example.com/drone/dji-m350-003");
        insertDrone("DJI-M30-004", "取证四号", "Matrice 30T", "SN-2024-M30-004", operator2Id, "IDLE", 68, 121.5100, 31.2450, "rtmp://live.example.com/drone/dji-m30-004");
        insertDrone("DJI-AIR3-005", "快巡五号", "Air 3", "SN-2024-AIR3-005", operatorId, "MAINTENANCE", 45, 121.4500, 31.2100, "rtmp://live.example.com/drone/dji-air3-005");
    }

    private void insertDrone(String code, String name, String model, String serialNo, Long operatorId, String status, int battery, double lng, double lat, String streamUrl) {
        DroneInfo drone = new DroneInfo();
        drone.setDroneCode(code);
        drone.setName(name);
        drone.setModel(model);
        drone.setSerialNo(serialNo);
        drone.setOperatorId(operatorId);
        drone.setStatus(status);
        drone.setBatteryLevel(battery);
        drone.setLongitude(lng);
        drone.setLatitude(lat);
        drone.setStreamUrl(streamUrl);
        drone.setLastHeartbeatAt(LocalDateTime.now().minusMinutes(random.nextInt(60)));
        drone.setCreatedAt(LocalDateTime.now().minusDays(random.nextInt(60)));
        droneInfoMapper.insert(drone);
    }

    // ==================== 第4步：初始化事故任务 ====================

    /**
     * 创建16个事故任务，覆盖近7天的数据
     *
     * 任务状态分布：
     *   - COMPLETED（已完成）：12个 — 用于生成证据和报告
     *   - IN_PROGRESS（进行中）：1个 — 模拟正在取证
     *   - DISPATCHED（已调度）：1个 — 模拟无人机已派出
     *   - NEW（新建）：1个 — 模拟刚创建的任务
     *
     * 事故类型覆盖：追尾、刮擦、侧翻、多车事故
     * 地点覆盖：上海市各区（浦东、黄浦、闵行、宝山、徐汇等）
     * 调度方式：AUTO（自动调度）、MANUAL（手动指派）
     */
    private void initTasks() {
        if (accidentTaskMapper.selectCount(null) > 0) return;
        SysUser police = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "police1").last("limit 1"));
        SysUser police2 = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "police2").last("limit 1"));
        SysUser police3 = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "police3").last("limit 1"));

        // 今天的任务
        insertTask("AC20260328001", police.getId(), LocalDateTime.now().minusHours(2), "沪A12345", "追尾",
                "浦东新区世纪大道与陆家嘴环路交叉口", 121.5015, 31.2354, "COMPLETED", "AUTO",
                "两车轻微追尾，后车未保持安全距离，前车尾部受损，无人员伤亡。", 0);
        insertTask("AC20260328002", police.getId(), LocalDateTime.now().minusHours(1), "沪B67890", "刮擦",
                "黄浦区南京东路与河南中路交叉口", 121.4826, 31.2365, "IN_PROGRESS", "MANUAL",
                "公交车与小轿车发生刮擦，公交车右侧车身受损，小轿车左侧后视镜损坏。", 0);
        insertTask("AC20260328003", police2.getId(), LocalDateTime.now().minusMinutes(30), "沪C11223", "侧翻",
                "闵行区沪闵路与莲花路交叉口", 121.4318, 31.1542, "DISPATCHED", "AUTO",
                "货车转弯时侧翻，货物散落路面，需紧急取证并疏导交通。", 0);
        insertTask("AC20260328004", police3.getId(), LocalDateTime.now().minusMinutes(10), "沪D44556", "追尾",
                "宝山区逸仙路高架近汶水路匝道", 121.4680, 31.3120, "NEW", "PENDING",
                "三车连环追尾，高架拥堵严重，需无人机高空取证。", 0);

        // 昨天的任务
        insertTask("AC20260327001", police.getId(), LocalDateTime.now().minusDays(1).minusHours(3), "沪E78901", "多车事故",
                "徐汇区中山西路与宜山路交叉口", 121.4285, 31.1876, "COMPLETED", "AUTO",
                "四车连环碰撞，涉及两辆出租车和两辆私家车，多人轻伤。", 1);
        insertTask("AC20260327002", police2.getId(), LocalDateTime.now().minusDays(1).minusHours(5), "沪F23456", "刮擦",
                "杨浦区四平路与大连路交叉口", 121.5120, 31.2680, "COMPLETED", "MANUAL",
                "电动车与小轿车发生刮擦，电动车驾驶员轻微擦伤。", 1);

        // 前天的任务
        insertTask("AC20260326001", police3.getId(), LocalDateTime.now().minusDays(2).minusHours(4), "沪G34567", "追尾",
                "普陀区中山北路与武宁路交叉口", 121.4210, 31.2410, "COMPLETED", "AUTO",
                "雨天路滑导致追尾，两车车损较重，无人员伤亡。", 2);
        insertTask("AC20260326002", police.getId(), LocalDateTime.now().minusDays(2).minusHours(7), "沪H45678", "侧翻",
                "嘉定区嘉松北路与城北路交叉口", 121.2650, 31.3850, "COMPLETED", "AUTO",
                "渣土车转弯侧翻，泥土散落路面，需无人机全景取证。", 2);

        // 3天前
        insertTask("AC20260325001", police2.getId(), LocalDateTime.now().minusDays(3).minusHours(2), "沪J56789", "刮擦",
                "长宁区延安西路与虹桥路交叉口", 121.4050, 31.2120, "COMPLETED", "MANUAL",
                "两车并线时发生刮擦，双方对责任有争议，需无人机取证。", 3);
        insertTask("AC20260325002", police3.getId(), LocalDateTime.now().minusDays(3).minusHours(6), "沪K67890", "多车事故",
                "松江区沪昆高速G60近新桥出口", 121.3200, 31.0350, "COMPLETED", "AUTO",
                "高速公路五车追尾，造成长时间拥堵，多人受伤送医。", 3);

        // 4天前
        insertTask("AC20260324001", police.getId(), LocalDateTime.now().minusDays(4).minusHours(1), "沪L78901", "追尾",
                "浦东新区张杨路与源深路交叉口", 121.5230, 31.2280, "COMPLETED", "AUTO",
                "早高峰追尾事故，造成张杨路东向西方向严重拥堵。", 4);

        // 5天前
        insertTask("AC20260323001", police2.getId(), LocalDateTime.now().minusDays(5).minusHours(3), "沪M89012", "侧翻",
                "奉贤区南桥镇南奉公路与环城东路交叉口", 121.4740, 30.9180, "COMPLETED", "AUTO",
                "小型货车避让行人时侧翻，驾驶员被困车内，已救出。", 5);
        insertTask("AC20260323002", police.getId(), LocalDateTime.now().minusDays(5).minusHours(8), "沪N90123", "刮擦",
                "静安区南京西路与石门一路交叉口", 121.4580, 31.2290, "COMPLETED", "MANUAL",
                "豪华轿车与出租车刮擦，双方损失较大，需详细取证。", 5);

        // 6天前
        insertTask("AC20260322001", police3.getId(), LocalDateTime.now().minusDays(6).minusHours(4), "沪P01234", "追尾",
                "虹口区四川北路与海宁路交叉口", 121.4820, 31.2520, "COMPLETED", "AUTO",
                "公交车急刹导致后方两车追尾，公交车乘客有轻微碰伤。", 6);
        insertTask("AC20260322002", police2.getId(), LocalDateTime.now().minusDays(6).minusHours(9), "沪Q12345", "多车事故",
                "青浦区沪渝高速G50近赵巷出口", 121.2100, 31.1500, "COMPLETED", "AUTO",
                "大雾天气导致高速连环追尾，涉及8辆车，3人重伤。", 6);
    }

    private void insertTask(String taskNo, Long reporterId, LocalDateTime accidentTime, String licensePlate,
                            String accidentType, String locationName, double longitude, double latitude,
                            String status, String dispatchMode, String description, int daysAgo) {
        AccidentTask task = new AccidentTask();
        task.setTaskNo(taskNo);
        task.setReporterId(reporterId);
        task.setAccidentTime(accidentTime);
        task.setLicensePlate(licensePlate);
        task.setAccidentType(accidentType);
        task.setLocationName(locationName);
        task.setLongitude(longitude);
        task.setLatitude(latitude);
        task.setStatus(status);
        task.setDispatchMode(dispatchMode);
        task.setDescription(description);
        task.setCreatedAt(LocalDateTime.now().minusDays(daysAgo).minusMinutes(random.nextInt(120)));
        task.setUpdatedAt(LocalDateTime.now().minusDays(daysAgo));

        if (!"NEW".equals(status) && !"PENDING".equals(dispatchMode)) {
            List<DroneInfo> drones = droneInfoMapper.selectList(new LambdaQueryWrapper<DroneInfo>().last("limit 5"));
            if (!drones.isEmpty()) {
                task.setAssignedDroneId(drones.get(random.nextInt(drones.size())).getId());
            }
        }
        accidentTaskMapper.insert(task);
    }

    // ==================== 第5步：初始化飞行任务与遥测数据 ====================

    /**
     * 为已调度/进行中/已完成的事故任务创建飞行任务（DroneMission）
     * 为已完成和进行中的飞行任务生成5条遥测数据（DroneTelemetry）
     *
     * 遥测数据包含：电量、高度、速度、GPS坐标、飞行状态
     * 模拟无人机从起飞到降落的数据变化
     */
    private void initMissionsAndTelemetry() {
        if (droneMissionMapper.selectCount(null) > 0) return;
        List<AccidentTask> tasks = accidentTaskMapper.selectList(new LambdaQueryWrapper<AccidentTask>()
                .in(AccidentTask::getStatus, List.of("COMPLETED", "IN_PROGRESS", "DISPATCHED")));
        List<DroneInfo> drones = droneInfoMapper.selectList(null);
        if (drones.isEmpty()) return;

        Long operatorId = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "operator1").last("limit 1")).getId();

        for (AccidentTask task : tasks) {
            DroneInfo drone = task.getAssignedDroneId() != null
                    ? droneInfoMapper.selectById(task.getAssignedDroneId())
                    : drones.get(random.nextInt(drones.size()));
            if (drone == null) drone = drones.get(0);

            DroneMission mission = new DroneMission();
            mission.setTaskId(task.getId());
            mission.setDroneId(drone.getId());
            mission.setOperatorId(operatorId);
            mission.setMissionType("EVIDENCE_COLLECTION");
            mission.setRouteJson(buildRouteJson(task.getLongitude(), task.getLatitude()));
            mission.setCommandJson("{\"mode\":\"" + task.getDispatchMode() + "\",\"altitude\":50,\"speed\":8}");
            mission.setResponseSeconds(60 + random.nextInt(180));

            if ("COMPLETED".equals(task.getStatus())) {
                mission.setStatus("COMPLETED");
                mission.setTakeoffAt(task.getCreatedAt().plusMinutes(2));
                mission.setFinishedAt(task.getCreatedAt().plusMinutes(15 + random.nextInt(20)));
            } else if ("IN_PROGRESS".equals(task.getStatus())) {
                mission.setStatus("IN_PROGRESS");
                mission.setTakeoffAt(task.getCreatedAt().plusMinutes(2));
            } else {
                mission.setStatus("ASSIGNED");
            }
            mission.setCreatedAt(task.getCreatedAt());
            droneMissionMapper.insert(mission);

            // 为已完成和进行中的任务生成遥测数据
            if (List.of("COMPLETED", "IN_PROGRESS").contains(mission.getStatus())) {
                for (int i = 0; i < 5; i++) {
                    DroneTelemetry telemetry = new DroneTelemetry();
                    telemetry.setDroneId(drone.getId());
                    telemetry.setMissionId(mission.getId());
                    telemetry.setBatteryLevel(Math.max(20, drone.getBatteryLevel() - i * 3));
                    telemetry.setAltitude(30.0 + random.nextDouble() * 20);
                    telemetry.setSpeed(5.0 + random.nextDouble() * 10);
                    telemetry.setLongitude(task.getLongitude() + (random.nextDouble() - 0.5) * 0.002);
                    telemetry.setLatitude(task.getLatitude() + (random.nextDouble() - 0.5) * 0.002);
                    telemetry.setFlightStatus(i < 4 ? "FLYING" : (mission.getStatus().equals("COMPLETED") ? "IDLE" : "HOVERING"));
                    telemetry.setCollectedAt(task.getCreatedAt().plusMinutes(3 + i * 3));
                    droneTelemetryMapper.insert(telemetry);
                }
            }
        }
    }

    private String buildRouteJson(double lng, double lat) {
        return String.format("[{\"lng\":%.6f,\"lat\":%.6f,\"alt\":50},{\"lng\":%.6f,\"lat\":%.6f,\"alt\":50},{\"lng\":%.6f,\"lat\":%.6f,\"alt\":30}]",
                lng, lat, lng + 0.001, lat + 0.001, lng - 0.001, lat - 0.001);
    }

    // ==================== 第6步：初始化证据文件 ====================

    /**
     * 为已完成的事故任务创建证据文件
     *
     * 每个任务生成3-6个证据文件，类型包括：
     *   - IMAGE：事故全景俯拍、碰撞特写、刹车痕迹、车牌特写、周边环境、损伤细节
     *   - VIDEO：环绕拍摄视频、高空航拍视频
     *
     * 预览图使用 picsum.photos 随机图片服务（需要网络访问）
     * 每个证据都带有 GPS 坐标、拍摄时间、文件大小等元数据
     */
    private void initEvidences() {
        if (evidenceFileMapper.selectCount(null) > 0) return;
        List<AccidentTask> completedTasks = accidentTaskMapper.selectList(new LambdaQueryWrapper<AccidentTask>()
                .eq(AccidentTask::getStatus, "COMPLETED"));

        // 使用 picsum.photos 提供的随机图片作为证据预览
        String[][] evidenceTemplates = {
                {"accident_overview_01.jpg", "IMAGE", "事故现场全景俯拍图", "https://picsum.photos/seed/drone1/800/600"},
                {"accident_closeup_02.jpg", "IMAGE", "车辆碰撞部位特写", "https://picsum.photos/seed/drone2/800/600"},
                {"accident_skidmark_03.jpg", "IMAGE", "路面刹车痕迹拍摄", "https://picsum.photos/seed/drone3/800/600"},
                {"accident_video_04.mp4", "VIDEO", "无人机环绕拍摄视频", "https://picsum.photos/seed/drone4/800/600"},
                {"accident_plate_05.jpg", "IMAGE", "车牌号码特写", "https://picsum.photos/seed/drone5/800/600"},
                {"accident_scene_06.jpg", "IMAGE", "事故现场周边环境", "https://picsum.photos/seed/drone6/800/600"},
                {"accident_damage_07.jpg", "IMAGE", "车辆损伤细节", "https://picsum.photos/seed/drone7/800/600"},
                {"accident_aerial_08.mp4", "VIDEO", "高空全景航拍视频", "https://picsum.photos/seed/drone8/800/600"},
        };

        int taskIdx = 0;
        for (AccidentTask task : completedTasks) {
            DroneMission mission = droneMissionMapper.selectOne(new LambdaQueryWrapper<DroneMission>()
                    .eq(DroneMission::getTaskId, task.getId()).last("limit 1"));
            Long missionId = mission != null ? mission.getId() : null;

            int evidenceCount = 3 + random.nextInt(4);
            for (int i = 0; i < evidenceCount && i < evidenceTemplates.length; i++) {
                String[] tmpl = evidenceTemplates[i];
                EvidenceFile ef = new EvidenceFile();
                ef.setTaskId(task.getId());
                ef.setMissionId(missionId);
                ef.setFileType(tmpl[1]);
                ef.setFileName(task.getTaskNo() + "_" + tmpl[0]);
                ef.setStoragePath("/uploads/" + task.getTaskNo() + "/" + tmpl[0]);
                // 使用网络图片，每个证据用不同的 seed 保证图片不同
                ef.setPreviewUrl("https://picsum.photos/seed/ev" + taskIdx + "x" + i + "/800/600");
                ef.setFileSize((long) (500000 + random.nextInt(5000000)));
                ef.setTakenAt(task.getAccidentTime().plusMinutes(5 + i * 2));
                ef.setLongitude(task.getLongitude() + (random.nextDouble() - 0.5) * 0.001);
                ef.setLatitude(task.getLatitude() + (random.nextDouble() - 0.5) * 0.001);
                ef.setMetadataJson("{\"contentType\":\"" + (tmpl[1].equals("IMAGE") ? "image/jpeg" : "video/mp4")
                        + "\",\"resolution\":\"4K\",\"drone\":\"DJI\",\"description\":\"" + tmpl[2] + "\"}");
                ef.setSha256("sha256_demo_" + task.getTaskNo() + "_" + i);
                ef.setCreatedAt(task.getCreatedAt().plusMinutes(10 + i));
                evidenceFileMapper.insert(ef);
            }
            taskIdx++;
        }
    }

    // ==================== 第7步：初始化事故报告与审批记录 ====================

    /**
     * 为已完成的事故任务创建事故报告
     *
     * 报告状态循环分配：DRAFT → SUBMITTED → APPROVED → APPROVED → APPROVED → REJECTED
     * 确保各种状态都有数据，方便前端展示和测试
     *
     * 对于已审批（APPROVED/REJECTED）的报告，还会创建审批记录（ReportApproval）
     * 审批人为管理员（admin），包含审批意见
     */
    private void initReports() {
        if (accidentReportMapper.selectCount(null) > 0) return;
        List<AccidentTask> completedTasks = accidentTaskMapper.selectList(new LambdaQueryWrapper<AccidentTask>()
                .eq(AccidentTask::getStatus, "COMPLETED"));
        Long policeId = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "police1").last("limit 1")).getId();
        Long adminId = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "admin").last("limit 1")).getId();

        String[] statuses = {"DRAFT", "SUBMITTED", "APPROVED", "APPROVED", "APPROVED", "REJECTED"};
        int idx = 0;
        for (AccidentTask task : completedTasks) {
            String reportStatus = statuses[idx % statuses.length];
            idx++;

            List<EvidenceFile> evidences = evidenceFileMapper.selectList(new LambdaQueryWrapper<EvidenceFile>()
                    .eq(EvidenceFile::getTaskId, task.getId()));

            AccidentReport report = new AccidentReport();
            report.setTaskId(task.getId());
            report.setReportNo("RP" + task.getTaskNo().substring(2));
            report.setTitle("交通事故无人机取证报告-" + task.getTaskNo());
            report.setSummary("系统根据事故任务" + task.getTaskNo() + "自动生成的电子报告，包含无人机采集的现场证据。");
            report.setContentMd(buildReportContent(task, evidences));
            report.setStatus(reportStatus);
            report.setSubmitterId(policeId);
            report.setCreatedAt(task.getCreatedAt().plusHours(1));
            report.setUpdatedAt(task.getCreatedAt().plusHours(2));

            if (List.of("SUBMITTED", "APPROVED", "REJECTED").contains(reportStatus)) {
                report.setSubmittedAt(task.getCreatedAt().plusHours(1).plusMinutes(30));
            }
            if (List.of("APPROVED", "REJECTED").contains(reportStatus)) {
                report.setApproverId(adminId);
                report.setApprovedAt(task.getCreatedAt().plusHours(3));
            }
            accidentReportMapper.insert(report);

            // 为已审批的报告生成审批记录
            if (List.of("APPROVED", "REJECTED").contains(reportStatus)) {
                ReportApproval approval = new ReportApproval();
                approval.setReportId(report.getId());
                approval.setApproverId(adminId);
                approval.setAction(reportStatus);
                approval.setComment(reportStatus.equals("APPROVED")
                        ? "报告内容完整，证据充分，审批通过。"
                        : "报告缺少关键证据描述，请补充后重新提交。");
                approval.setCreatedAt(task.getCreatedAt().plusHours(3));
                reportApprovalMapper.insert(approval);
            }
        }
    }

    /**
     * 生成 Markdown 格式的事故报告内容
     *
     * 报告结构：
     *   一、基础信息（任务编号、时间、地点、车牌、类型、坐标）
     *   二、现场描述（事故详情）
     *   三、无人机取证情况（调度方式、证据数量）
     *   四、证据清单（文件名、类型、拍摄时间）
     *   五、处理意见
     */
    private String buildReportContent(AccidentTask task, List<EvidenceFile> evidences) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 交通事故电子报告\n\n");
        sb.append("## 一、基础信息\n");
        sb.append("- 任务编号：").append(task.getTaskNo()).append("\n");
        sb.append("- 事故时间：").append(task.getAccidentTime()).append("\n");
        sb.append("- 事故地点：").append(task.getLocationName()).append("\n");
        sb.append("- 车牌号码：").append(task.getLicensePlate()).append("\n");
        sb.append("- 事故类型：").append(task.getAccidentType()).append("\n");
        sb.append("- 坐标：").append(task.getLongitude()).append(", ").append(task.getLatitude()).append("\n\n");
        sb.append("## 二、现场描述\n");
        sb.append(task.getDescription() != null ? task.getDescription() : "待补充").append("\n\n");
        sb.append("## 三、无人机取证情况\n");
        sb.append("- 调度方式：").append(task.getDispatchMode()).append("\n");
        sb.append("- 取证状态：已完成\n");
        sb.append("- 采集证据数量：").append(evidences.size()).append(" 份\n\n");
        sb.append("## 四、证据清单\n");
        if (evidences.isEmpty()) {
            sb.append("- 当前暂无上传证据\n");
        } else {
            for (EvidenceFile ev : evidences) {
                sb.append("- ").append(ev.getFileName())
                        .append("（").append(ev.getFileType()).append("）")
                        .append(" 拍摄时间：").append(ev.getTakenAt()).append("\n");
            }
        }
        sb.append("\n## 五、处理意见\n");
        sb.append("- 根据无人机取证结果，事故责任认定清晰，建议按标准流程处理。\n");
        sb.append("- 相关证据已归档保存，可供后续查阅。\n");
        return sb.toString();
    }
}
