package com.oai.trafficdrone.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 【文件8：JwtTokenProvider.java — JWT 令牌工具类】
 *
 * JWT（JSON Web Token）是前后端分离项目中最常用的身份认证方案。
 *
 * JWT 的结构（三段式，用 . 分隔）：
 *   Header.Payload.Signature
 *   例如：eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwidXNlcm5hbWUiOiJhZG1pbiJ9.xxxxx
 *
 * 认证流程：
 *   1. 用户登录 → 后端验证密码 → 调用 createToken() 生成 JWT → 返回给前端
 *   2. 前端将 JWT 存入 localStorage
 *   3. 之后每次请求，前端在 Header 中携带：Authorization: Bearer <token>
 *   4. 后端 JwtAuthenticationFilter 拦截请求 → 调用 validateToken() 验证
 *   5. 验证通过 → 调用 getUserId() 提取用户ID → 查询用户信息 → 放入安全上下文
 *
 * @Component — 注册为 Spring Bean，可被其他类注入使用
 * @RequiredArgsConstructor — Lombok 自动生成构造函数
 */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    /**
     * JWT 签名密钥（从 application.yml 的 app.jwt-secret 读取）
     * 这个密钥用于对 Token 进行签名和验证，必须保密！
     * 要求至少 32 字节（256 位），用于 HMAC-SHA256 算法
     */
    @Value("${app.jwt-secret}")
    private String secret;

    /**
     * Token 过期时间（秒），默认 86400 秒 = 24 小时
     * 过期后用户需要重新登录获取新 Token
     */
    @Value("${app.jwt-expire-seconds:86400}")
    private Long expireSeconds;

    /** HMAC-SHA 签名密钥对象，由 secret 字符串生成 */
    private SecretKey secretKey;

    /**
     * Bean 初始化后执行（@PostConstruct）
     * 将字符串形式的密钥转换为 SecretKey 对象
     * 使用 HMAC-SHA 算法，密钥长度决定了安全强度
     */
    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 创建 JWT Token
     *
     * @param userId   用户ID，存入 Token 的 subject 字段（主体标识）
     * @param username 用户名，存入自定义的 claim 字段
     * @return 生成的 JWT 字符串
     *
     * Token 内容（Payload 部分）：
     *   {
     *     "sub": "1",              // subject = 用户ID
     *     "username": "admin",     // 自定义字段 = 用户名
     *     "iat": 1700000000,       // issuedAt = 签发时间
     *     "exp": 1700086400        // expiration = 过期时间
     *   }
     */
    public String createToken(Long userId, String username) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expireSeconds * 1000); // 毫秒 = 秒 × 1000
        return Jwts.builder()
                .subject(String.valueOf(userId))    // 设置主体（用户ID）
                .claim("username", username)         // 设置自定义声明（用户名）
                .issuedAt(now)                       // 设置签发时间
                .expiration(expiry)                  // 设置过期时间
                .signWith(secretKey)                 // 使用密钥签名（HMAC-SHA256）
                .compact();                          // 生成最终的 Token 字符串
    }

    /**
     * 验证 Token 是否有效
     *
     * 验证内容包括：
     * 1. Token 格式是否正确（三段式）
     * 2. 签名是否匹配（防篡改）
     * 3. 是否已过期
     *
     * @param token JWT 字符串
     * @return true = 有效，false = 无效（格式错误/签名不匹配/已过期）
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token);
            return true;
        } catch (Exception ex) {
            // 任何异常都表示 Token 无效（过期、篡改、格式错误等）
            return false;
        }
    }

    /**
     * 从 Token 中提取用户ID
     *
     * 解析 Token 的 Payload 部分，获取 subject 字段（即用户ID）
     * 注意：调用此方法前应先调用 validateToken() 确保 Token 有效
     *
     * @param token JWT 字符串
     * @return 用户ID
     */
    public Long getUserId(String token) {
        Claims claims = Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token).getPayload();
        return Long.valueOf(claims.getSubject());
    }
}
