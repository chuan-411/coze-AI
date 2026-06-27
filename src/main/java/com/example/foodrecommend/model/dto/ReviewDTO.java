package com.example.foodrecommend.model.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReviewDTO {
    private Long id;
    private String username;        // ✅ 用户名
    private String restaurantName;  // ✅ 餐厅名
    private Integer rating;
    private String comment;
    private LocalDateTime createTime;
}