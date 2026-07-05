package com.example.foodrecommend.config;

import com.example.foodrecommend.interceptor.PermissionInterceptor;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 配置类
 * ==================== 核心功能 ====================
 * 1. 配置拦截器（Interceptor）：注册权限拦截器 PermissionInterceptor，实现基于角色的访问控制
 * 2. 配置静态资源映射：将 /uploads/** 路径映射到本地文件系统的 uploads 目录，用于访问上传的图片
 *
 * ==================== 设计原则 ====================
 * 1. 关注点分离：过滤器做认证（你是谁），拦截器做授权（你能做什么）
 * 2. 最小权限原则：只拦截需要权限控制的路径（/api/admin/** 和 /api/owner/**）
 * 3. 可扩展性：通过注册机制，可以方便地添加更多拦截器
 * 4. 静态资源隔离：上传文件路径与项目路径解耦，便于部署和维护
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtUtils jwtUtils;

    public WebConfig(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }
    // ==================== Bean 声名 ====================
    @Bean
    public PermissionInterceptor permissionInterceptor() {
        return new PermissionInterceptor(jwtUtils);
    }
    // ==================== 静态资源映射 ====================
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + System.getProperty("user.dir") + "/uploads/");
    }
    // ==================== 拦截器配置 ==========
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(permissionInterceptor())
                .addPathPatterns("/api/admin/**", "/api/owner/**")
                .excludePathPatterns("/api/admin/login", "/api/owner/login");
    }
}