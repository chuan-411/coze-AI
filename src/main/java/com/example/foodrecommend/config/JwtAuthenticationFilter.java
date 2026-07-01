package com.example.foodrecommend.config;

import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.JwtUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserService userService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        String token = null;
        String username = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
            try {
                username = jwtUtils.getUsernameFromToken(token);
            } catch (Exception e) {
                username = null;
            }
        }

        if (username != null) {
            try {
                if (jwtUtils.validateToken(token)) {
                    User user = userService.findByUsername(username);
                    if (user != null) {
                        request.setAttribute("userId", user.getId());
                        request.setAttribute("username", user.getUsername());
                    }
                }
            } catch (Exception e) {
                // token验证失败，继续放行
            }
        }
        chain.doFilter(request, response);
    }
}