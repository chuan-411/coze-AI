package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.LoginRequest;
import com.example.foodrecommend.model.dto.LoginResponse;
import com.example.foodrecommend.model.dto.RegisterRequest;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
/**
 * 认证控制器（AuthController）
 *
 * ==================== 核心功能 ====================
 * 1. 用户注册：接收注册信息，创建新用户
 * 2. 用户登录：验证用户名密码，生成并返回 JWT Token
 *
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    /**
     * 用户服务层
     */
    @Autowired
    private UserService userService;
    /**
     * JWT工具类
     */
    @Autowired
    private JwtUtils jwtUtils;

    // 接口1：用户注册
    @PostMapping("/register")
    public ApiResult<User> register(@RequestBody RegisterRequest req) {
        try {
            //1.调用服务层执行注册逻辑
            User user = userService.register(req.getUsername(), req.getPassword(), req.getEmail(), req.getRole());
            //2.清除密码字段
            user.setPassword(null);
            //3.返回成功响应
            return ApiResult.success("注册成功", user);
        } catch (RuntimeException e) {
            //4.捕获业务异常（如用户名已存在）
            return ApiResult.error(e.getMessage());
        }
    }

    // 接口2：用户登录
    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@RequestBody LoginRequest req) {
        try {
            //1.调用服务层执行登录验证
            User user = userService.login(req.getUsername(), req.getPassword());
            //2.生成JWT Token
            String token = jwtUtils.generateToken(
                    user.getUsername(),
                    user.getRole(),
                    user.getId()
            );
            //3.清楚密码字段
            user.setPassword(null);
            //4.构建登录响应
            LoginResponse response = new LoginResponse();
            response.setToken(token);
            //4.1  构建用户信息子对象
            LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo();
            userInfo.setId(user.getId());
            userInfo.setUsername(user.getUsername());
            userInfo.setEmail(user.getEmail());
            userInfo.setAvatar(user.getAvatar());
            userInfo.setRole(user.getRole());
            userInfo.setPreferCity(user.getPreferCity());
            response.setUserInfo(userInfo);
            //5.返回成功响应
            return ApiResult.success("登录成功", response);
        } catch (RuntimeException e) {
            //6.捕获业务异常
            return ApiResult.error(e.getMessage());
        }
    }
}