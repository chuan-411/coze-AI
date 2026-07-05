package com.example.foodrecommend.service;

import com.example.foodrecommend.model.dto.ChatRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Collections;
/**
 * Coze AI 平台服务层
 *
 * 封装了与 Coze API 交互的核心业务逻辑，包括构建请求参数、调用流式对话接口等。
 *
 * 该类使用响应式 WebClient 发起 HTTP 请求，并返回 Flux 流，支持 Server-Sent Events (SSE) 流式响应。
 * 服务调用方可以通过订阅该 Flux 实时接收 AI 生成的文本片段（逐词/逐句输出）。
 *
 */
@Service
public class CozeService {
    // ======================== 依赖注入 ========================

    /**
     * 用于调用 Coze API 的 WebClient 实例
     * 该实例由 CozeConfig 配置类提供，已包含基础 URL 和认证头（Bearer Token）。
     */
    @Autowired
    private WebClient cozeWebClient;
    /**
     * 推荐智能体的 Bot ID（从配置文件中读取）
     * 该 ID 对应 Coze 平台中创建的推荐机器人，用于通用推荐场景。
     */
    @Value("${coze.api.bot.recommend}")
    private String recommendBotId;
    // ======================== 公共方法 ========================
    /**
     * 与指定的 Coze 智能体进行流式对话
     * @param botId 智能体的 ID
     * @param userMessage 用户发送的消息
     * @return 一个 Flux 流，包含从 Coze 返回的原始数据
     */
    public Flux<String> chatStream(String botId, String userMessage) {
        //1.构建请求对象
        ChatRequest request = buildChatRequest(botId, userMessage);
        //2.发起POST请求，接收流式响应
        return cozeWebClient.post()
                .uri("/v3/chat")   //Coze API的聊天端点
                .bodyValue(request)  //设置请求体
                .retrieve()  //获取响应体
                .bodyToFlux(String.class)  //将响应流解析为String 流
                .doOnNext(data -> System.out.println("收到Coze数据: " + data));  // 日志打印（仅调试）
    }
    // ======================== 私有辅助方法 ========================

    /**
     * 构建 Coze Chat API 的请求对象
     *
     * 按照 Coze API 规范构造 ChatRequest，主要包含：
     * - bot_id：智能体 ID
     * - user_id：用户标识（固定值或动态生成）
     * - stream：是否启用流式（固定为 true）
     * - additional_messages：对话消息列表（此处仅包含当前用户消息）
     *
     * @param botId       智能体 ID
     * @param userMessage 用户消息内容
     * @return 构造好的 ChatRequest 对象
     */
    private ChatRequest buildChatRequest(String botId, String userMessage) {
        //1.创建请求对象
        ChatRequest request = new ChatRequest();
        request.setBot_id(botId);
        request.setUser_id("user-123");
        request.setStream(true);
        //2.构建消息对象
        ChatRequest.Message userMsg = new ChatRequest.Message();
        userMsg.setRole("user");
        userMsg.setContent(userMessage);
        userMsg.setContent_type("text");
        //3。将消息添加到 additional_messages 列表
        request.setAdditional_messages(Collections.singletonList(userMsg));
        return request;
    }
}