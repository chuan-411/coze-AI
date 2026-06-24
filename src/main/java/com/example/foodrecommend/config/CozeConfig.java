package com.example.foodrecommend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class CozeConfig {

    @Value("${coze.api.base-url}")
    private String baseUrl;

    @Value("${coze.api.pat}")
    private String pat;

    @Bean
    public WebClient cozeWebClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + pat)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}