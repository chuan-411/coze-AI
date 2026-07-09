package com.example.foodrecommend.config;

import com.example.foodrecommend.interceptor.PermissionInterceptor;
import com.example.foodrecommend.interceptor.XssInterceptor;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 配置类
 * ==================== 核心功能 ====================
 * 1. 配置拦截器（Interceptor）：
 *    - XssInterceptor：XSS攻击防护拦截器，对所有请求参数进行过滤
 *    - PermissionInterceptor：权限拦截器，实现基于角色的访问控制
 * 2. 配置静态资源映射：将 /uploads/** 路径映射到本地文件系统的 uploads 目录，用于访问上传的图片
 *
 * ==================== 设计原则 ====================
 * 1. 关注点分离：过滤器做认证（你是谁），拦截器做授权（你能做什么），XSS拦截器做输入过滤
 * 2. 最小权限原则：只拦截需要权限控制的路径，公共接口不拦截
 * 3. 可扩展性：通过注册机制，可以方便地添加更多拦截器
 * 4. 静态资源隔离：上传文件路径与项目路径解耦，便于部署和维护
 * 5. 安全优先：默认拦截所有 API 路径，显式排除无需权限控制的公共接口
 * 6. 纵深防御：XSS拦截器在权限拦截器之前执行，确保所有输入都经过安全过滤
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * JWT工具类（通过构造注入）
     */
    private final JwtUtils jwtUtils;

    /**
     * 构造函数：注入 JWT 工具类依赖
     * 
     * @param jwtUtils JWT 工具类实例
     */
    public WebConfig(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    /**
     * XSS攻击防护拦截器 Bean 声明
     * 
     * XSS拦截器在所有请求进入Controller之前对参数进行过滤，
     * 防止恶意脚本注入。拦截顺序在权限拦截器之前，确保安全优先。
     * 
     * @return XssInterceptor 实例，用于XSS攻击防护
     */
    @Bean
    public XssInterceptor xssInterceptor() {
        return new XssInterceptor();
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
     * 拦截器执行顺序（按注册顺序执行）：
     * 1. XssInterceptor：XSS攻击防护拦截器（最先执行，确保所有输入经过安全过滤）
     * 2. PermissionInterceptor：权限拦截器（在XSS过滤之后执行，基于角色的访问控制）
     * 
     * XSS拦截器拦截路径：
     * - /api/**：所有API接口，确保用户输入的安全性
     * 
     * XSS拦截器白名单（已在XssInterceptor中配置）：
     * - /api/upload/**：文件上传接口，上传的文件内容不需要XSS过滤
     * - /api/auth/**：认证接口（登录、注册、登出、刷新Token）
     * - /api/admin/login：管理员登录接口
     * - /api/owner/login：商家登录接口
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
        // ============ XSS攻击防护拦截器（优先执行） ============
        // 拦截所有API接口，确保用户输入的安全性
        registry.addInterceptor(xssInterceptor())
                .addPathPatterns("/api/**")
                .order(1);

        // ============ 权限拦截器（XSS过滤之后执行） ============
        registry.addInterceptor(permissionInterceptor())
                // 需要权限控制的 API 路径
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
                // 无需权限控制的公共接口（登录、注册、公共查询等）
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
                .order(2);
    }
}