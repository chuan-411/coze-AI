package com.example.foodrecommend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 自定义 HttpServletRequestWrapper，用于对请求参数进行 XSS 攻击防护
 * 
 * 该类在处理请求参数时，自动对参数值进行 XSS 攻击防护，防止用户输入的危险内容被解析为 HTML 元素。
 */
public class XssHttpServletRequestWrapper extends HttpServletRequestWrapper {

    /**
     * 构造函数，初始化 HttpServletRequestWrapper
     * 
     * @param request 原始 HttpServletRequest 实例
     */
    public XssHttpServletRequestWrapper(HttpServletRequest request) {
        super(request);
    }
    /**
     * 重写 getParameter 方法，对单个参数值进行 XSS 过滤
     * 
     * @param name 参数名
     * @return 过滤后的参数值，若原始值为 null 则返回 null
     */
    @Override
    public String getParameter(String name) {
        String value = super.getParameter(name);
        return sanitize(value);
    }
    /**
     * 重写 getParameterValues 方法，对多个参数值进行 XSS 过滤
     * 
     * @param name 参数名
     * @return 过滤后的参数值数组，若原始值为 null 则返回 null
     */
    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (values == null) {
            return null;
        }
        for (int i = 0; i < values.length; i++) {
            values[i] = sanitize(values[i]);
        }
        return values;
    }
    /**
     * 重写 getParameterMap 方法，对所有参数值进行 XSS 过滤
     * 
     * @return 过滤后的参数值映射射，若原始值为 null 则返回 null
     */
    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> map = super.getParameterMap();
        Map<String, String[]> sanitizedMap = new HashMap<>();
        for (Map.Entry<String, String[]> entry : map.entrySet()) {
            String[] values = entry.getValue();
            for (int i = 0; i < values.length; i++) {
                values[i] = sanitize(values[i]);
            }
            sanitizedMap.put(entry.getKey(), values);
        }
        return sanitizedMap;
    }
    /**
     * 对字符串值进行 XSS 过滤
     * 
     * @param value 待过滤的字符串值
     * @return 过滤后的字符串值，若原始值为 null 则返回 null
     */
    private String sanitize(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        value = value.replaceAll("<", "&lt;")
                .replaceAll(">", "&gt;")
                .replaceAll("\"", "&quot;")
                .replaceAll("'", "&#x27;")
                .replaceAll("\\(", "&#40;")
                .replaceAll("\\)", "&#41;")
                .replaceAll("eval\\((.*)\\)", "")
                .replaceAll("[\\\"\\'][\\s]*javascript:(.*)[\\\"\\']", "\"\"");
        return value;
    }
}