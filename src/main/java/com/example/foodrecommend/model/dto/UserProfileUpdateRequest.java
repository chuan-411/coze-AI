package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class UserProfileUpdateRequest {

    @Schema(description = "用户名", example = "newUsername")
    private String username;

    @Schema(description = "邮箱", example = "new@example.com")
    private String email;

    @Schema(description = "偏好城市", example = "北京")
    private String preferCity;

    @Schema(description = "偏好菜系", example = "川菜")
    private String preferCuisine;
}