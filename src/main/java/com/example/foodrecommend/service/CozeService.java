package com.example.foodrecommend.service;

import com.example.foodrecommend.model.dto.ChatRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;

/**
 * Coze AI 平台服务层
 *
 * 封装了与 Coze API 交互的核心业务逻辑。
 * 
 * 使用流式调用方式：
 * 1. 调用 /v3/chat 接口（流式），设置 stream: true
 * 2. 直接从 SSE 响应中解析 conversation.message.delta 事件
 * 3. 提取 assistant 角色的消息内容并返回给前端
 */
@Service
public class CozeService {

    private static final Logger log = LoggerFactory.getLogger(CozeService.class);

    @Autowired
    private WebClient cozeWebClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${coze.api.pat}")
    private String cozePat;
    
    /**
     * 与指定的 Coze 智能体进行流式对话
     * 
     * @param botId 智能体的 ID
     * @param userMessage 用户发送的消息
     * @return Flux 流，包含解析后的文本内容（标准 SSE 格式：data: xxx）
     */
    public Flux<String> chatStream(String botId, String userMessage) {
        return Flux.create(emitter -> {
            try {
                ChatRequest request = buildChatRequest(botId, userMessage, true);
                
                log.info("开始流式调用 Coze API, botId: {}, 用户消息: {}", botId, 
                        userMessage.length() > 50 ? userMessage.substring(0, 50) + "..." : userMessage);
                
                final boolean[] hasContent = {false};
                final int[] eventCount = {0};
                final String[] currentEventType = {null};
                
                cozeWebClient.post()
                        .uri("/v3/chat")
                        .bodyValue(request)
                        .header("Authorization", "Bearer " + cozePat)
                        .header("Content-Type", "application/json")
                        .retrieve()
                        .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                        .subscribe(
                                sseEvent -> {
                                    eventCount[0]++;
                                    String eventType = sseEvent.event();
                                    String data = sseEvent.data();
                                    
                                    log.info("📨 SSE事件[{}] - 类型: {}, 数据长度: {}", 
                                            eventCount[0], 
                                            eventType != null ? eventType : "null", 
                                            data != null ? data.length() : 0);
                                    
                                    if (data == null || data.trim().isEmpty()) {
                                        return;
                                    }
                                    
                                    // 打印前5个事件的完整数据用于调试
                                    if (eventCount[0] <= 5) {
                                        log.info("📋 数据内容[{}]: {}", eventCount[0], 
                                                data.length() > 500 ? data.substring(0, 500) + "..." : data);
                                    }
                                    
                                    String content = parseCozeEvent(eventType, data);
                                    if (content != null && !content.isEmpty()) {
                                        log.info("✅ 提取到内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                                        hasContent[0] = true;
                                        emitter.next(content);
                                    } else {
                                        log.debug("📌 parseCozeEvent返回null，未转发该事件");
                                    }
                                },
                                error -> {
                                    log.error("❌ 流式调用异常: {}", error.getMessage(), error);
                                    emitter.error(new RuntimeException("AI服务暂时不可用，请稍后重试"));
                                },
                                () -> {
                                    log.info("流式调用完成, 是否收到有效内容: {}", hasContent[0]);
                                    if (!hasContent[0]) {
                                        log.warn("⚠️ 流式调用未返回任何有效内容");
                                    }
                                    emitter.complete();
                                }
                        );
            } catch (Exception e) {
                log.error("❌ Coze API 调用异常: {}", e.getMessage(), e);
                emitter.error(new RuntimeException("AI服务暂时不可用，请稍后重试"));
            }
        });
    }

    /**
     * 解析 Coze API 的 SSE 事件数据
     * 
     * Coze API 流式响应格式（标准）：
     * event: conversation.message.delta
     * data: {"id":"xxx","role":"assistant","type":"answer","content":"你"}
     * 
     * Coze API 流式响应格式（另一种）：
     * event: conversation.message.delta
     * data: {"event":"conversation.message.delta","data":{"content":"你"}}
     * 
     * @param eventType SSE 事件类型
     * @param data SSE 数据内容
     * @return 解析出的消息内容，如果无法解析则返回 null
     */
    private String parseCozeEvent(String eventType, String data) {
        if (data == null || data.trim().isEmpty()) {
            return null;
        }
        
        if ("[DONE]".equals(data.trim())) {
            return null;
        }
        
        try {
            JsonNode root = objectMapper.readTree(data);
            
            // ============================================================
            // 第一优先级：过滤 Coze 内部消息类型（不转发给前端）
            // ============================================================
            if (root.has("msg_type")) {
                String msgType = root.get("msg_type").asText();
                // 过滤掉内部处理消息，只保留 answer 类型
                if (!"answer".equals(msgType)) {
                    log.info("📌 过滤内部消息类型: {}", msgType);
                    return null;
                }
            }
            
            // ============================================================
            // 第二优先级：过滤特定的内部事件类型（在 data 字段中）
            // ============================================================
            if (root.has("event")) {
                String innerEvent = root.get("event").asText();
                if (innerEvent.startsWith("time_capsule") || 
                    innerEvent.startsWith("knowledge") || 
                    innerEvent.startsWith("tool_result") ||
                    innerEvent.startsWith("bot_info") ||
                    innerEvent.startsWith("system.") ||
                    innerEvent.equals("conversation.message.completed")) {
                    log.info("📌 过滤内部事件: {}", innerEvent);
                    return null;
                }
            }
            
            // ============================================================
            // 第三优先级：检查 SSE 事件类型，过滤非消息事件
            // ============================================================
            if (eventType != null) {
                if (eventType.startsWith("time_capsule") || 
                    eventType.startsWith("knowledge") || 
                    eventType.startsWith("tool_result") ||
                    eventType.startsWith("bot_info") ||
                    eventType.startsWith("system")) {
                    log.info("📌 过滤SSE事件类型: {}", eventType);
                    return null;
                }
            }
            
            log.debug("parseCozeEvent - eventType: {}, root字段: {}", 
                    eventType != null ? eventType : "null", 
                    root.has("role") ? "有role" : root.has("content") ? "有content" : root.has("event") ? "有event" : root.has("msg_type") ? "有msg_type" : "其他");
            
            // ========== 格式1：标准格式 ==========
            // data: {"id":"xxx","role":"assistant","type":"answer","content":"你好"}
            if (root.has("role")) {
                String role = root.get("role").asText();
                log.debug("parseCozeEvent - role: {}", role);
                
                if ("assistant".equals(role) && root.has("content")) {
                    String type = root.has("type") ? root.get("type").asText() : "";
                    log.debug("parseCozeEvent - type: {}", type);
                    
                    if ("".equals(type) || "answer".equals(type)) {
                        String content = extractTextContent(root.get("content"));
                        if (content != null && !content.isEmpty()) {
                            log.info("✅ 格式1提取内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                            return content;
                        }
                    }
                }
            }
            
            // ========== 格式2：嵌套格式（Coze API v3 流式响应）==========
            // data: {"event":"conversation.message.delta","data":{"content":"你"}}
            if (root.has("event") && root.has("data")) {
                String innerEventType = root.get("event").asText();
                JsonNode innerData = root.get("data");
                
                log.debug("parseCozeEvent - 嵌套事件类型: {}", innerEventType);
                
                if (innerData.has("role")) {
                    String role = innerData.get("role").asText();
                    if ("assistant".equals(role) && innerData.has("content")) {
                        String type = innerData.has("type") ? innerData.get("type").asText() : "";
                        if ("".equals(type) || "answer".equals(type)) {
                            String content = extractTextContent(innerData.get("content"));
                            if (content != null && !content.isEmpty()) {
                                log.info("✅ 格式2提取内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                                return content;
                            }
                        }
                    }
                }
                
                // 直接从嵌套 data 中提取 content（仅当是 conversation.message.delta 事件）
                if ("conversation.message.delta".equals(innerEventType) && innerData.has("content")) {
                    String content = extractTextContent(innerData.get("content"));
                    if (content != null && !content.isEmpty()) {
                        log.info("✅ 格式2简化提取内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                        return content;
                    }
                }
            }
            
            // ========== 格式3：data字段是字符串化的JSON（内部消息格式）==========
            if (root.has("data")) {
                JsonNode dataNode = root.get("data");
                if (dataNode.isTextual()) {
                    String dataStr = dataNode.asText();
                    try {
                        JsonNode innerRoot = objectMapper.readTree(dataStr);
                        log.debug("parseCozeEvent - data字段是字符串化JSON，重新解析");
                        
                        if (innerRoot.has("role") && "assistant".equals(innerRoot.get("role").asText())) {
                            String type = innerRoot.has("type") ? innerRoot.get("type").asText() : "";
                            if ("".equals(type) || "answer".equals(type)) {
                                if (innerRoot.has("content")) {
                                    String content = extractTextContent(innerRoot.get("content"));
                                    if (content != null && !content.isEmpty()) {
                                        return content;
                                    }
                                }
                            }
                        }
                        
                        if (innerRoot.has("content")) {
                            String content = extractTextContent(innerRoot.get("content"));
                            if (content != null && !content.isEmpty()) {
                                return content;
                            }
                        }
                    } catch (Exception e) {
                        log.debug("data字段不是字符串化JSON: {}", e.getMessage());
                    }
                } else if (dataNode.isObject()) {
                    // 如果 data 是对象，检查是否有 content 字段
                    if (dataNode.has("content")) {
                        String content = extractTextContent(dataNode.get("content"));
                        if (content != null && !content.isEmpty()) {
                            log.info("✅ 格式3对象提取内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                            return content;
                        }
                    }
                }
            }
            
            // ========== 格式4：直接提取 content（简单响应）==========
            if (root.has("content")) {
                // 检查 type 字段，只保留 answer 类型
                String type = root.has("type") ? root.get("type").asText() : "";
                if (!"answer".equals(type)) {
                    log.info("📌 过滤非answer类型: {}", type);
                    return null;
                }
                
                if (!root.has("msg_type") || "answer".equals(root.get("msg_type").asText())) {
                    String content = extractTextContent(root.get("content"));
                    if (content != null && !content.isEmpty()) {
                        log.info("✅ 格式4提取内容: {}", content.length() > 100 ? content.substring(0, 100) + "..." : content);
                        return content;
                    }
                }
            }
            
            log.warn("❌ 无法提取内容的消息, eventType: {}, data: {}", eventType, data.length() > 200 ? data.substring(0, 200) + "..." : data);
            return null;
            
        } catch (Exception e) {
            log.warn("JSON 解析失败: {}, eventType: {}, 原始数据: {}", e.getMessage(), eventType, 
                    data.length() > 200 ? data.substring(0, 200) + "..." : data);
            return null;
        }
    }
    
    /**
     * 从 JsonNode 中提取文本内容
     * 支持多种 content 格式：
     * - 直接字符串: "你好"
     * - 对象格式: {"text": "你好"}
     * - 数组格式: [{"type": "text", "text": "你好"}]
     */
    private String extractTextContent(JsonNode contentNode) {
        if (contentNode == null) {
            return null;
        }
        
        if (contentNode.isTextual()) {
            return contentNode.asText();
        }
        
        if (contentNode.isObject()) {
            if (contentNode.has("text")) {
                return contentNode.get("text").asText();
            }
            // 某些情况下 content 是 {"type":"text","data":"内容"}
            if (contentNode.has("data")) {
                return extractTextContent(contentNode.get("data"));
            }
        }
        
        if (contentNode.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode item : contentNode) {
                if (item.isTextual()) {
                    sb.append(item.asText());
                } else if (item.isObject()) {
                    if (item.has("text")) {
                        sb.append(item.get("text").asText());
                    } else if (item.has("data")) {
                        sb.append(extractTextContent(item.get("data")));
                    }
                }
            }
            return sb.toString();
        }
        
        return null;
    }

    /**
     * 构建 Coze Chat API 的请求对象
     *
     * @param botId       智能体 ID
     * @param userId      用户标识（从请求中动态获取）
     * @param userMessage 用户消息内容
     * @param stream      是否流式
     * @return 构造好的 ChatRequest 对象
     */
    private ChatRequest buildChatRequest(String botId, String userMessage, boolean stream) {
        ChatRequest request = new ChatRequest();
        request.setBot_id(botId);
        request.setUser_id("user-" + System.currentTimeMillis());
        request.setStream(stream);
        request.setAuto_save_history(false);
        
        ChatRequest.Message userMsg = new ChatRequest.Message();
        userMsg.setRole("user");
        userMsg.setContent(userMessage);
        userMsg.setContent_type("text");
        
        request.setAdditional_messages(Collections.singletonList(userMsg));
        try {
            String requestBody = objectMapper.writeValueAsString(request);
            log.info("📤 请求体: {}", requestBody.length() > 200 ? requestBody.substring(0, 200) + "..." : requestBody);
        } catch (Exception e) {
            log.warn("无法序列化请求体: {}", e.getMessage());
        }
        return request;
    }
}
