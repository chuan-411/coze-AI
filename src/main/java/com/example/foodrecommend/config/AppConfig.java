package com.example.foodrecommend.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @PostConstruct
    // 应用启动时验证配置
    public void validateConfiguration() {
        // 验证 JWT 密钥是否为空
        if (jwtSecret == null || jwtSecret.trim().isEmpty()) {
            throw new IllegalStateException("JWT_SECRET 环境变量未设置，请在启动时配置");
        }
        // 验证 JWT 密钥长度是否至少为 32 个字符
        if (jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET 长度必须至少32个字符，当前长度：" + jwtSecret.length());
        }
    }
}