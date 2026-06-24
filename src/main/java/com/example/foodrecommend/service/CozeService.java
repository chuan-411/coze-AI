package com.example.foodrecommend.service;

import com.example.foodrecommend.model.dto.ChatRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Collections;

@Service
public class CozeService {

    @Autowired
    private WebClient cozeWebClient;

    @Value("${coze.api.bot.recommend}")
    private String recommendBotId;

    /**
     * 与指定的 Coze 智能体进行流式对话
     * @param botId 智能体的 ID
     * @param userMessage 用户发送的消息
     * @return 一个 Flux 流，包含从 Coze 返回的原始数据
     */
    public Flux<String> chatStream(String botId, String userMessage) {
        ChatRequest request = buildChatRequest(botId, userMessage);

        return cozeWebClient.post()
                .uri("/v3/chat")
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class)
                .doOnNext(data -> System.out.println("收到Coze数据: " + data));  // 添加这行
    }

    private ChatRequest buildChatRequest(String botId, String userMessage) {
        ChatRequest request = new ChatRequest();
        request.setBot_id(botId);
        request.setUser_id("user-123");
        request.setStream(true);

        ChatRequest.Message userMsg = new ChatRequest.Message();
        userMsg.setRole("user");
        userMsg.setContent(userMessage);
        userMsg.setContent_type("text");

        request.setAdditional_messages(Collections.singletonList(userMsg));
        return request;
    }
}