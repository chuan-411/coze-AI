package com.example.foodrecommend.controller;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 控制器基类
 * 
 * 抽取所有控制器的公共方法，减少代码重复，提高代码复用性。
 * 所有需要用户登录的控制器都应继承此类。
 * 
 * @author system
 */
public class BaseController {

    /**
     * 从请求中获取当前登录用户ID
     * 
     * 通过 JwtAuthenticationFilter 过滤器将用户ID存储在请求属性中，
     * 此方法用于统一提取该属性。
     * 
     * @param request HTTP请求对象
     * @return 用户ID，如果未登录或Token无效则返回null
     */
    protected Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    /**
     * 从请求中获取当前登录用户角色
     * 
     * 通过 JwtAuthenticationFilter 过滤器将用户角色存储在请求属性中，
     * 此方法用于统一提取该属性。
     * 
     * @param request HTTP请求对象
     * @return 用户角色（如 "user"、"manager"、"boss"），如果未登录则返回null
     */
    protected String getUserRole(HttpServletRequest request) {
        return (String) request.getAttribute("userRole");
    }

    /**
     * 检查用户是否已登录
     * 
     * @param request HTTP请求对象
     * @return true表示已登录，false表示未登录
     */
    protected boolean isLoggedIn(HttpServletRequest request) {
        return getUserId(request) != null;
    }

    /**
     * 检查用户是否为管理员
     * 
     * @param request HTTP请求对象
     * @return true表示是管理员，false表示不是
     */
    protected boolean isManager(HttpServletRequest request) {
        return "manager".equals(getUserRole(request));
    }

    /**
     * 检查用户是否为商家
     * 
     * @param request HTTP请求对象
     * @return true表示是商家，false表示不是
     */
    protected boolean isBoss(HttpServletRequest request) {
        return "boss".equals(getUserRole(request));
    }

    /**
     * 检查用户是否为管理员或商家
     * 
     * @param request HTTP请求对象
     * @return true表示是管理员或商家，false表示不是
     */
    protected boolean isAdminOrBoss(HttpServletRequest request) {
        String role = getUserRole(request);
        return "manager".equals(role) || "boss".equals(role);
    }
}