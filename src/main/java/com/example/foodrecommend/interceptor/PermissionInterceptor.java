package com.example.foodrecommend.interceptor;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

public class PermissionInterceptor implements HandlerInterceptor {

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

        // 3. 从请求头获取 Token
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