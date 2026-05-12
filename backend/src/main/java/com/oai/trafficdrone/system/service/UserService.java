package com.oai.trafficdrone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.system.entity.SysRole;
import com.oai.trafficdrone.system.entity.SysUser;
import com.oai.trafficdrone.system.entity.SysUserRole;
import com.oai.trafficdrone.system.mapper.SysRoleMapper;
import com.oai.trafficdrone.system.mapper.SysUserMapper;
import com.oai.trafficdrone.system.mapper.SysUserRoleMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 【文件14-2：UserService.java — 用户管理服务】
 *
 * 提供用户管理的业务逻辑，供 UserController 调用。
 * 与 UserAuthService 的区别：
 *   - UserAuthService：处理认证相关（登录、注册、加载用户权限）
 *   - UserService：处理管理相关（列表、创建、更新、禁用、重置密码）
 *
 * @Service — 标记为 Spring 服务层 Bean
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserAuthService userAuthService; // 复用角色标准化等方法

    /**
     * 获取所有用户列表（按ID倒序排列，最新创建的在前面）
     *
     * 返回数据结构（每个用户）：
     *   { id, username, realName, phone, deptName, status, roles: [...], createdAt }
     *
     * 注意：这里对每个用户都查询了一次角色（N+1 查询问题）
     * 在用户量不大的情况下可以接受，大量用户时应优化为批量查询
     */
    public List<Map<String, Object>> listUsers() {
        List<SysUser> users = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getId));
        return users.stream().map(user -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", user.getId());
            item.put("username", user.getUsername());
            item.put("realName", user.getRealName());
            item.put("phone", user.getPhone());
            item.put("deptName", user.getDeptName());
            item.put("status", user.getStatus());
            item.put("roles", sysRoleMapper.selectRoleCodesByUserId(user.getId())); // 查询角色
            item.put("createdAt", user.getCreatedAt());
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 管理员创建新用户
     *
     * 与自注册的区别：管理员可以创建任意角色的用户（包括 ADMIN）
     * 自注册只允许 TRAFFIC_POLICE 和 DRONE_OPERATOR
     *
     * @Transactional — 事务保证：创建用户 + 分配角色 原子操作
     */
    @Transactional(rollbackFor = Exception.class)
    public void createUser(CreateUserRequest request) {
        // 检查用户名唯一性
        SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername())
                .last("limit 1"));
        if (exists != null) {
            throw new BusinessException("用户名已存在");
        }
        // 查找角色
        String roleCode = userAuthService.normalizeRoleCode(request.getRoleCode());
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, roleCode)
                .last("limit 1"));
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        // 创建用户
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword())); // BCrypt 加密
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setDeptName(request.getDeptName());
        user.setStatus(1); // 默认启用
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.insert(user);

        // 分配角色
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        sysUserRoleMapper.insert(userRole);
    }

    /**
     * 更新用户信息
     *
     * 支持部分更新：只更新请求中非 null 的字段
     * 如果传了 roleCode，还会更新用户的角色（先删后插）
     *
     * @Transactional — 事务保证：更新用户信息 + 更新角色 原子操作
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long userId, UpdateUserRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        // 部分更新：只更新非 null 字段
        if (request.getRealName() != null) {
            user.setRealName(request.getRealName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getDeptName() != null) {
            user.setDeptName(request.getDeptName());
        }
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);

        // 更新角色（如果传了 roleCode）
        if (request.getRoleCode() != null) {
            String roleCode = userAuthService.normalizeRoleCode(request.getRoleCode());
            SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getCode, roleCode).last("limit 1"));
            if (role != null) {
                // 先删除旧的角色关联
                sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId));
                // 再插入新的角色关联
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(userId);
                userRole.setRoleId(role.getId());
                sysUserRoleMapper.insert(userRole);
            }
        }
    }

    /**
     * 切换用户启用/禁用状态
     * 当前启用(1) → 禁用(0)，当前禁用(0) → 启用(1)
     */
    public void toggleStatus(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setStatus(user.getStatus() != null && user.getStatus() == 1 ? 0 : 1);
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
    }

    /**
     * 重置用户密码为默认密码 123456
     * 密码会经过 BCrypt 加密后存储
     */
    public void resetPassword(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setPassword(passwordEncoder.encode("123456"));
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
    }

    // ===== 内部静态类：请求体 DTO =====

    /** 创建用户请求体 */
    @Data
    public static class CreateUserRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
        private String realName;
        private String phone;
        private String deptName;
        private String roleCode; // 角色编码
    }

    /** 更新用户请求体（所有字段可选） */
    @Data
    public static class UpdateUserRequest {
        private String realName;
        private String phone;
        private String deptName;
        private String roleCode;
    }
}
