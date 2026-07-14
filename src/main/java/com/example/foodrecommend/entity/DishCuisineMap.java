package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("dish_cuisine_map")
public class DishCuisineMap {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "菜品名称", example = "火锅")
    private String dishName;

    @Schema(description = "菜系名称", example = "火锅")
    private String cuisine;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;
}