package com.oai.trafficdrone.modules.task.controller;

import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.modules.task.dto.CreateTaskRequest;
import com.oai.trafficdrone.modules.task.entity.AccidentTask;
import com.oai.trafficdrone.modules.task.service.AccidentTaskService;
import com.oai.trafficdrone.util.SecurityUtils;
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

/**
 * 【文件16-4：AccidentTaskController.java — 事故任务控制器】
 *
 * 提供事故任务的 CRUD 和调度接口。
 *
 * 接口列表：
 *   GET  /api/tasks              — 获取任务列表（所有登录用户可访问）
 *   GET  /api/tasks/{id}         — 获取任务详情
 *   POST /api/tasks              — 创建任务（需要 task:create 权限，交警和管理员）
 *   POST /api/tasks/{taskId}/dispatch-auto    — 自动调度无人机（需要 task:dispatch 权限）
 *   POST /api/tasks/{taskId}/assign/{droneId} — 手动指派无人机（需要 task:dispatch 权限）
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class AccidentTaskController {

    private final AccidentTaskService accidentTaskService;

    /** 获取所有任务列表 */
    @GetMapping
    public ApiResponse<List<AccidentTask>> list() {
        return ApiResponse.ok(accidentTaskService.list());
    }

    /** 获取任务详情 */
    @GetMapping("/{id}")
    public ApiResponse<AccidentTask> detail(@PathVariable Long id) {
        return ApiResponse.ok(accidentTaskService.detail(id));
    }

    /**
     * 创建事故任务
     * SecurityUtils.getCurrentUserId() 从安全上下文获取当前登录交警的ID作为报案人
     */
    @PostMapping
    @PreAuthorize("hasAuthority('task:create')")
    public ApiResponse<AccidentTask> create(@RequestBody @Validated CreateTaskRequest request) {
        return ApiResponse.ok("创建成功", accidentTaskService.create(request, SecurityUtils.getCurrentUserId()));
    }

    /** 自动调度：系统自动选择最近的空闲无人机 */
    @PostMapping("/{taskId}/dispatch-auto")
    @PreAuthorize("hasAuthority('task:dispatch')")
    public ApiResponse<AccidentTask> dispatchAuto(@PathVariable Long taskId) {
        return ApiResponse.ok("自动调度成功", accidentTaskService.autoDispatch(taskId));
    }

    /** 手动指派：操作员选择指定的无人机 */
    @PostMapping("/{taskId}/assign/{droneId}")
    @PreAuthorize("hasAuthority('task:dispatch')")
    public ApiResponse<AccidentTask> assign(@PathVariable Long taskId, @PathVariable Long droneId) {
        return ApiResponse.ok("手动指派成功", accidentTaskService.manualAssign(taskId, droneId));
    }
}
