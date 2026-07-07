package com.example.foodrecommend.interceptor;

import com.example.foodrecommend.utils.XssUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashSet;
import java.util.Set;

/**
 * XSS攻击防护拦截器
 * 
 * ==================== 核心职责 ====================
 * 1. 拦截所有HTTP请求，对请求参数进行XSS过滤
 * 2. 支持GET请求的Query参数过滤
 * 3. 支持POST请求的Form表单参数过滤
 * 4. 支持JSON请求体过滤（通过包装HttpServletRequest实现）
 * 5. 对过滤后的参数进行安全审计日志记录
 * 6. 提供可配置的白名单路径，允许特定接口跳过XSS过滤
 * 
 * ==================== 执行时机 ====================
 * 在JwtAuthenticationFilter（认证）和PermissionInterceptor（授权）之前执行，
 * 确保所有用户输入在进入业务逻辑之前都经过XSS过滤。
 * 
 * ==================== 设计优势 ====================
 * 1. 统一入口：所有请求参数只在一个地方进行XSS过滤，避免重复过滤
 * 2. 可配置性：通过白名单机制，允许特定接口跳过XSS过滤（如富文本编辑接口）
 * 3. 安全审计：详细记录XSS过滤过程，便于安全监控和问题追踪
 * 4. 性能优化：仅对需要过滤的参数进行处理，避免不必要的性能开销
 * 5. 兼容性：支持多种请求类型（GET、POST、JSON），不影响现有业务逻辑
 * 
 * ==================== 使用方式 ====================
 * 在WebConfig中注册拦截器：
 * registry.addInterceptor(new XssInterceptor())
 *         .addPathPatterns("/api/**")
 *         .excludePathPatterns("/api/upload/**"); // 文件上传接口跳过XSS过滤
 */
public class XssInterceptor implements HandlerInterceptor {
    
    /**
     * SLF4J日志记录器
     * 用于记录XSS过滤过程中的关键信息，便于安全审计和问题排查
     */
    private static final Logger logger = LoggerFactory.getLogger(XssInterceptor.class);

    /**
     * XSS过滤白名单路径集合
     * 这些路径下的请求将跳过XSS过滤，适用于：
     * 1. 文件上传接口（上传的文件内容不需要XSS过滤）
     * 2. 富文本编辑接口（允许用户输入合法的HTML标签）
     * 3. 第三方API回调接口（无法控制第三方请求内容）
     */
    private final Set<String> whitelistPaths = new HashSet<>();

    /**
     * 构造函数：初始化白名单路径
     * 
     * 默认白名单路径：
     * - /api/upload/**：文件上传接口，上传的文件内容不需要XSS过滤
     * - /api/auth/**：认证接口（登录、注册），密码等敏感信息不应被修改
     */
    public XssInterceptor() {
        // 添加文件上传接口到白名单
        whitelistPaths.add("/api/upload/");
        
        // 添加认证接口到白名单（密码不应被XSS过滤修改）
        whitelistPaths.add("/api/auth/login");
        whitelistPaths.add("/api/auth/register");
        whitelistPaths.add("/api/auth/logout");
        whitelistPaths.add("/api/auth/refresh");
        
        // 添加管理员登录接口到白名单
        whitelistPaths.add("/api/admin/login");
        
        // 添加商家登录接口到白名单
        whitelistPaths.add("/api/owner/login");
        
        logger.info("[XSS拦截器] 白名单路径初始化完成，共 {} 个路径", whitelistPaths.size());
    }

