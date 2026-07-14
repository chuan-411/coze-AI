package com.example.foodrecommend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
/**
 * Spring Security 安全配置类
 * 
 * 本类负责配置系统的安全策略，包括：
 * - 跨站请求伪造（CSRF）防护的启用/禁用
 * - 会话管理策略（无状态/有状态）
 * - 请求授权规则（哪些路径需要认证，哪些可以公开访问）
 * - 密码编码器（用于用户密码的加密存储与比对）
 *
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    /**
     * 配置 Spring Security 安全过滤链
     * 
     * 该方法用于配置 Spring Security 的 HTTP 安全过滤链，包括：
     * - 跨站请求伪造（CSRF）防护的禁用
     * - 会话管理策略的无状态（无状态会话，不存储会话状态）
     * - 请求授权规则（所有请求都允许匿名访问）
     * 
     * @param http HTTP 安全配置器
     * @return 配置好的安全过滤链
     * @throws Exception 如果配置过程中发生异常
     */
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    /**
     * 配置 BCrypt 密码编码器
     * 
     * 该方法用于配置 BCrypt 密码编码器，用于对用户密码进行加密存储与比对。
     * 
     * @return BCrypt 密码编码器实例
     */
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}