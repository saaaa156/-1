package com.oai.trafficdrone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.security.JwtTokenProvider;
import com.oai.trafficdrone.security.LoginUser;
import com.oai.trafficdrone.system.entity.SysRole;
import com.oai.trafficdrone.system.entity.SysUser;
import com.oai.trafficdrone.system.entity.SysUserRole;
import com.oai.trafficdrone.system.mapper.SysPermissionMapper;
import com.oai.trafficdrone.system.mapper.SysRoleMapper;
import com.oai.trafficdrone.system.mapper.SysUserMapper;
import com.oai.trafficdrone.system.mapper.SysUserRoleMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 【文件13：UserAuthService.java — 用户认证服务】
 *
 * 这是系统认证模块的核心业务类，负责：
 *   1. 用户登录验证（校验密码、生成 JWT Token）
 *   2. 用户注册（创建账号、分配角色）
 *   3. 根据用户ID加载用户信息（供 JwtAuthenticationFilter 调用）
 *   4. 获取当前用户详细信息（供 /api/auth/me 接口调用）
 *
 * @Service — 标记为 Spring 服务层 Bean
 * @RequiredArgsConstructor — Lombok 自动注入所有 final 字段
 */
@Service
@RequiredArgsConstructor
public class UserAuthService {

    /**
     * 允许自注册的角色白名单
     * 只有交警和无人机操作员可以自行注册，管理员只能由管理员创建
     */
    private static final Set<String> ALLOWED_SELF_REGISTER_ROLE = Set.of("TRAFFIC_POLICE", "DRONE_OPERATOR");

    private final SysUserMapper sysUserMapper;           // 用户表 Mapper
    private final SysRoleMapper sysRoleMapper;           // 角色表 Mapper
    private final SysUserRoleMapper sysUserRoleMapper;   // 用户角色关联表 Mapper
    private final SysPermissionMapper sysPermissionMapper; // 权限表 Mapper
    private final PasswordEncoder passwordEncoder;        // BCrypt 密码编码器
    private final JwtTokenProvider jwtTokenProvider;      // JWT 令牌工具

    /**
     * 根据用户ID加载登录用户信息 — 供 JwtAuthenticationFilter 调用
     *
     * 这个方法在每次 HTTP 请求时都会被调用（如果携带了有效 Token）：
     *   1. 根据 userId 查询 sys_user 表获取基本信息
     *   2. 查询该用户的所有角色编码（如 ADMIN、TRAFFIC_POLICE）
     *   3. 查询该用户的所有权限编码（如 task:create、drone:control）
     *   4. 将角色加上 "ROLE_" 前缀，与权限编码合并为 authorities 列表
     *   5. 构建 LoginUser 对象返回
     *
     * authorities 示例：[ROLE_ADMIN, task:create, task:view, user:manage, ...]
     *
     * @param userId 用户ID（从 JWT Token 中解析出来的）
     * @return LoginUser 对象，如果用户不存在则返回 null
     */
    public LoginUser loadUserById(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        List<String> roleCodes = sysRoleMapper.selectRoleCodesByUserId(userId);
        List<String> permissionCodes = sysPermissionMapper.selectPermissionCodesByUserId(userId);
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        // 角色加 "ROLE_" 前缀：ADMIN → ROLE_ADMIN（Spring Security 约定）
        roleCodes.forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        // 权限编码直接使用：task:create → task:create
        permissionCodes.forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        return LoginUser.builder()
                .id(user.getId())
                .username(user.getUsername())
                .password(user.getPassword())
                .enabled(user.getStatus() != null && user.getStatus() == 1)
                .authorities(authorities)
                .build();
    }

