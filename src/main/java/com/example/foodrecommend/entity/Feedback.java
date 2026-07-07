package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("feedback")
public class Feedback {

    @TableId(type = IdType.AUTO)
    @Schema(description = "反馈ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "用户名", example = "张三")
    private String userName;

    @Schema(description = "餐厅ID", example = "1")
    private Long restaurantId;

    @Schema(description = "反馈内容", example = "菜品很不错")
    private String content;

    @Schema(description = "评分（1-5）", example = "4")
    private Integer rating;

    @Schema(description = "商家回复", example = "谢谢您的评价")
    private String reply;

    @Schema(description = "回复时间", example = "2026-07-01T12:00:00")
    private LocalDateTime replyTime;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;
}