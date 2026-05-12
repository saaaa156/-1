package com.oai.trafficdrone.system.controller;

import com.oai.trafficdrone.common.ApiResponse;
import com.oai.trafficdrone.system.service.UserAuthService;
import com.oai.trafficdrone.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 【文件12：AuthController.java — 认证控制器（登录/注册/获取当前用户）】
 *
 * 这是系统的"大门"，处理用户身份认证相关的请求。
 * 所有接口路径以 /api/auth 开头，在 SecurityConfig 中配置为白名单（不需要登录即可访问）。
 *
 * 提供三个接口：
 *   POST /api/auth/login    — 用户登录，返回 JWT Token
 *   POST /api/auth/register — 用户注册（仅允许交警和操作员自注册）
 *   GET  /api/auth/me       — 获取当前登录用户信息（需要携带 Token）
 *
 * @RestController — 标记为 REST 控制器，方法返回值自动序列化为 JSON
 * @RequestMapping("/api/auth") — 所有接口的公共路径前缀
 * @RequiredArgsConstructor — Lombok 自动注入 userAuthService
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    /** 用户认证服务，处理登录、注册、查询用户信息的业务逻辑 */
    private final UserAuthService userAuthService;

    /**
     * 用户登录接口
     *
     * 请求示例：POST /api/auth/login
     * 请求体：{ "username": "admin", "password": "123456" }
     *
     * 处理流程：
     *   1. 接收用户名和密码（@Validated 会验证 @NotBlank 注解）
     *   2. UserAuthService.login() 验证密码
     *   3. 验证通过 → 生成 JWT Token → 返回用户信息 + Token
     *   4. 验证失败 → 抛出 BusinessException → GlobalExceptionHandler 返回错误信息
     *
     * 返回数据：{ code: 200, data: { id, username, realName, roles, permissions, token } }
     */
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody @Validated UserAuthService.LoginRequest request) {
        return ApiResponse.ok(userAuthService.login(request));
    }

    /**
     * 用户注册接口
     *
     * 请求示例：POST /api/auth/register
     * 请求体：{ "username": "police02", "password": "123456", "realName": "王五",
     *          "phone": "13800138002", "roleCode": "TRAFFIC_POLICE" }
     *
     * 注意：自注册仅允许 TRAFFIC_POLICE（交警）和 DRONE_OPERATOR（操作员）角色
     * 管理员账号只能由已有管理员在用户管理页面创建
     *
     * 返回数据：{ code: 200, message: "注册成功", data: { id, username, roles, ... } }
     */
    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody @Validated UserAuthService.RegisterRequest request) {
        return ApiResponse.ok("注册成功", userAuthService.register(request));
    }

    /**
     * 获取当前登录用户信息
     *
     * 请求示例：GET /api/auth/me（需要在 Header 中携带 Authorization: Bearer <token>）
     *
     * 处理流程：
     *   1. SecurityUtils.getCurrentUserId() 从安全上下文中获取当前用户ID
     *   2. 查询用户详细信息（包含角色和权限列表）
     *
     * 使用场景：前端登录后或页面刷新时，调用此接口获取/刷新用户信息
     *
     * 返回数据：{ code: 200, data: { id, username, realName, phone, deptName, roles, permissions } }
     */
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        return ApiResponse.ok(userAuthService.currentUserInfo(SecurityUtils.getCurrentUserId()));
    }
}
