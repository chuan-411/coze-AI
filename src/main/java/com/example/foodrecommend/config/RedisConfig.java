package com.example.foodrecommend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
// Redis 配置类，用于配置 Redis 连接工厂和 Redis 模板
public class RedisConfig {

    @Bean
    /**
     * 配置 Redis 模板，用于存储和检索数据
     * 
     * 该方法用于配置 Redis 模板，包括：
     * - 键序列化器（将键转换为字节数组）
     * - 值序列化器（将值转换为字节数组）
     * - 哈希键序列化器（将哈希键转换为字节数组）
     * - 哈希值序列化器（将哈希值转换为字节数组）
     * @param connectionFactory Redis 连接工厂
     * @return 配置好的 Redis 模板
     */
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}