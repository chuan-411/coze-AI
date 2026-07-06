package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notice")
public class Notice {

    @TableId(type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "公告ID", example = "1")
    private Long id;

    @Schema(description = "标题", example = "系统升级通知")
    private String title;

    @Schema(description = "内容", example = "系统将于今晚升级")
    private String content;

    @Schema(description = "状态：1-发布 0-草稿", example = "1")
    private Integer status;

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