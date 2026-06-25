package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.LoginRequest;
import com.example.foodrecommend.model.dto.RegisterRequest;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtils jwtUtils;

    @PostMapping("/register")
    public ApiResult<?> register(@RequestBody RegisterRequest req) {
        try {
            User user = userService.register(req.getUsername(), req.getPassword(), req.getEmail());
            // 返回用户信息（不包含密码）
            user.setPassword(null);
            return ApiResult.success("注册成功", user);
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ApiResult<?> login(@RequestBody LoginRequest req) {
        try {
            User user = userService.login(req.getUsername(), req.getPassword());
            String token = jwtUtils.generateToken(user.getUsername());
            user.setPassword(null); // 清空密码
            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("user", user);
            return ApiResult.success("登录成功", data);
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }
}