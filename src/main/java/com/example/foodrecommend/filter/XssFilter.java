package com.example.foodrecommend.filter;

import com.example.foodrecommend.utils.XssUtil;
import jakarta.annotation.Nonnull;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

@Component
public class XssFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(XssFilter.class);

    private final Set<String> whitelistPaths = new HashSet<>();

    public XssFilter() {
        whitelistPaths.add("/api/upload/");
        whitelistPaths.add("/api/auth/login");
        whitelistPaths.add("/api/auth/register");
        whitelistPaths.add("/api/auth/logout");
        whitelistPaths.add("/api/auth/refresh");
        whitelistPaths.add("/api/admin/login");
        whitelistPaths.add("/api/owner/login");
        logger.info("[XSS过滤器] 白名单路径初始化完成，共 {} 个路径", whitelistPaths.size());
    }

    @Override
    public void doFilter(@Nonnull ServletRequest request, @Nonnull ServletResponse response, @Nonnull FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestUri = httpRequest.getRequestURI();
        String httpMethod = httpRequest.getMethod();

        if (isWhitelisted(requestUri)) {
            logger.debug("[XSS过滤器] 请求 [{} {}] 在白名单中，跳过XSS过滤", httpMethod, requestUri);
            chain.doFilter(request, response);
            return;
        }

        logger.debug("[XSS过滤器] 开始处理请求 [{} {}]", httpMethod, requestUri);

        String contentType = httpRequest.getContentType();

        if (contentType != null && contentType.contains(MediaType.APPLICATION_JSON_VALUE)) {
            HttpServletRequest wrappedRequest = new XssHttpServletRequestWrapper(httpRequest);
            logger.debug("[XSS过滤器] 请求 [{} {}] 为JSON类型，已包装为XssHttpServletRequestWrapper", httpMethod, requestUri);
            chain.doFilter(wrappedRequest, response);
        } else {
            filterQueryParameters(httpRequest);
            filterFormParameters(httpRequest);
            chain.doFilter(request, response);
        }

        logger.debug("[XSS过滤器] 请求 [{} {}] XSS过滤完成", httpMethod, requestUri);
    }

    private boolean isWhitelisted(String requestUri) {
        for (String whitelistPath : whitelistPaths) {
            if (requestUri.equals(whitelistPath) || requestUri.startsWith(whitelistPath)) {
                return true;
            }
        }
        return false;
    }

    private void filterQueryParameters(HttpServletRequest request) {
        request.getParameterMap().forEach((paramName, paramValues) -> {
            if (paramValues != null && paramValues.length > 0) {
                for (int i = 0; i < paramValues.length; i++) {
                    String originalValue = paramValues[i];
                    String filteredValue = XssUtil.filter(originalValue);
                    if (!originalValue.equals(filteredValue)) {
                        logger.warn("[XSS过滤器] Query参数 [{}] 包含XSS攻击特征，已过滤", paramName);
                        logger.debug("[XSS过滤器] 参数 [{}] 原始值: {}，过滤后: {}", paramName, originalValue, filteredValue);
                    }
                }
            }
        });
    }

    private void filterFormParameters(HttpServletRequest request) {
        request.getParameterMap().forEach((paramName, paramValues) -> {
            if (paramValues != null && paramValues.length > 0) {
                for (int i = 0; i < paramValues.length; i++) {
                    String originalValue = paramValues[i];
                    String filteredValue = XssUtil.filter(originalValue);
                    if (!originalValue.equals(filteredValue)) {
                        logger.warn("[XSS过滤器] Form参数 [{}] 包含XSS攻击特征，已过滤", paramName);
                        logger.debug("[XSS过滤器] 参数 [{}] 原始值: {}，过滤后: {}", paramName, originalValue, filteredValue);
                    }
                }
            }
        });
    }

    private static class XssHttpServletRequestWrapper extends jakarta.servlet.http.HttpServletRequestWrapper {

        private byte[] cachedBody;

        public XssHttpServletRequestWrapper(HttpServletRequest request) {
            super(request);
            this.cachedBody = readRequestBody(request);
        }

        private byte[] readRequestBody(HttpServletRequest request) {
            try (InputStream inputStream = request.getInputStream()) {
                return inputStream.readAllBytes();
            } catch (Exception e) {
                logger.error("[XSS过滤器] 读取请求体失败", e);
                return new byte[0];
            }
        }

        @Override
        public jakarta.servlet.ServletInputStream getInputStream() throws IOException {
            String bodyString = new String(cachedBody, StandardCharsets.UTF_8);
            String filteredBody = filterJsonBody(bodyString);

            if (!bodyString.equals(filteredBody)) {
                logger.warn("[XSS过滤器] JSON请求体包含XSS攻击特征，已过滤");
                logger.debug("[XSS过滤器] 请求体原始值: {}，过滤后: {}", truncateForLog(bodyString), truncateForLog(filteredBody));
            }

            byte[] filteredBytes = filteredBody.getBytes(StandardCharsets.UTF_8);
            return new jakarta.servlet.ServletInputStream() {
                private int index = 0;

                @Override
                public int read() throws IOException {
                    if (index >= filteredBytes.length) {
                        return -1;
                    }
                    return filteredBytes[index++];
                }

                @Override
                public boolean isFinished() {
                    return index >= filteredBytes.length;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(jakarta.servlet.ReadListener listener) {
                }
            };
        }

        private String filterJsonBody(String body) {
            return XssUtil.filterJson(body);
        }

        @Override
        public java.io.BufferedReader getReader() throws IOException {
            return new java.io.BufferedReader(new java.io.InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        private String truncateForLog(String input) {
            if (input == null) {
                return "null";
            }
            if (input.length() <= 200) {
                return input;
            }
            return input.substring(0, 200) + "...[truncated]";
        }
    }
}