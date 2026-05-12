package com.oai.trafficdrone.system.controller;

import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 【文件14-1：UserController.java — 用户管理控制器】
 *
 * 提供用户管理的 CRUD 接口，仅管理员可访问。
 * 所有接口都需要 user:manage 权限（通过 @PreAuthorize 控制）。
 *
 * 接口列表：
 *   GET    /api/users              — 获取用户列表
 *   POST   /api/users              — 创建新用户
 *   PUT    /api/users/{userId}     — 更新用户信息
 *   PUT    /api/users/{userId}/status      — 切换用户启用/禁用状态
 *   POST   /api/users/{userId}/reset-password — 重置用户密码为 123456
 *
 * @PreAuthorize("hasAuthority('user:manage')") 的工作原理：
 *   Spring Security 检查当前用户的 authorities 列表中是否包含 'user:manage'
 *   如果不包含 → 返回 403 无权限
 *   只有 ADMIN 角色在 sys_role_permission 中关联了 user:manage 权限
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 获取所有用户列表（按ID倒序）
     * 返回每个用户的基本信息 + 角色列表
     */
    @GetMapping
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(userService.listUsers());
    }

    /**
     * 创建新用户（管理员可以创建任意角色的用户，包括管理员）
     * @Validated 会触发 CreateUserRequest 中 @NotBlank 注解的校验
     */
    @PostMapping
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<Void> create(@RequestBody @Validated UserService.CreateUserRequest request) {
        userService.createUser(request);
        return ApiResponse.ok("创建成功", null);
    }

    /**
     * 更新用户信息（真实姓名、手机号、部门、角色）
     * @PathVariable 从 URL 路径中提取 userId
     */
    @PutMapping("/{userId}")
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<Void> update(@PathVariable Long userId, @RequestBody UserService.UpdateUserRequest request) {
        userService.updateUser(userId, request);
        return ApiResponse.ok("更新成功", null);
    }

    /**
     * 切换用户启用/禁用状态
     * 启用(1) ↔ 禁用(0)，禁用后用户无法登录
     */
    @PutMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<Void> toggleStatus(@PathVariable Long userId) {
        userService.toggleStatus(userId);
        return ApiResponse.ok("状态切换成功", null);
    }

    /**
     * 重置用户密码为默认密码 123456
     * 用于用户忘记密码时，管理员帮助重置
     */
    @PostMapping("/{userId}/reset-password")
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<Void> resetPassword(@PathVariable Long userId) {
        userService.resetPassword(userId);
        return ApiResponse.ok("密码已重置为 123456", null);
    }
}
