package com.example.foodrecommend.model.dto;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
public class LoginRequest {
    @Schema(description = "用户名", example = "admin")
    private String username;
    @Schema(description = "密码", example = "123456")
    private String password;
    @Schema(description = "是否记住我", example = "false")
    private Boolean rememberMe = false;
}