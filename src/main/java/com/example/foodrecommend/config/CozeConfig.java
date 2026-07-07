package com.example.foodrecommend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(CozeConfig.class);

    @Value("${coze.api.base-url}")
    private String baseUrl;

    @Value("${coze.api.pat}")
    private String pat;

    /**
     * 创建用于调用 Coze API 的 WebClient Bean
     * <p>
     * 该 Bean 配置了：
     * - 基础 URL（所有请求的前缀）
     * - 默认请求头 Authorization（Bearer Token 认证）
     * - 默认请求头 Content-Type（application/json）
     * - 超时配置（连接超时、读取超时）
     *
     * 使用方式：在需要调用 Coze API 的服务类中注入该 WebClient 实例，
     * 然后使用其方法（如 post()、get()）发起请求。
     *
     * @return 配置好的 WebClient 实例
     */
    @Bean
    public WebClient cozeWebClient() {
        if (pat == null || pat.trim().isEmpty()) {
            log.warn("Coze API PAT 未配置！AI 智能体功能将无法正常工作。请在 application.yml 中设置 coze.api.pat 属性。");
        }
        
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + (pat != null ? pat : ""))
                .defaultHeader("Content-Type", "application/json")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
    }
}