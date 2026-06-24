package com.example.foodrecommend.model.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChatRequest {
    private String bot_id;
    private String user_id;
    private Boolean stream;
    private List<Message> additional_messages;

    @Data
    public static class Message {
        private String role;
        private String content;
        private String content_type;
    }
}