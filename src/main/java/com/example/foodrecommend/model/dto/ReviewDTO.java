package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReviewDTO {
    @Schema(description = "评论ID", example = "1")
    private Long id;

    @Schema(description = "用户名", example = "张三")
    private String username;

    @Schema(description = "餐厅名", example = "海底捞")
    private String restaurantName;

    @Schema(description = "评分", example = "4")
    private Integer rating;

    @Schema(description = "评论内容", example = "很好吃，服务好")
    private String comment;

    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;
}