package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName(value = "favorite", autoResultMap = true)
public class Favorite {

    @TableId(type = IdType.AUTO)
    @Schema(description = "收藏ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "餐厅ID", example = "1")
    private Long restaurantId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "收藏时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @TableLogic
    @Schema(description = "是否删除（0-正常，1-删除）", example = "0")
    private Integer isDeleted;
}