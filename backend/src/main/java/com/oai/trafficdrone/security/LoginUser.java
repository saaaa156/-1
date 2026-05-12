package com.oai.trafficdrone.security;

import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

/**
 * 【LoginUser.java — 登录用户信息封装】
 *
 * 实现了 Spring Security 的 UserDetails 接口，是安全框架识别"当前登录用户"的核心对象。
 *
 * 工作流程：
 * 1. 用户登录时，UserAuthService 从数据库查出用户信息，构建 LoginUser 对象
 * 2. JWT 过滤器验证 Token 后，也会构建 LoginUser 并放入 SecurityContext
 * 3. Controller 中可以通过 @AuthenticationPrincipal LoginUser user 获取当前登录用户
 * 4. @PreAuthorize 注解会读取 authorities 字段来判断用户是否有权限
 *
 * @Getter — Lombok 注解，自动生成所有字段的 getter 方法
 * @Builder — Lombok 注解，提供建造者模式创建对象：
 *   LoginUser.builder().id(1L).username("admin").build()
 */
@Getter
@Builder
public class LoginUser implements UserDetails {

    /** 用户ID，对应 sys_user 表的主键 */
    private Long id;

    /** 用户名，用于登录 */
    private String username;

    /** 密码（BCrypt 加密后的哈希值），登录验证时使用 */
    private String password;

    /** 是否启用，false 表示账号被禁用，无法登录 */
    private Boolean enabled;

    /**
     * 用户拥有的权限集合
     * 包含角色（如 ROLE_ADMIN）和具体权限（如 task:create）
     * Spring Security 的 @PreAuthorize 注解会检查这个集合
     */
    private Collection<? extends GrantedAuthority> authorities;

    // ===== 以下是 UserDetails 接口要求实现的方法 =====
    // 这些方法用于判断账号状态，我们暂时都返回 true（不限制）

    /** 账号是否未过期（true = 未过期，可以登录） */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /** 账号是否未锁定（true = 未锁定，可以登录） */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /** 密码是否未过期（true = 未过期，可以登录） */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 账号是否启用
     * 这里读取数据库中的 enabled 字段，管理员可以通过禁用账号来阻止用户登录
     */
    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(enabled);
    }
}
