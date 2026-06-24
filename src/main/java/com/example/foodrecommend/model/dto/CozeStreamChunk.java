package com.example.foodrecommend.model.dto;

import lombok.Data;

@Data
public class CozeStreamChunk {
    private String event;
    private CozeData data;

    @Data
    public static class CozeData {
        private String content;
        private String type;
    }
}