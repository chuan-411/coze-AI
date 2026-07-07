package com.example.foodrecommend.interceptor;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 权限拦截器（基于角色的访问控制）
 * 
 * ==================== 核心职责 ====================
 * 1. 拦截 HTTP 请求，检查请求的目标方法或类上是否有 @RequireRole 注解
 * 2. 如果有，则从请求头中提取 JWT Token，并解析出用户角色
 * 3. 检查用户的角色是否与注解要求的角色匹配
 * 4. 如果匹配，放行请求；否则返回 401（未登录）或 403（无权限）
 * 5. 支持方法级注解覆盖类级注解，实现细粒度权限控制
 * 6. 支持 allowAnonymous 属性，允许特定接口匿名访问
 * 
 * ==================== 执行时机 ====================
 * 在过滤器（Filter）之后、控制器方法（Controller Method）之前执行。
 * 这意味着 JwtAuthenticationFilter 已经完成了 Token 的初步验证，
 * 用户ID已被设置到 request.getAttribute("userId") 中。
 * 
 * ==================== 设计优势 ====================
 * 1. 与 JwtAuthenticationFilter 职责分离：过滤器负责身份认证（你是谁），拦截器负责授权（你能做什么）
 * 2. 基于注解的声明式权限控制，代码简洁，易于维护
 * 3. 支持类级别和方法级别的权限控制，灵活度高
 * 4. 返回标准的 HTTP 状态码（401/403），方便前端统一处理
 * 5. 详细的日志记录，便于问题排查和安全审计
 */
public class PermissionInterceptor implements HandlerInterceptor {
    /**
     * SLF4J 日志记录器
     * 用于记录权限校验过程中的关键信息，便于开发调试和安全审计
     */
    private static final Logger logger = LoggerFactory.getLogger(PermissionInterceptor.class);

    /**
     * JWT工具类（通过构造注入）
     */
    private final JwtUtils jwtUtils;

    /**
     * 构造函数：注入 JWT 工具类依赖
     * 
     * @param jwtUtils JWT 工具类实例，用于 Token 验证和角色解析
     */
    public PermissionInterceptor(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    /**
     * 请求前置处理方法：执行权限校验逻辑
     * 
     * 权限校验流程：
     * 1. 判断请求是否为控制器方法（非控制器方法直接放行）
     * 2. 获取方法级和类级的 @RequireRole 注解（方法级优先）
     * 3. 若无注解，直接放行（接口无权限限制）
     * 4. 检查 allowAnonymous 属性，若允许匿名则直接放行
     * 5. 从请求头提取 Token，验证 Token 有效性
     * 6. 解析用户角色，与允许角色列表进行匹配
     * 7. 匹配成功放行，失败返回 403
     * 
     * @param request HTTP 请求对象
     * @param response HTTP 响应对象
     * @param handler 请求处理器（通常是 Controller 方法）
     * @return true 表示放行，false 表示拒绝访问
     * @throws Exception 处理过程中的异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 判断是否为控制器方法
        if (!(handler instanceof HandlerMethod)) {
            // 非控制器方法（如静态资源、过滤器链等），直接放行
            return true;
        }

        HandlerMethod method = (HandlerMethod) handler;
        String requestUri = request.getRequestURI();
        String httpMethod = request.getMethod();

        // 2. 获取 @RequireRole 注解（方法级优先级高于类级）
        RequireRole methodAnnotation = method.getMethodAnnotation(RequireRole.class);
        RequireRole classAnnotation = method.getBeanType().getAnnotation(RequireRole.class);
        
        // 权限注解选择规则：方法级注解优先，无方法级注解时使用类级注解
        RequireRole requireRole = methodAnnotation != null ? methodAnnotation : classAnnotation;
        
        if (requireRole == null) {
            // 无权限注解，直接放行
            logger.debug("[权限校验] 接口 [{} {}] 未配置 @RequireRole 注解，直接放行", httpMethod, requestUri);
            return true;
        }

        // 3. 检查是否允许匿名访问（方法级覆盖类级）
        boolean allowAnonymous = methodAnnotation != null 
                ? methodAnnotation.allowAnonymous() 
                : classAnnotation.allowAnonymous();
        
        if (allowAnonymous) {
            // 允许匿名访问：无Token时直接放行；有Token时验证有效性（防止携带无效Token）
            String token = request.getHeader("Authorization");
            if (token == null || !token.startsWith("Bearer ")) {
                // 无Token，视为匿名访问，直接放行
                logger.debug("[权限校验] 接口 [{} {}] 配置了 allowAnonymous=true，无Token，允许匿名访问", httpMethod, requestUri);
                return true;
            }
            token = token.substring(7);
            // 有Token时进行验证，若Token无效则返回401（不允许携带无效Token访问）
            if (!jwtUtils.validateToken(token)) {
                logger.warn("[权限校验] 接口 [{} {}] 配置了 allowAnonymous=true，但携带的Token无效，拒绝访问", httpMethod, requestUri);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"Token 已过期或无效，请重新登录\"}");
                return false;
            }
            // Token有效但角色不匹配时，仍允许访问（因为允许匿名）
            // 若角色匹配，正常放行
            String role = jwtUtils.getRoleFromToken(token);
            if (role != null) {
                boolean hasPermission = Arrays.stream(requireRole.value())
                        .anyMatch(allowedRole -> allowedRole.equals(role));
                if (hasPermission) {
                    logger.debug("[权限校验] 接口 [{} {}] 用户角色 [{}] 匹配成功，放行", httpMethod, requestUri, role);
                    return true;
                }
            }
            // 角色不匹配或无角色信息，但允许匿名访问，放行
            logger.debug("[权限校验] 接口 [{} {}] 配置了 allowAnonymous=true，用户角色不匹配，允许匿名访问", httpMethod, requestUri);
            return true;
        }

        // 4. 从请求头获取 Token
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            logger.warn("[权限校验] 接口 [{} {}] 无有效 Token，拒绝访问", httpMethod, requestUri);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录，请先登录\"}");
            return false;
        }
        token = token.substring(7);

        // 5. 验证 Token 有效性
        if (!jwtUtils.validateToken(token)) {
            logger.warn("[权限校验] 接口 [{} {}] Token 无效或已过期，拒绝访问", httpMethod, requestUri);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token 已过期或无效，请重新登录\"}");
            return false;
        }

        // 6. 从 Token 中提取用户角色
        String role = jwtUtils.getRoleFromToken(token);
        if (role == null) {
            logger.warn("[权限校验] 接口 [{} {}] 用户角色信息缺失，拒绝访问", httpMethod, requestUri);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"message\":\"用户角色信息缺失\"}");
            return false;
        }

        // 7. 角色匹配校验（OR逻辑，满足任一即可）
        String[] allowedRoles = requireRole.value();
        boolean hasPermission = Arrays.stream(allowedRoles)
                .anyMatch(allowedRole -> allowedRole.equals(role));
        
        if (hasPermission) {
            logger.debug("[权限校验] 接口 [{} {}] 用户角色 [{}] 匹配成功，放行", httpMethod, requestUri, role);
            return true;
        }

        // 8. 权限不足，拒绝访问
        logger.warn("[权限校验] 接口 [{} {}] 用户角色 [{}] 不匹配，允许角色：{}，拒绝访问", 
                httpMethod, requestUri, role, Arrays.toString(allowedRoles));
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"message\":\"权限不足，需要角色：" + String.join(", ", allowedRoles) + "\"}");
        return false;
    }
}