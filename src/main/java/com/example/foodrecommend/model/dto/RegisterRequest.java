package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class RegisterRequest {

    @Schema(description = "用户名", example = "user123")
    private String username;

    @Schema(description = "密码", example = "password123")
    private String password;

    @Schema(description = "邮箱", example = "user@example.com")
    private String email;

    @Schema(description = "角色", example = "user")
    private String role;
}