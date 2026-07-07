package com.example.foodrecommend.service;

import com.example.foodrecommend.model.dto.ChatRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Coze AI 平台服务层
 * <p>
 * 封装了与 Coze API 交互的核心业务逻辑，包括：
 * 1. 构建请求参数（支持动态传入用户ID）
 * 2. 调用流式对话接口（Server-Sent Events）
 * 3. 响应格式转换（适配前端期望格式）
 * 4. 熔断降级机制（保护系统稳定性）
 * <p>
 * 使用响应式 WebClient 发起 HTTP 请求，返回 Flux 流，支持实时接收 AI 生成的文本片段。
 */
@Service
public class CozeService {

    private static final Logger logger = LoggerFactory.getLogger(CozeService.class);

    /**
     * 用于调用 Coze API 的 WebClient 实例（由 CozeConfig 配置类提供）
     */
    @Autowired
    private WebClient cozeWebClient;

    /**
     * JSON 解析器，用于转换 Coze API 响应格式
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ======================== 熔断降级相关 ========================

    /**
     * 连续错误计数器（原子操作保证线程安全）
     */
    private final AtomicInteger errorCount = new AtomicInteger(0);

    /**
     * 熔断触发时间戳（volatile 保证可见性）
     */
    private volatile long circuitBreakerTime = 0;

    /**
     * 触发熔断的错误阈值：连续失败 3 次后触发熔断
     */
    private static final int ERROR_THRESHOLD = 3;

    /**
     * 熔断持续时间：60 秒后自动恢复
     */
    private static final long CIRCUIT_BREAKER_DURATION = 60000;

