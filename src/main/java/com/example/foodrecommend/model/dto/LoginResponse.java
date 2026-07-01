package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class LoginResponse {
    @Schema(description = "JWT Token", example = "eyJhbGciOiJIUzI1NiIs...")
    private String token;

    @Schema(description = "用户信息")
    private UserInfo userInfo;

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