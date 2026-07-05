package com.example.foodrecommend.interceptor;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 权限拦截器（基于角色的访问控制）
 * 1. 拦截 HTTP 请求，检查请求的目标方法或类上是否有 @RequireRole 注解
 * 2. 如果有，则从请求头中提取 JWT Token，并解析出用户角色
 * 3. 检查用户的角色是否与注解要求的角色匹配
 * 4. 如果匹配，放行请求；否则返回 401（未登录）或 403（无权限）
 * 5.比过滤器filter更晚执行
 * ==================== 设计优势 ====================
 * 1. 与 JwtAuthenticationFilter 职责分离：过滤器负责身份认证（你是谁），拦截器负责授权（你能做什么）
 * 2. 基于注解的声明式权限控制，代码简洁，易于维护
 * 3. 支持类级别和方法级别的权限控制，灵活度高
 * 4. 返回标准的 HTTP 状态码（401/403），方便前端统一处理
 */
public class PermissionInterceptor implements HandlerInterceptor {
    /**
     * JWT工具类（通过构造注入）
     */
    private final JwtUtils jwtUtils;

    public PermissionInterceptor(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 判断是否为控制器方法
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod method = (HandlerMethod) handler;

        // 2. 获取方法上的 @RequireRole 注解
        RequireRole requireRole = method.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            // 方法上没有，检查类上有没有
            requireRole = method.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole == null) {
            // 没有注解，不需要权限控制
            return true;
        }

        // 3. 从请求头获取 Token，为了让拦截器更加独立（如果过滤器被移除），自己从请求头中获取Token
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录，请先登录\"}");
            return false;
        }
        token = token.substring(7);

        // 4. 验证 Token
        if (!jwtUtils.validateToken(token)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token 已过期或无效，请重新登录\"}");
            return false;
        }

        // 5. 获取用户角色
        String role = jwtUtils.getRoleFromToken(token);
        if (role == null) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"message\":\"用户角色信息缺失\"}");
            return false;
        }

        // 6. 检查角色是否匹配
        String[] allowedRoles = requireRole.value();
        for (String allowed : allowedRoles) {
            if (allowed.equals(role)) {
                return true;  // 有权限，放行
            }
        }

        // 7. 无权限
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"message\":\"权限不足，需要角色：\" + String.join(\", \", allowedRoles)}");
        return false;
    }
}