    /**
     * 与指定的 Coze 智能体进行流式对话
     * <p>
     * 该方法是核心入口，负责：
     * 1. 检查熔断状态
     * 2. 构建请求对象（用户ID动态传入，不再硬编码）
     * 3. 发起 HTTP 请求（明确请求 SSE 流式响应）
     * 4. 转换响应格式（Coze 原始格式 → 前端期望格式）
     * 5. 添加 SSE 格式前缀（data: xxx，前端 SSE 解析器要求）
     * 6. 处理异常（熔断降级）
     * <p>
     * SSE 格式说明：
     * - 前端使用 EventSource/fetch + ReadableStream 解析流式响应
     * - 前端期望每行格式为：data: {"type":"answer","content":"..."}
     * - 必须添加 "data: " 前缀，否则前端无法正确解析
     *
     * @param botId       智能体的 ID
     * @param userId      用户标识（从请求中动态获取，非硬编码）
     * @param userMessage 用户发送的消息
     * @return Flux 流，包含符合 SSE 格式的前端数据（每行以 data: 开头）
     */
    public Flux<String> chatStream(String botId, String userId, String userMessage) {
        logger.debug("[CozeService] 发起对话请求，botId={}, userId={}, message={}", botId, userId, userMessage);

        // 熔断检查：如果熔断已触发，直接返回降级响应
        if (isCircuitBreakerOpen()) {
            logger.warn("[CozeService] 熔断已触发，返回降级响应");
            return Flux.just("data: " + buildDegradationResponse());
        }

        // 构建请求对象并发起流式请求
        ChatRequest request = buildChatRequest(botId, userId, userMessage);
        logger.info("[CozeService] 发起Coze API请求，botId={}, userId={}", botId, userId);
        
        return cozeWebClient.post()
                .uri("/v3/chat")
                .header("Accept", "text/event-stream")
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    logger.error("[CozeService] Coze API返回错误状态码: {}", response.statusCode());
                    return response.bodyToMono(String.class)
                            .doOnNext(body -> logger.error("[CozeService] 错误响应体: {}", body))
                            .flatMap(body -> Mono.error(new RuntimeException("Coze API error: " + response.statusCode())));
                })
                .bodyToFlux(String.class)
                .map(this::convertToFrontendFormat)
                .filter(data -> !data.isEmpty())
                .map(data -> "data: " + data)
                .doOnNext(data -> {
                    logger.debug("[CozeService] 收到Coze数据: {}", data);
                    resetCircuitBreaker();
                })
                .onErrorResume(error -> {
                    logger.error("[CozeService] Coze API调用失败: {}", error.getMessage(), error);
                    incrementErrorCount();
                    return Flux.just("data: " + buildDegradationResponse());
                });
    }

    /**
     * 将 Coze API 原始响应转换为前端期望的格式
     * <p>
     * 处理流程：
     * 1. 清理原始数据：去除可能的 SSE 格式前缀（data:）、跳过结束标记（[DONE]）和事件标记（event:）
     * 2. 解析 JSON：支持多种 Coze API 返回格式
     *    - 标准格式：{"event": "message", "data": {"content": "..."}}
     *    - 简化格式：{"content": "..."}
     *    - 消息包装：{"message": {"content": "..."}}
     *    - 文本格式：{"text": "..."} 或 {"answer": "..."}
     * 3. 提取 content：从 JSON 中提取实际的文本内容
     * 4. 转换格式：将 content 封装为前端期望的格式 {"type": "answer", "content": "..."}
     * <p>
     * 注意：转换后的结果不包含 SSE 前缀，外层方法会统一添加 "data: " 前缀
     *
     * @param rawData Coze API 返回的原始数据（可能包含 SSE 格式前缀）
     * @return 转换后的 JSON 字符串，或空字符串（无有效内容时）
     */
    private String convertToFrontendFormat(String rawData) {
        if (rawData == null || rawData.trim().isEmpty()) {
            return "";
        }

        // 去除可能的 SSE 格式前缀（Coze API 可能返回 data: xxx 格式）
        String cleanData = rawData.trim();
        if (cleanData.startsWith("data:")) {
            cleanData = cleanData.substring(5).trim();
        }
        if (cleanData.isEmpty()) {
            return "";
        }

        // 跳过 SSE 结束标记和事件标记
        if (cleanData.equals("[DONE]") || cleanData.startsWith("event:")) {
            return "";
        }

        logger.debug("[CozeService] Coze原始响应(已清理): {}", cleanData);

        try {
            JsonNode root = objectMapper.readTree(cleanData);
            String content = "";

            if (root.has("event")) {
                String event = root.get("event").asText();
                logger.debug("[CozeService] 解析到event字段: {}", event);
                
                if ("message".equals(event) && root.has("data")) {
                    JsonNode dataNode = root.get("data");
                    logger.debug("[CozeService] data字段内容: {}", dataNode);
                    
                    if (dataNode.has("content")) {
                        JsonNode contentNode = dataNode.get("content");
                        if (contentNode.isTextual()) {
                            content = contentNode.asText();
                        } else if (contentNode.has("text")) {
                            content = contentNode.get("text").asText();
                        } else {
                            content = contentNode.toString();
                        }
                    } else if (dataNode.isTextual()) {
                        content = dataNode.asText();
                    }
                }
            }
            else if (root.has("content")) {
                JsonNode contentNode = root.get("content");
                if (contentNode.isTextual()) {
                    content = contentNode.asText();
                } else if (contentNode.has("text")) {
                    content = contentNode.get("text").asText();
                } else {
                    content = contentNode.toString();
                }
                logger.debug("[CozeService] 直接解析content字段: {}", content);
            }
            else if (root.has("message")) {
                JsonNode messageNode = root.get("message");
                if (messageNode.has("content")) {
                    content = messageNode.get("content").asText();
                }
                logger.debug("[CozeService] 解析message.content字段: {}", content);
            }
            else if (root.has("text")) {
                content = root.get("text").asText();
            } else if (root.has("answer")) {
                content = root.get("answer").asText();
            }

            if (!content.isEmpty()) {
                logger.debug("[CozeService] 提取到content: {}", content);
                return "{\"type\":\"answer\",\"content\":\"" + escapeJson(content) + "\"}";
            }
            
            logger.warn("[CozeService] 未提取到有效content，原始响应: {}", rawData);
            return "";
        } catch (Exception e) {
            logger.error("[CozeService] 解析Coze响应失败: {}", e.getMessage());
            logger.debug("[CozeService] 原始响应: {}", rawData);
            return "";
        }
    }

    /**
     * JSON 字符串转义处理
     * <p>
     * 避免 content 中的特殊字符（引号、换行等）破坏 JSON 结构
     *
     * @param content 需要转义的字符串
     * @return 转义后的字符串
     */
    private String escapeJson(String content) {
        return content.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * 构建 Coze Chat API 的请求对象
     * <p>
     * 按照 Coze API 规范构造请求参数：
     * - bot_id：智能体 ID
     * - user_id：用户标识（动态传入，不再硬编码）
     * - stream：是否启用流式（固定为 true）
     * - additional_messages：对话消息列表
     *
     * @param botId       智能体 ID
     * @param userId      用户标识（从请求中动态获取）
     * @param userMessage 用户消息内容
     * @return 构造好的 ChatRequest 对象
     */
    private ChatRequest buildChatRequest(String botId, String userId, String userMessage) {
        ChatRequest request = new ChatRequest();
        request.setBot_id(botId);
        request.setUser_id(userId);
        request.setStream(true);

        ChatRequest.Message userMsg = new ChatRequest.Message();
        userMsg.setRole("user");
        userMsg.setContent(userMessage);
        userMsg.setContent_type("text");

        request.setAdditional_messages(Collections.singletonList(userMsg));
        return request;
    }

    /**
     * 判断熔断是否已触发
     * <p>
     * 熔断状态检查逻辑：
     * 1. 如果 circuitBreakerTime > 0（熔断已触发）
     * 2. 且当前时间 - 熔断触发时间 < 熔断持续时间
     * 则返回 true（熔断状态）
     *
     * @return true 表示熔断已触发，false 表示正常状态
     */
    private boolean isCircuitBreakerOpen() {
        if (circuitBreakerTime > 0 && System.currentTimeMillis() - circuitBreakerTime < CIRCUIT_BREAKER_DURATION) {
            return true;
        }
        return false;
    }

    /**
     * 增加错误计数，达到阈值时触发熔断
     * <p>
     * 使用原子操作保证线程安全，避免并发问题。
     * 连续错误达到 ERROR_THRESHOLD（3次）时，记录熔断触发时间。
     */
    private void incrementErrorCount() {
        int current = errorCount.incrementAndGet();
        if (current >= ERROR_THRESHOLD) {
            logger.error("[CozeService] 错误次数达到阈值({})，触发熔断", ERROR_THRESHOLD);
            circuitBreakerTime = System.currentTimeMillis();
            errorCount.set(0);
        }
    }

    /**
     * 重置熔断状态
     * <p>
     * 当成功收到数据时调用：
     * 1. 递减错误计数（如果有）
     * 2. 检查熔断是否已到期，到期则重置熔断时间
     */
    private void resetCircuitBreaker() {
        if (errorCount.get() > 0) {
            errorCount.decrementAndGet();
        }
        if (circuitBreakerTime > 0 && System.currentTimeMillis() - circuitBreakerTime >= CIRCUIT_BREAKER_DURATION) {
            circuitBreakerTime = 0;
            logger.info("[CozeService] 熔断已恢复");
        }
    }

    /**
     * 构建降级响应
     * <p>
     * 当 Coze API 调用失败或熔断触发时，返回友好的降级提示。
     * 响应格式与正常响应一致，确保前端能正确解析。
     *
     * @return 降级响应的 JSON 字符串
     */
    private String buildDegradationResponse() {
        return "{\"type\":\"answer\",\"content\":\"AI服务暂时不可用，请稍后重试\"}";
    }
}