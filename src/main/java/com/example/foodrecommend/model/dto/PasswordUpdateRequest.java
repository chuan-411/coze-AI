package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class PasswordUpdateRequest {

    @Schema(description = "旧密码", example = "old123")
    private String oldPassword;

    @Schema(description = "新密码", example = "new123")
    private String newPassword;
}