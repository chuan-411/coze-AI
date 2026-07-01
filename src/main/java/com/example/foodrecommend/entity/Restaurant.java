package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("restaurant")
public class Restaurant {

    @TableId(type = IdType.AUTO)
    @Schema(description = "餐厅ID", example = "1")
    private Long id;

    @Schema(description = "餐厅名称", example = "海底捞")
    private String name;

    @Schema(description = "地址", example = "北京市朝阳区")
    private String address;

    @Schema(description = "城市", example = "北京")
    private String city;

    @TableField("category")
    @Schema(description = "菜系（数据库字段category）", example = "火锅")
    private String cuisine;

    @Schema(description = "人均价格", example = "100.0")
    private BigDecimal avgPrice;

    @Schema(description = "评分", example = "4.5")
    private BigDecimal rating;

    @Schema(description = "图片URL", example = "http://example.com/image.jpg")
    private String imageUrl;

    @Schema(description = "简介", example = "这家店火锅很好吃")
    private String description;

    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @Schema(description = "关联店主用户ID", example = "1")
    private Long userId;
}