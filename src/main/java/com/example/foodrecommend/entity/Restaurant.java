package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("restaurant")  // 对应数据库中的 restaurant 表
public class Restaurant {

    @TableId(type = IdType.AUTO)  // 主键自增
    private Long id;

    private String name;

    private String address;       // 表里有 address

    private String city;          // 表里有 city

    // 【注意】表里字段名是 category，但 Java 里习惯叫 cuisine
    // 用 @TableField 告诉 MyBatis-Plus 映射到数据库的 category 列
    @TableField("category")
    private String cuisine;

    private BigDecimal avgPrice;  // 表里有 avg_price（MyBatis-Plus 会自动把驼峰转成下划线）

    private BigDecimal rating;    // 表里有 rating

    private String imageUrl;      // 表里有 image_url

    private String description;   // 表里有 description

    private LocalDateTime createTime;  // 表里有 create_time

    private Long userId;      // 新增字段：关联店主用户ID
}