    /**
     * 用户登录
     *
     * 安全设计：无论用户名不存在还是密码错误，都返回相同错误信息
     * 防止攻击者通过错误信息判断用户名是否存在
     *
     * @param request 登录请求（username + password）
     * @return 包含 token 和用户信息的 Map
     */
    public Map<String, Object> login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername())
                .last("limit 1"));
        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }
        if (!matchesPassword(request.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        // 生成 JWT Token
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername());
        Map<String, Object> result = currentUserInfo(user.getId());
        result.put("token", token);
        return result;
    }

    /**
     * 用户注册
     *
     * @Transactional — 事务注解，用户创建和角色分配要么同时成功，要么同时回滚
     * 自注册仅允许 TRAFFIC_POLICE 和 DRONE_OPERATOR 角色
     *
     * @param request 注册请求
     * @return 新用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(RegisterRequest request) {
        // 检查用户名唯一性
        SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername())
                .last("limit 1"));
        if (exists != null) {
            throw new BusinessException("用户名已存在");
        }
        String roleCode = normalizeRoleCode(request.getRoleCode());
        if (!ALLOWED_SELF_REGISTER_ROLE.contains(roleCode)) {
            throw new BusinessException("自注册仅允许交警或无人机操作员角色");
        }
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, roleCode)
                .last("limit 1"));
        if (role == null) {
            throw new BusinessException("角色不存在");
        }

        // 创建用户（密码 BCrypt 加密存储）
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setDeptName(request.getDeptName());
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.insert(user); // 插入后 id 自动回填

        // 创建用户-角色关联
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        sysUserRoleMapper.insert(userRole);

        return currentUserInfo(user.getId());
    }

    /**
     * 获取用户详细信息（包含角色和权限列表）
     *
     * 返回数据结构：
     *   { id, username, realName, phone, deptName, roles: [...], permissions: [...] }
     *
     * @param userId 用户ID
     * @return 用户信息 Map
     */
    public Map<String, Object> currentUserInfo(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        List<String> roleCodes = sysRoleMapper.selectRoleCodesByUserId(userId);
        List<String> permissions = sysPermissionMapper.selectPermissionCodesByUserId(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("phone", user.getPhone());
        result.put("deptName", user.getDeptName());
        result.put("roles", roleCodes);         // 角色编码列表
        result.put("permissions", permissions);  // 权限编码列表
        return result;
    }

    /**
     * 密码匹配验证
     *
     * 兼容两种密码格式：
     *   1. BCrypt 加密密码（以 $2a/$2b/$2y 开头）→ 使用 passwordEncoder.matches()
     *   2. 明文密码（兼容旧数据或测试数据）→ 直接字符串比较
     *
     * @param rawPassword    用户输入的明文密码
     * @param storedPassword 数据库中存储的密码
     * @return true = 匹配
     */
    public boolean matchesPassword(String rawPassword, String storedPassword) {
        if (storedPassword == null) {
            return false;
        }
        // 判断是否为 BCrypt 格式
        if (storedPassword.startsWith("$2a") || storedPassword.startsWith("$2b") || storedPassword.startsWith("$2y")) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        // 兼容明文密码（仅用于开发测试）
        return rawPassword.equals(storedPassword);
    }

    /**
     * 标准化角色编码：转大写、去空格
     * 如果传入 null，默认为 TRAFFIC_POLICE（交警）
     */
    public String normalizeRoleCode(String roleCode) {
        return roleCode == null ? "TRAFFIC_POLICE" : roleCode.trim().toUpperCase();
    }

    // ===== 内部静态类：请求体 DTO =====

    /**
     * 登录请求体
     * @Data — Lombok 自动生成 getter/setter
     * @NotBlank — JSR 303 校验注解，配合 @Validated 使用
     */
    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }

    /**
     * 注册请求体
     * username 和 password 必填，其他字段可选
     */
    @Data
    public static class RegisterRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
        private String realName;   // 真实姓名
        private String phone;      // 手机号
        private String deptName;   // 部门名称
        private String roleCode;   // 角色编码（TRAFFIC_POLICE 或 DRONE_OPERATOR）
    }
}
