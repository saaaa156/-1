package com.oai.trafficdrone.config;

import com.oai.trafficdrone.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 【文件7：SecurityConfig.java — Spring Security 安全配置】
 *
 * 这是整个系统安全机制的核心配置文件，决定了：
 * 1. 哪些接口需要登录才能访问，哪些不需要
 * 2. 如何验证用户身份（JWT Token）
 * 3. 未登录/无权限时返回什么错误
 * 4. 跨域请求（CORS）如何处理
 *
 * @Configuration — 标记为 Spring 配置类
 * @EnableMethodSecurity — 开启方法级别的权限控制，允许在 Controller 方法上使用
 *   @PreAuthorize("hasAuthority('task:create')") 这样的注解来控制权限
 * @RequiredArgsConstructor — Lombok 注解，自动注入 jwtAuthenticationFilter
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    // JWT 认证过滤器，用于拦截每个请求并验证 Token
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 安全过滤链配置 — 这是 Spring Security 的核心配置方法
     * 定义了 HTTP 请求的安全规则
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 1. 关闭 CSRF 防护（因为我们用 JWT Token，不用 Cookie，所以不需要 CSRF）
                .csrf(csrf -> csrf.disable())

                // 2. 开启 CORS 跨域支持（前端 localhost:5173 访问后端 localhost:8080 属于跨域）
                .cors(Customizer.withDefaults())

                // 3. 设置会话管理为无状态（STATELESS）
                // 传统网站用 Session 保存登录状态，我们用 JWT Token，不需要 Session
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. 自定义异常处理：未登录和无权限时返回 JSON 格式的错误信息
                .exceptionHandling(ex -> ex
                        // 未登录时（没有 Token 或 Token 无效）返回 401
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录状态已失效\",\"data\":null}");
                        })
                        // 已登录但权限不足时返回 403
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"code\":403,\"message\":\"无权限访问\",\"data\":null}");
                        })
                )

                // 5. 配置 URL 访问规则
                .authorizeHttpRequests(auth -> auth
                        // 这些路径不需要登录就能访问（白名单）
                        .requestMatchers(
                                "/api/auth/**",    // 登录、注册接口
                                "/uploads/**",     // 上传的文件（证据图片等）
                                "/error"           // 错误页面
                        ).permitAll()              // permitAll = 允许所有人访问
                        // 管理员专属接口
                        .requestMatchers("/api/admin/**").hasAuthority("ROLE_ADMIN")
                        // 其他所有接口都需要登录（携带有效 Token）
                        .anyRequest().authenticated()
                )

                // 6. 在 Spring Security 默认的用户名密码过滤器之前，插入我们的 JWT 过滤器
                // 这样每个请求都会先经过 JWT 过滤器验证 Token
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * CORS 跨域配置
     *
     * 什么是跨域？浏览器的安全策略规定：网页只能请求同源（相同协议+域名+端口）的接口。
     * 前端运行在 http://localhost:5173，后端在 http://localhost:8080，端口不同就是跨域。
     * 这里配置允许前端跨域访问后端 API。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));       // 允许所有来源
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")); // 允许的 HTTP 方法
        configuration.setAllowedHeaders(List.of("*"));              // 允许所有请求头（包括 Authorization）
        configuration.setAllowCredentials(true);                    // 允许携带凭证（Cookie、Token）

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);     // 对所有路径生效
        return source;
    }
}