package com.example.foodrecommend.config;

import com.example.foodrecommend.utils.JwtUtils;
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

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Long userId = jwtUtils.getUserIdFromToken(token);
                if (userId != null) {
                    request.setAttribute("userId", userId);
                    log.debug("设置 userId={} 到请求属性", userId);
                } else {
                    log.warn("Token 解析失败，userId 为 null");
                }
            } catch (Exception e) {
                log.error("Token 处理异常: {}", e.getMessage());
            }
        } else {
            log.debug("请求头无 Authorization 或不是 Bearer");
        }
        chain.doFilter(request, response);
    }
}