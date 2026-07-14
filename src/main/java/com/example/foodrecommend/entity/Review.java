package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    @Schema(description = "评论ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "餐厅ID", example = "1")
    private Long restaurantId;

    @Schema(description = "评分（1-5）", example = "4")
    private Integer rating;

    @Schema(description = "评论内容", example = "味道很好")
    private String comment;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @TableField(exist = false)
    @Schema(description = "用户名（关联字段）", example = "张三")
    private String username;

    @TableField(exist = false)
    @Schema(description = "用户头像（关联字段）", example = "/uploads/avatars/1.jpg")
    private String userAvatar;

    @TableField(exist = false)
    @Schema(description = "餐厅名（关联字段）", example = "海底捞")
    private String restaurantName;

    @Schema(description = "商家回复内容", example = "感谢您的评价")
    private String reply;

    @Schema(description = "商家回复时间", example = "2026-07-01T10:00:00")
    private LocalDateTime replyTime;
}