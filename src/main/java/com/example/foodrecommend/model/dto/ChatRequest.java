package com.example.foodrecommend.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;

@Data
public class ChatRequest {
    @Schema(description = "机器人ID", example = "123456")
    private String bot_id;

    @Schema(description = "用户ID", example = "user_001")
    private String user_id;

    @Schema(description = "是否流式输出", example = "true")
    private Boolean stream;

    @Schema(description = "附加消息列表")
    private List<Message> additional_messages;

    @Data
    public static class Message {
        @Schema(description = "角色", example = "user")
        private String role;

        @Schema(description = "消息内容", example = "推荐餐厅")
        private String content;

        @Schema(description = "内容类型", example = "text")
        private String content_type;
    }
}