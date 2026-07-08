package com.example.foodrecommend.config;

import com.example.foodrecommend.filter.XssFilter;
import com.example.foodrecommend.interceptor.PermissionInterceptor;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtUtils jwtUtils;

    public WebConfig(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    /**
     * XSS攻击防护过滤器注册
     * 
     * 使用过滤器替代拦截器，因为拦截器无法正确替换HttpServletRequest对象，
     * 导致请求体被多次读取时为空。过滤器通过FilterChain可以正确传递修改后的request对象。
     * 
     * 过滤顺序在JwtAuthenticationFilter之前（order=1），确保所有输入都经过安全过滤。
     * 
     * 注意：XssFilter不使用@Component注解，而是在这里手动创建实例，
     * 避免Spring自动注册导致过滤器被执行两次。
     * 
     * @return FilterRegistrationBean 过滤器注册Bean
     */
    @Bean
    public FilterRegistrationBean<XssFilter> xssFilterRegistration() {
        FilterRegistrationBean<XssFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new XssFilter());
        registration.addUrlPatterns("/api/**");
        registration.setOrder(1);
        return registration;
    }

    /**
     * 权限拦截器 Bean 声明
     * 
     * @return PermissionInterceptor 实例，用于基于角色的访问控制
     */
    @Bean
    public PermissionInterceptor permissionInterceptor() {
        return new PermissionInterceptor(jwtUtils);
    }

    /**
     * 静态资源映射配置
     * 
     * 将 /uploads/** 路径映射到本地文件系统的 uploads 目录，
     * 用于访问用户上传的头像、餐厅图片等静态资源。
     * 
     * @param registry 资源处理器注册表
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + System.getProperty("user.dir") + "/uploads/");
    }

    /**
     * 拦截器配置
     * 
     * 拦截器执行顺序：
     * - PermissionInterceptor：权限拦截器（基于角色的访问控制）
     * 
     * 权限拦截器拦截路径：
     * - /api/admin/**：管理员接口
     * - /api/owner/**：商家接口
     * - /api/user/**：用户个人信息接口（含统计）
     * - /api/favorites/**：收藏接口
     * - /api/reservations/**：预约接口
     * - /api/feedback/**：反馈接口
     * - /api/suggestion/**：建议接口
     * - /api/ai/**：AI相关接口
     * - /api/reviews/**：评论接口
     * - /api/orders/**：订单接口
     * - /api/upload/**：文件上传接口
     * 
     * 权限拦截器排除路径（无需权限控制的公共接口）：
     * - 登录/注册接口
     * - 公共查询接口（餐厅列表、搜索、详情等）
     * - 推荐接口（热门推荐、相似餐厅等）
     * - 公告接口（公开公告查询）
     * 
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // ============ 权限拦截器 ============
        registry.addInterceptor(permissionInterceptor())
                .addPathPatterns(
                        "/api/admin/**",
                        "/api/owner/**",
                        "/api/user/**",
                        "/api/favorites/**",
                        "/api/reservations/**",
                        "/api/feedback/**",
                        "/api/suggestion/**",
                        "/api/ai/**",
                        "/api/reviews/**",
                        "/api/orders/**",
                        "/api/upload/**"
                )
                .excludePathPatterns(
                        "/api/admin/login",
                        "/api/owner/login",
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/auth/logout",
                        "/api/restaurants/**",
                        "/api/recommend/**",
                        "/api/notices/**",
                        "/api/route/**",
                        "/api/budget/**",
                        "/api/avoid-pit/**"
                )
                .order(1);
    }
}