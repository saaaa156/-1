package com.oai.trafficdrone.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 【SecurityBeansConfig.java — 安全相关 Bean 配置】
 *
 * 为什么要单独拆出来？
 * 如果把 PasswordEncoder 放在 SecurityConfig 里，会导致循环依赖：
 *   SecurityConfig → JwtAuthenticationFilter → UserAuthService → PasswordEncoder → SecurityConfig
 * 拆到独立配置类中可以打破这个循环。
 *
 * @Configuration — 标记为 Spring 配置类，启动时自动加载
 */
@Configuration
public class SecurityBeansConfig {

    /**
     * 密码编码器 — 使用 BCrypt 算法
     *
     * BCrypt 是目前最推荐的密码哈希算法，特点：
     * 1. 单向加密：只能加密不能解密，即使数据库泄露也无法还原明文密码
     * 2. 自带盐值（salt）：每次加密结果不同，防止彩虹表攻击
     * 3. 可调节计算强度：默认强度为 10（2^10 = 1024 次迭代）
     *
     * 使用场景：
     * - 注册时：passwordEncoder.encode("明文密码") → 存入数据库的哈希值
     * - 登录时：passwordEncoder.matches("明文密码", "数据库哈希值") → true/false
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}