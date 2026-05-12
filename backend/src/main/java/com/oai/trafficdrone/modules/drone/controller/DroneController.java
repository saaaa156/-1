package com.oai.trafficdrone.modules.drone.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.modules.drone.dto.DroneCommandRequest;
import com.oai.trafficdrone.modules.drone.entity.DroneInfo;
import com.oai.trafficdrone.modules.drone.entity.DroneMission;
import com.oai.trafficdrone.modules.drone.entity.DroneTelemetry;
import com.oai.trafficdrone.modules.drone.mapper.DroneMissionMapper;
import com.oai.trafficdrone.modules.drone.mapper.DroneTelemetryMapper;
import com.oai.trafficdrone.modules.drone.service.DroneService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 无人机控制器 — 提供无人机管理和远程控制的 RESTful API
 *
 * 本控制器是前端无人机控制台页面（DroneConsoleView.vue）的后端接口。
 * 提供无人机列表查询、状态查询、遥测数据查询、飞行任务查询和指令下发等功能。
 *
 * 【API 接口清单】
 * GET  /api/drones                    — 获取所有无人机列表
 * GET  /api/drones/{droneId}/status   — 获取单架无人机详细状态
 * GET  /api/drones/{droneId}/telemetry — 获取无人机遥测数据（最近50条）
 * GET  /api/drones/{droneId}/missions — 获取无人机飞行任务历史
 * POST /api/drones/{droneId}/command  — 向无人机发送控制指令（需要 drone:control 权限）
 *
 * 【权限说明】
 * - 查询类接口（GET）：所有已登录用户均可访问
 * - 指令下发接口（POST command）：需要 drone:control 权限
 *   只有 DRONE_OPERATOR（无人机操作员）和 ADMIN（管理员）角色拥有此权限
 *
 * 【设计说明】
 * 本控制器直接注入了 DroneTelemetryMapper 和 DroneMissionMapper，
 * 对于简单的查询操作直接在Controller层构建查询条件，无需经过Service层。
 * 这是一种务实的做法——对于纯粹的数据查询，不需要额外的业务逻辑封装。
 * 而指令下发涉及复杂的状态联动，则委托给 DroneService 处理。
 *
 * @author TrafficDrone
 */
@RestController         // Spring注解：标记为REST控制器，方法返回值自动序列化为JSON
@RequestMapping("/api/drones")  // 统一的URL前缀，所有接口以 /api/drones 开头
@RequiredArgsConstructor        // Lombok注解：为final字段生成构造函数，实现依赖注入
public class DroneController {

    /** 无人机服务层，处理核心业务逻辑（列表查询、状态查询、指令下发） */
    private final DroneService droneService;

    /** 遥测数据Mapper，直接查询遥测数据（简单查询无需经过Service层） */
    private final DroneTelemetryMapper droneTelemetryMapper;

    /** 飞行任务Mapper，直接查询飞行任务历史（简单查询无需经过Service层） */
    private final DroneMissionMapper droneMissionMapper;

    /**
     * 获取所有无人机列表
     *
     * 前端无人机控制台页面加载时调用，展示所有可用的无人机供操作员选择。
     * 返回的列表包含每架无人机的基本信息（编号、名称、型号、状态、电量等）。
     *
     * 【前端调用】drone.js → getDrones() → GET /api/drones
     * 【响应格式】{ code: 200, message: "success", data: [DroneInfo, ...] }
     *
     * @return 包含无人机列表的统一响应
     */
    @GetMapping
    public ApiResponse<List<DroneInfo>> list() {
        return ApiResponse.ok(droneService.list());
    }

    /**
     * 获取单架无人机的详细状态
     *
     * 前端选择某架无人机后调用，展示详细的状态面板（电量、位置、心跳时间等）。
     * 返回数据同时包含数据库中的状态和Redis缓存中的状态。
     *
     * 【前端调用】drone.js → getDroneStatus(droneId) → GET /api/drones/{droneId}/status
     * 【路径参数】droneId — 无人机ID
     *
     * @param droneId 无人机ID（从URL路径中提取）
     * @return 包含无人机详细状态的统一响应
     */
    @GetMapping("/{droneId}/status")
    public ApiResponse<Map<String, Object>> status(@PathVariable Long droneId) {
        return ApiResponse.ok(droneService.status(droneId));
    }

