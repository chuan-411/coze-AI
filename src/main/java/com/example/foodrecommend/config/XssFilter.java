package com.example.foodrecommend.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * XSS 过滤器
 * 
 * 该过滤器用于防止 XSS 攻击，对请求参数进行 XSS 转义处理。
 * 
 */
@Component
public class XssFilter implements Filter {

    @Override
    /**
     * 过滤请求
     * 
     * 该方法用于过滤请求，对请求参数进行 XSS 转义处理。
     * 
     * @param request  HTTP 请求
     * @param response HTTP 响应
     * @param chain    过滤链
     * @throws IOException 如果 I/O 操作失败
     * @throws ServletException 如果 servlet 处理失败
     */
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        XssHttpServletRequestWrapper wrappedRequest = new XssHttpServletRequestWrapper((HttpServletRequest) request);
        chain.doFilter(wrappedRequest, response);
    }
}