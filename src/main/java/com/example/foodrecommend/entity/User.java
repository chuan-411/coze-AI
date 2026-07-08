package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    @Schema(description = "用户ID", example = "1")
    private Long id;

    @Schema(description = "用户名", example = "admin")
    private String username;

    @Schema(description = "加密密码", example = "******", accessMode = Schema.AccessMode.READ_ONLY)
    private String password;

    @Schema(description = "邮箱", example = "admin@example.com")
    private String email;

    @Schema(description = "头像URL", example = "/uploads/avatars/1_123456.jpg")
    private String avatar;

    @Schema(description = "偏好城市", example = "北京")
    private String preferCity;

    @Schema(description = "偏好菜系", example = "川菜")
    private String preferCuisine;

    @Schema(description = "角色", example = "user")
    private String role;

    @Schema(description = "审核状态: pending-待审核, approved-已通过, rejected-已拒绝", example = "pending")
    private String auditStatus;

    @TableLogic
    @Schema(description = "是否删除（0-正常，1-删除）", example = "0")
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间", example = "2026-07-01T12:00:00")
    private LocalDateTime updateTime;

    @Schema(description = "登录失败次数", example = "0")
    private Integer failCount;

    @Schema(description = "账号锁定时间（为空表示未锁定）", example = "2026-07-01T12:00:00")
    private LocalDateTime lockTime;
}