package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("suggestion")
public class Suggestion {

    @TableId(type = IdType.AUTO)
    @Schema(description = "建议ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "用户名", example = "张三")
    private String userName;

    @Schema(description = "用户邮箱", example = "zhangsan@example.com")
    private String userEmail;

    @Schema(description = "类型", example = "菜品建议")
    private String type;

    @Schema(description = "标题", example = "增加素食选项")
    private String title;

    @Schema(description = "内容", example = "建议增加更多素食菜品")
    private String content;

    @Schema(description = "状态（pending/processed/rejected）", example = "pending")
    private String status;

    @Schema(description = "管理员回复", example = "感谢建议，我们会考虑")
    private String reply;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间", example = "2026-07-01T12:00:00")
    private LocalDateTime updateTime;

    @TableLogic
    @Schema(description = "是否删除（0-正常，1-删除）", example = "0")
    private Integer isDeleted;
}