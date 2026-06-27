package com.example.foodrecommend.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Notice {
    @JsonSerialize(using = ToStringSerializer.class)   // ✅ 转为字符串
    private Long id;
    private String title;
    private String content;
    private Integer status;  // 1-发布 0-草稿
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}