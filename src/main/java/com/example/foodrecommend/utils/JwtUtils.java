package com.example.foodrecommend.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 * 
 * 【功能说明】
 * 该类负责 JWT Token 的生成、解析和验证，支持双 Token 机制：
 * - Access Token（访问令牌）：用于日常 API 认证，有效期较短（默认24小时）
 * - Refresh Token（刷新令牌）：用于在 Access Token 过期时获取新的 Access Token，有效期更长（默认7天）
 * 
 * 【设计原则】
 * 1. 安全性：使用 HMAC-SHA256 签名算法，密钥长度至少32字节
 * 2. 可扩展性：支持通过配置文件调整过期时间
 * 3. 兼容性：保持与原有单 Token 机制的向后兼容
 */
@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${jwt.secret}")
    private String secret;

    /**
     * Access Token 过期时间（毫秒），默认24小时
     */
    @Value("${jwt.expiration}")
    private Long expiration;

    /**
     * Refresh Token 过期时间（毫秒），默认7天
     * 计算公式：7天 × 24小时 × 60分钟 × 60秒 × 1000毫秒
     */
    @Value("${jwt.refresh-expiration:604800000}")
    private Long refreshExpiration;

    /**
     * 长期 Refresh Token 过期时间（毫秒），默认30天（记住我功能使用）
     * 计算公式：30天 × 24小时 × 60分钟 × 60秒 × 1000毫秒
     */
    @Value("${jwt.long-refresh-expiration:2592000000}")
    private Long longRefreshExpiration;

    /**
     * 获取签名密钥
     * 
     * JWT 使用 HMAC-SHA256 算法进行签名，需要一个至少32字节的密钥。
     * 密钥从配置文件读取，确保生产环境使用安全的密钥。
     * 
     * @return SecretKey 签名密钥
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT 密钥长度必须至少 32 个字符，当前长度：" + keyBytes.length);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成 Access Token（访问令牌）
     * 
     * Access Token 用于日常 API 请求的身份认证，有效期较短以减少泄露风险。
     * Token 中包含用户的基本信息（用户名、角色、用户ID）。
     * 
     * @param username 用户名
     * @param role 用户角色（如：manager、boss、user）
     * @param userId 用户ID
     * @return String JWT Access Token
     */
    public String generateToken(String username, String role, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("userId", userId);
        claims.put("tokenType", "access"); // 标记为访问令牌

        String token = Jwts.builder()
                .claims(claims)
                .subject(username)  // 用户名存储在 subject 中
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();

        log.info("生成 Access Token，userId={}", userId);
        return token;
    }

    /**
     * 生成 Refresh Token（刷新令牌）
     * 
     * Refresh Token 用于在 Access Token 过期时获取新的 Access Token。
     * 其有效期比 Access Token 更长（默认7天），且不包含敏感业务信息，
     * 只保留必要的身份标识（用户名、用户ID）。
     * 
     * 【安全设计】
     * 1. Refresh Token 存储在后端数据库中，用于验证有效性
     * 2. 相比 Access Token，Refresh Token 包含更少的业务信息
     * 3. 一旦泄露，可以通过后端数据库快速失效
     * 
     * @param username 用户名
     * @param userId 用户ID
     * @return String JWT Refresh Token
     */
    public String generateRefreshToken(String username, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("tokenType", "refresh"); // 标记为刷新令牌

        String token = Jwts.builder()
                .claims(claims)
                .subject(username)  // 用户名存储在 subject 中
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(getSigningKey())
                .compact();

        log.info("生成 Refresh Token，userId={}", userId);
        return token;
    }

    /**
     * 生成长期 Refresh Token（记住我功能使用）
     * 
     * 当用户勾选"记住我"时，使用此方法生成有效期更长的 Refresh Token（默认30天），
     * 使用户在较长时间内无需重新登录即可自动刷新 Access Token。
     * 
     * @param username 用户名
     * @param userId 用户ID
     * @return String JWT Refresh Token（长期）
     */
    public String generateLongRefreshToken(String username, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("tokenType", "refresh"); // 标记为刷新令牌
        claims.put("rememberMe", true); // 标记为记住我令牌

        String token = Jwts.builder()
                .claims(claims)
                .subject(username)  // 用户名存储在 subject 中
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + longRefreshExpiration))
                .signWith(getSigningKey())
                .compact();

        log.info("生成长期 Refresh Token（记住我），userId={}", userId);
        return token;
    }

    /**
     * 从 Token 中获取用户名
     * 
     * @param token JWT Token
     * @return String 用户名
     */
    public String getUsernameFromToken(String token) {
        return getClaims(token).getSubject();
    }

    /**
     * 从 Token 中获取用户角色
     * 
     * @param token JWT Token
     * @return String 用户角色
     */
    public String getRoleFromToken(String token) {
        return getClaims(token).get("role", String.class);
    }

    /**
     * 从 Token 中获取用户 ID
     * 
     * @param token JWT Token
     * @return Long 用户ID
     */
    public Long getUserIdFromToken(String token) {
        if (token == null || token.isEmpty()) {
            log.warn("Token 为空");
            return null;
        }
        try {
            Claims claims = getClaims(token);
            Long userId = claims.get("userId", Long.class);
            log.debug("从 Token 解析 userId={}", userId);
            return userId;
        } catch (Exception e) {
            log.error("Token 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取 Token 的过期时间
     * 
     * @param token JWT Token
     * @return Date 过期时间，如果解析失败返回 null
     */
    public Date getExpirationFromToken(String token) {
        try {
            return getClaims(token).getExpiration();
        } catch (Exception e) {
            log.error("获取 Token 过期时间失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 判断 Token 是否已过期
     * 
     * @param token JWT Token
     * @return boolean true-已过期，false-未过期
     */
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getClaims(token).getExpiration();
            return expiration.before(new Date());
        } catch (ExpiredJwtException e) {
            // Token 已过期，直接返回 true
            return true;
        } catch (Exception e) {
            log.error("判断 Token 是否过期失败: {}", e.getMessage());
            return true;
        }
    }

    /**
     * 判断是否为 Refresh Token
     * 
     * 通过 claims 中的 tokenType 字段判断 Token 类型。
     * 
     * @param token JWT Token
     * @return boolean true-Refresh Token，false-Access Token 或其他
     */
    public boolean isRefreshToken(String token) {
        try {
            String tokenType = getClaims(token).get("tokenType", String.class);
            return "refresh".equals(tokenType);
        } catch (Exception e) {
            log.error("判断 Token 类型失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 解析 Token，获取 Claims
     * 
     * 内部方法，用于统一解析 Token 的逻辑。
     * 
     * @param token JWT Token
     * @return Claims Token 中的声明信息
     */
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 验证 Token 是否有效（不检查过期）
     * 
     * 只验证签名和格式，不检查过期时间。
     * 
     * @param token JWT Token
     * @return boolean true-有效，false-无效
     */
    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 验证 Token 是否有效（包含过期检查）
     * 
     * 完整验证：签名、格式、过期时间。
     * 
     * @param token JWT Token
     * @return boolean true-有效，false-无效或已过期
     */
    public boolean validateTokenWithExpiration(String token) {
        try {
            Claims claims = getClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }
}