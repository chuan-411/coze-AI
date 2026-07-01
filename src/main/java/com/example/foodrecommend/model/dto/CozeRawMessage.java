package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CozeRawMessage {
    @Schema(description = "事件类型", example = "message")
    private String event;

    @Schema(description = "数据内容", example = "{\"content\":\"hello\"}")
    private String data;
}