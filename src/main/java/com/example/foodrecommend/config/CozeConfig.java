package com.example.foodrecommend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
/**
 * Coze AI 平台客户端配置类
 *
 * 该类用于配置与 Coze API 交互的 WebClient 实例，集中管理 API 的基础 URL 和认证信息。
 *
 * 通过此类，整个应用可以复用同一个 WebClient 实例，避免重复配置，提高代码可维护性。
 */
@Configuration
public class CozeConfig {
    // ======================== 配置属性注入 ========================

    /**
     * Coze API 的基础 URL，从配置文件（application.yml/properties）中读取。
     * 示例配置：coze.api.base-url=https://api.coze.cn/v1
     */
    @Value("${coze.api.base-url}")
    private String baseUrl;
    /**
     * Coze API 的个人访问令牌（PAT），用于身份认证。
     * 在 Coze 平台生成，作为 Bearer Token 放在请求头中。
     * 示例配置：coze.api.pat=pat_xxxxxx
     */
    @Value("${coze.api.pat}")
    private String pat;
    // ======================== Bean 定义 ========================

    /**
     * 创建用于调用 Coze API 的 WebClient Bean。
     *
     * 该 Bean 配置了：
     * - 基础 URL（所有请求的前缀）
     * - 默认请求头 Authorization（Bearer Token 认证）
     * - 默认请求头 Content-Type（application/json）
     *
     * 使用方式：在需要调用 Coze API 的服务类中注入该 WebClient 实例，
     * 然后使用其方法（如 post()、get()）发起请求。
     *
     * @return 配置好的 WebClient 实例
     */
    @Bean
    public WebClient cozeWebClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)  //设置基础URL
                .defaultHeader("Authorization", "Bearer " + pat)  //添加认证头
                .defaultHeader("Content-Type", "application/json")  //设置JSON格式
                .build();
    }
}