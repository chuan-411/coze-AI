package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CozeStreamChunk {
    @Schema(description = "事件类型", example = "message")
    private String event;

    @Schema(description = "数据")
    private CozeData data;

    @Data
    public static class CozeData {
        @Schema(description = "文本内容", example = "推荐一家川菜馆")
        private String content;

        @Schema(description = "类型", example = "text")
        private String type;
    }
}