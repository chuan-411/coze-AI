package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录响应 DTO
 * 
 * 【双 Token 机制】
 * 该响应包含两个 Token：
 * - Access Token（token）：用于日常 API 认证，有效期较短（默认24小时）
 * - Refresh Token（refreshToken）：用于在 Access Token 过期时获取新的 Access Token，有效期更长（默认7天）
 * 
 * 【使用流程】
 * 1. 用户登录成功后，前端保存两个 Token 到 localStorage
 * 2. 日常请求使用 Access Token（放在 Authorization 请求头）
 * 3. 当 Access Token 过期返回 401 时，前端使用 Refresh Token 调用刷新接口
 * 4. 刷新接口验证 Refresh Token 有效后，返回新的 Access Token
 * 5. 前端用新的 Access Token 继续请求
 */
@Data
public class LoginResponse {
    /**
     * Access Token（访问令牌）
     * 用于日常 API 请求的身份认证，有效期较短以减少泄露风险
     */
    @Schema(description = "Access Token（访问令牌）", example = "eyJhbGciOiJIUzI1NiIs...")
    private String token;

    /**
     * Refresh Token（刷新令牌）
     * 用于在 Access Token 过期时获取新的 Access Token，有效期更长
     */
    @Schema(description = "Refresh Token（刷新令牌）", example = "eyJhbGciOiJIUzI1NiIs...")
    private String refreshToken;

    /**
     * 用户信息
     * 包含登录用户的基本信息，用于前端展示
     */
    @Schema(description = "用户信息")
    private UserInfo userInfo;

    /**
     * 用户信息内部类
     */
    @Data
    public static class UserInfo {
        @Schema(description = "用户ID", example = "1")
        private Long id;

        @Schema(description = "用户名", example = "admin")
        private String username;

        @Schema(description = "邮箱", example = "admin@example.com")
        private String email;

        @Schema(description = "头像URL", example = "/uploads/avatars/1_123456.jpg")
        private String avatar;

        @Schema(description = "角色", example = "manager")
        private String role;

        @Schema(description = "偏好城市", example = "北京")
        private String preferCity;
    }
}