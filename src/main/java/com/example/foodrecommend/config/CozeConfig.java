package com.example.foodrecommend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Coze AI 平台客户端配置类
 * <p>
 * 该类用于配置与 Coze API 交互的 WebClient 实例，集中管理 API 的基础 URL 和认证信息。
 * 通过此类，整个应用可以复用同一个 WebClient 实例，避免重复配置，提高代码可维护性。
 * <p>
 * 配置项说明：
 * - coze.api.base-url: Coze API 的基础 URL（如 https://api.coze.cn）
 * - coze.api.pat: 个人访问令牌（Personal Access Token），用于 Bearer Token 认证
 */
@Configuration
public class CozeConfig {

    /**
     * Coze API 的基础 URL，从配置文件（application.yml）中读取
     */
    @Value("${coze.api.base-url}")
    private String baseUrl;

    /**
     * Coze API 的个人访问令牌（PAT），用于身份认证
     * <p>
     * 在 Coze 平台生成，作为 Bearer Token 放在请求头中。
     * 支持通过环境变量 COZE_PAT 覆盖配置文件中的默认值。
     */
    @Value("${coze.api.pat}")
    private String pat;

    /**
     * 创建用于调用 Coze API 的 WebClient Bean
     * <p>
     * 该 Bean 配置了：
     * 1. 基础 URL（所有请求的前缀，如 https://api.coze.cn）
     * 2. 默认请求头 Authorization（Bearer Token 认证）
     * 3. 默认请求头 Content-Type（application/json）
     * <p>
     * 使用方式：在需要调用 Coze API 的服务类（如 CozeService）中注入该 WebClient 实例，
     * 然后使用其方法（如 post()、get()）发起请求。
     *
     * @return 配置好的 WebClient 实例
     */
    @Bean
    public WebClient cozeWebClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)                              // 设置基础 URL
                .defaultHeader("Authorization", "Bearer " + pat) // 添加认证头
                .defaultHeader("Content-Type", "application/json") // 设置 JSON 格式
                .build();
    }
}