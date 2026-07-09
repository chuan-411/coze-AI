package com.example.foodrecommend.config;

import com.example.foodrecommend.utils.JwtUtils;
import jakarta.annotation.Nonnull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT认证过滤器
 * 1. 拦截所有 HTTP 请求，从请求头中提取 JWT Token
 * 2. 验证 Token 的有效性（过期、签名、格式）
 * 3. 如果 Token 有效，解析出 userId，并存入 request 属性中
 * 4. 后续的 Controller 可以通过 request.getAttribute("userId") 获取当前用户 ID
*/

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    /**
     * 日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    /**
     * JWT工具类
     */
    @Autowired
    private JwtUtils jwtUtils;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    @Nonnull HttpServletResponse response,
                                    @Nonnull FilterChain chain) throws ServletException, IOException {
        //1.获取Authorization请求头
        String authHeader = request.getHeader("Authorization");
        //2.检查是否是Bearer Token
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            //3.提取Token
            String token = authHeader.substring(7);
            //4.解析Token
            try {
                Long userId = jwtUtils.getUserIdFromToken(token);
                String role = jwtUtils.getRoleFromToken(token);
                if (userId != null) {
                    //5.解析成功，存入request属性
                    request.setAttribute("userId", userId);
                    log.debug("设置 userId={} 到请求属性", userId);
                } else {
                    //6.解析失败，记录警告日志
                    log.warn("Token 解析失败，userId 为 null");
                }
                if (role != null) {
                    request.setAttribute("userRole", role);
                    log.debug("设置 userRole={} 到请求属性", role);
                }
            } catch (Exception e) {
                //7.异常捕获
                log.error("Token 处理异常: {}", e.getMessage());
            }
        } else {
            //8.无Token或格式不对
            log.debug("请求头无 Authorization 或不是 Bearer");
        }
        //9.放行请求
        chain.doFilter(request, response);
    }
}