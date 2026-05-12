package com.oai.trafficdrone.security;

import com.oai.trafficdrone.system.service.UserAuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 【文件9：JwtAuthenticationFilter.java — JWT 认证过滤器】
 *
 * 这是整个认证机制的"守门员"，每个 HTTP 请求都会经过这个过滤器。
 *
 * 继承 OncePerRequestFilter：保证每个请求只执行一次过滤（防止重复过滤）
 *
 * 工作流程（每次请求都会执行）：
 *   1. 从请求头 Authorization 中提取 Token
 *   2. 如果 Token 存在且有效 → 解析出用户ID
 *   3. 根据用户ID查询数据库，获取完整用户信息（LoginUser）
 *   4. 将用户信息放入 Spring Security 的安全上下文（SecurityContext）
 *   5. 后续的 Controller 就可以通过 @AuthenticationPrincipal 获取当前用户
 *   6. @PreAuthorize 注解也能正常工作（因为权限信息已在上下文中）
 *
 * 如果没有 Token 或 Token 无效：
 *   → 不设置安全上下文 → 访问需要认证的接口时会被 SecurityConfig 拦截返回 401
 *
 * @Component — 注册为 Spring Bean
 * @RequiredArgsConstructor — Lombok 自动注入 jwtTokenProvider 和 userAuthService
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** JWT 令牌工具，用于验证 Token 和提取用户ID */
    private final JwtTokenProvider jwtTokenProvider;

    /** 用户认证服务，用于根据用户ID查询完整用户信息 */
    private final UserAuthService userAuthService;

    /**
     * 过滤器核心方法 — 每个请求都会执行
     *
     * @param request     HTTP 请求对象
     * @param response    HTTP 响应对象
     * @param filterChain 过滤器链，调用 doFilter 将请求传递给下一个过滤器
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 第1步：从请求头中提取 JWT Token
        String token = resolveToken(request);

        // 第2步：验证 Token 是否存在且有效（未过期、未篡改）
        if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {

            // 第3步：从 Token 中解析出用户ID
            Long userId = jwtTokenProvider.getUserId(token);

            // 第4步：根据用户ID查询数据库，获取完整的用户信息（包含角色和权限）
            LoginUser loginUser = userAuthService.loadUserById(userId);

            if (loginUser != null) {
                // 第5步：创建 Spring Security 的认证令牌
                // 参数：principal（用户主体）、credentials（凭证，JWT模式下为null）、authorities（权限列表）
                UsernamePasswordAuthenticationToken authenticationToken =
                        new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());

                // 附加请求详情（IP地址、SessionID等），用于安全审计
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // 第6步：将认证信息放入安全上下文
                // 之后 Controller 中就可以通过以下方式获取当前用户：
                //   @AuthenticationPrincipal LoginUser user
                //   SecurityContextHolder.getContext().getAuthentication().getPrincipal()
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        // 无论是否认证成功，都要继续执行过滤器链（让请求到达 Controller）
        // 如果未认证，SecurityConfig 中的规则会拦截并返回 401
        filterChain.doFilter(request, response);
    }

    /**
     * 从 HTTP 请求头中提取 JWT Token
     *
     * 前端发送请求时会在 Header 中携带：
     *   Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.xxxxx.xxxxx
     *
     * 这里需要去掉 "Bearer " 前缀，只保留 Token 部分
     *
     * @param request HTTP 请求
     * @return Token 字符串，如果不存在则返回 null
     */
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7); // "Bearer ".length() == 7
        }
        return null;
    }
}
