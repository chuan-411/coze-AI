package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("season_recommendation")
public class SeasonRecommendation {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "季节名称(spring/summer/autumn/winter)", example = "spring")
    private String seasonName;

    @Schema(description = "开始月份", example = "3")
    private Integer monthStart;

    @Schema(description = "结束月份", example = "5")
    private Integer monthEnd;

    @Schema(description = "推荐标题", example = "万物尝鲜 · 清淡开胃")
    private String title;

    @Schema(description = "季节描述", example = "春回大地，食材鲜嫩上市")
    private String description;

    @Schema(description = "季节表情", example = "🌱")
    private String emoji;

    @Schema(description = "推荐菜品名称", example = "东北饺子")
    private String dishName;

    @Schema(description = "菜品图标", example = "🥟")
    private String dishIcon;

    @Schema(description = "推荐理由", example = "初春野菜入馅，鲜香解腻")
    private String dishReason;

    @Schema(description = "排序序号", example = "1")
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;
}