    /**
     * 获取无人机遥测数据（最近50条）
     *
     * 前端无人机控制台的"遥测数据"面板调用，展示飞行过程中的实时参数。
     * 按ID倒序返回最近50条记录，包含电量、高度、速度、位置、状态等信息。
     *
     * 【查询逻辑】
     * 使用 LambdaQueryWrapper 构建查询条件：
     * - eq(droneId)：按无人机ID过滤
     * - orderByDesc(id)：按ID倒序（最新的在前）
     * - last("limit 50")：限制返回50条（避免大数据量查询）
     *
     * 【前端调用】drone.js → getDroneTelemetry(droneId) → GET /api/drones/{droneId}/telemetry
     *
     * @param droneId 无人机ID
     * @return 包含遥测数据列表的统一响应
     */
    @GetMapping("/{droneId}/telemetry")
    public ApiResponse<List<DroneTelemetry>> telemetry(@PathVariable Long droneId) {
        return ApiResponse.ok(droneTelemetryMapper.selectList(
                new LambdaQueryWrapper<DroneTelemetry>()
                        .eq(DroneTelemetry::getDroneId, droneId)      // 按无人机ID过滤
                        .orderByDesc(DroneTelemetry::getId)            // 最新的在前
                        .last("limit 50")));                           // 限制50条
    }

    /**
     * 获取无人机飞行任务历史
     *
     * 前端无人机控制台的"任务历史"面板调用，展示该无人机执行过的所有飞行任务。
     * 按ID倒序返回，最新的任务在前。
     *
     * 【前端调用】drone.js → getDroneMissions(droneId) → GET /api/drones/{droneId}/missions
     *
     * @param droneId 无人机ID
     * @return 包含飞行任务列表的统一响应
     */
    @GetMapping("/{droneId}/missions")
    public ApiResponse<List<DroneMission>> missions(@PathVariable Long droneId) {
        return ApiResponse.ok(droneMissionMapper.selectList(
                new LambdaQueryWrapper<DroneMission>()
                        .eq(DroneMission::getDroneId, droneId)         // 按无人机ID过滤
                        .orderByDesc(DroneMission::getId)));           // 最新的在前
    }

    /**
     * 向无人机发送控制指令
     *
     * 前端无人机控制台的操控按钮（起飞、悬停、环绕、返航、降落）点击后调用。
     * 这是整个无人机模块最核心的接口，触发完整的"指令驱动状态流转"流程。
     *
     * 【权限控制】
     * @PreAuthorize("hasAuthority('drone:control')") 确保只有拥有 drone:control 权限的用户可调用。
     * 在RBAC模型中，DRONE_OPERATOR 和 ADMIN 角色拥有此权限。
     * 普通交警（TRAFFIC_POLICE）只能查看无人机状态，不能下发指令。
     *
     * 【参数校验】
     * @Validated 注解触发 DroneCommandRequest 中的 JSR 303 校验规则。
     * 如果 command 字段为空，会自动返回"指令不能为空"的错误信息。
     *
     * 【前端调用】drone.js → sendDroneCommand(droneId, command) → POST /api/drones/{droneId}/command
     * 【请求体】{ "command": "TAKEOFF" }
     *
     * @param droneId 目标无人机ID（从URL路径中提取）
     * @param request 指令请求体（包含 command 字段）
     * @return 包含指令执行结果的统一响应
     */
    @PostMapping("/{droneId}/command")
    @PreAuthorize("hasAuthority('drone:control')")  // 权限校验：需要 drone:control 权限
    public ApiResponse<Map<String, Object>> command(@PathVariable Long droneId,
                                                    @RequestBody @Validated DroneCommandRequest request) {
        // 委托给 DroneService 处理完整的指令执行流程
        return ApiResponse.ok("指令已下发", droneService.sendCommand(droneId, request.getCommand()));
    }
}