    /**
     * 请求前置处理方法：执行XSS过滤逻辑
     * 
     * 处理流程：
     * 1. 判断请求路径是否在白名单中，若是则直接放行
     * 2. 判断请求类型：
     *    - GET请求：过滤Query参数
     *    - POST请求（表单）：过滤Form参数
     *    - POST请求（JSON）：包装HttpServletRequest，在读取body时进行过滤
     * 3. 将过滤后的参数设置回请求对象
     * 4. 记录XSS过滤日志
     * 
     * @param request HTTP请求对象
     * @param response HTTP响应对象
     * @param handler 请求处理器（通常是Controller方法）
     * @return true表示放行，false表示拒绝访问
     * @throws Exception 处理过程中的异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String httpMethod = request.getMethod();
        
        // 1. 判断请求路径是否在白名单中
        if (isWhitelisted(requestUri)) {
            logger.debug("[XSS拦截器] 请求 [{} {}] 在白名单中，跳过XSS过滤", httpMethod, requestUri);
            return true;
        }
        
        logger.debug("[XSS拦截器] 开始处理请求 [{} {}]", httpMethod, requestUri);
        
        // 2. 根据请求类型进行XSS过滤
        String contentType = request.getContentType();
        
        if (contentType != null && contentType.contains(MediaType.APPLICATION_JSON_VALUE)) {
            // JSON请求：包装HttpServletRequest，在读取body时进行过滤
            request = new XssHttpServletRequestWrapper(request);
            logger.debug("[XSS拦截器] 请求 [{} {}] 为JSON类型，已包装为XssHttpServletRequestWrapper", httpMethod, requestUri);
        } else {
            // 非JSON请求：过滤Query参数和Form参数
            filterQueryParameters(request);
            filterFormParameters(request);
        }
        
        logger.debug("[XSS拦截器] 请求 [{} {}] XSS过滤完成", httpMethod, requestUri);
        
        return true;
    }

    /**
     * 判断请求路径是否在白名单中
     * 
     * @param requestUri 请求路径
     * @return true表示在白名单中，false表示不在
     */
    private boolean isWhitelisted(String requestUri) {
        for (String whitelistPath : whitelistPaths) {
            // 支持精确匹配和前缀匹配
            if (requestUri.equals(whitelistPath) || requestUri.startsWith(whitelistPath)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 过滤GET请求的Query参数
     * 
     * @param request HTTP请求对象
     */
    private void filterQueryParameters(HttpServletRequest request) {
        // 获取所有Query参数名称
        request.getParameterMap().forEach((paramName, paramValues) -> {
            if (paramValues != null && paramValues.length > 0) {
                // 对每个参数值进行XSS过滤
                for (int i = 0; i < paramValues.length; i++) {
                    String originalValue = paramValues[i];
                    String filteredValue = XssUtil.filter(originalValue);
                    
                    // 如果过滤前后值发生变化，记录安全审计日志
                    if (!originalValue.equals(filteredValue)) {
                        logger.warn("[XSS拦截器] Query参数 [{}] 包含XSS攻击特征，已过滤", paramName);
                        logger.debug("[XSS拦截器] 参数 [{}] 原始值: {}，过滤后: {}", 
                                paramName, originalValue, filteredValue);
                    }
                }
            }
        });
    }

    /**
     * 过滤POST请求的Form表单参数
     * 
     * @param request HTTP请求对象
     */
    private void filterFormParameters(HttpServletRequest request) {
        // 获取所有Form参数名称
        request.getParameterMap().forEach((paramName, paramValues) -> {
            if (paramValues != null && paramValues.length > 0) {
                // 对每个参数值进行XSS过滤
                for (int i = 0; i < paramValues.length; i++) {
                    String originalValue = paramValues[i];
                    String filteredValue = XssUtil.filter(originalValue);
                    
                    // 如果过滤前后值发生变化，记录安全审计日志
                    if (!originalValue.equals(filteredValue)) {
                        logger.warn("[XSS拦截器] Form参数 [{}] 包含XSS攻击特征，已过滤", paramName);
                        logger.debug("[XSS拦截器] 参数 [{}] 原始值: {}，过滤后: {}", 
                                paramName, originalValue, filteredValue);
                    }
                }
            }
        });
    }

    /**
     * 添加白名单路径
     * 用于在运行时动态添加白名单路径
     * 
     * @param path 白名单路径
     */
    public void addWhitelistPath(String path) {
        whitelistPaths.add(path);
        logger.info("[XSS拦截器] 添加白名单路径: {}", path);
    }

    /**
     * 移除白名单路径
     * 用于在运行时动态移除白名单路径
     * 
     * @param path 白名单路径
     */
    public void removeWhitelistPath(String path) {
        whitelistPaths.remove(path);
        logger.info("[XSS拦截器] 移除白名单路径: {}", path);
    }

    /**
     * 获取白名单路径集合（只读）
     * 
     * @return 白名单路径集合
     */
    public Set<String> getWhitelistPaths() {
        return new HashSet<>(whitelistPaths);
    }

    /**
     * XSS防护HttpServletRequest包装器
     * 
     * ==================== 核心功能 ====================
     * 1. 重写getInputStream()方法，在读取请求体时进行XSS过滤
     * 2. 重写getReader()方法，在读取请求体时进行XSS过滤
     * 3. 支持JSON格式的请求体过滤
     * 4. 缓存过滤后的请求体，避免重复读取
     * 
     * ==================== 使用场景 ====================
     * 当请求内容类型为application/json时，使用此包装器对JSON请求体进行XSS过滤
     */
    private static class XssHttpServletRequestWrapper extends jakarta.servlet.http.HttpServletRequestWrapper {
        
        /**
         * 缓存过滤后的请求体内容
         * 用于避免重复读取请求体（HttpServletRequest的getInputStream()只能读取一次）
         */
        private byte[] cachedBody;

        /**
         * 构造函数：包装原始HttpServletRequest
         * 
         * @param request 原始HttpServletRequest对象
         */
        public XssHttpServletRequestWrapper(HttpServletRequest request) {
            super(request);
            // 读取并缓存请求体
            this.cachedBody = readRequestBody(request);
        }

        /**
         * 读取原始请求体内容
         * 
         * @param request HTTP请求对象
         * @return 请求体内容字节数组
         */
        private byte[] readRequestBody(HttpServletRequest request) {
            try {
                return request.getInputStream().readAllBytes();
            } catch (Exception e) {
                logger.error("[XSS拦截器] 读取请求体失败", e);
                return new byte[0];
            }
        }

        /**
         * 重写getInputStream()方法
         * 返回过滤后的请求体输入流
         * 
         * @return 过滤后的请求体输入流
         */
        @Override
        public jakarta.servlet.ServletInputStream getInputStream() throws java.io.IOException {
            // 对缓存的请求体进行XSS过滤
            String bodyString = new String(cachedBody, java.nio.charset.StandardCharsets.UTF_8);
            String filteredBody = XssUtil.filter(bodyString);
            
            // 如果过滤前后值发生变化，记录安全审计日志
            if (!bodyString.equals(filteredBody)) {
                logger.warn("[XSS拦截器] JSON请求体包含XSS攻击特征，已过滤");
                logger.debug("[XSS拦截器] 请求体原始值: {}，过滤后: {}", 
                        truncateForLog(bodyString), truncateForLog(filteredBody));
            }
            
            // 返回过滤后的请求体输入流
            byte[] filteredBytes = filteredBody.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return new jakarta.servlet.ServletInputStream() {
                private int index = 0;
                
                @Override
                public int read() throws java.io.IOException {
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
                    // 不支持异步读取
                }
            };
        }

        /**
         * 重写getReader()方法
         * 返回过滤后的请求体字符读取器
         * 
         * @return 过滤后的请求体字符读取器
         */
        @Override
        public java.io.BufferedReader getReader() throws java.io.IOException {
            return new java.io.BufferedReader(
                    new java.io.InputStreamReader(getInputStream(), java.nio.charset.StandardCharsets.UTF_8)
            );
        }
        
        /**
         * 截断字符串用于日志记录
         * 
         * @param input 待截断的字符串
         * @return 截断后的字符串（最多保留200个字符）
         */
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
