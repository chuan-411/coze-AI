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

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtils jwtUtils;

    // ✅ 修改1：将 ApiResult<?> 改为 ApiResult<User>
    @PostMapping("/register")
    public ApiResult<User> register(@RequestBody RegisterRequest req) {
        try {
            User user = userService.register(req.getUsername(), req.getPassword(), req.getEmail(), req.getRole());
            user.setPassword(null);
            return ApiResult.success("注册成功", user);
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }

    // ✅ 修改2：将 ApiResult<?> 改为 ApiResult<LoginResponse>
    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@RequestBody LoginRequest req) {
        try {
            User user = userService.login(req.getUsername(), req.getPassword());

            String token = jwtUtils.generateToken(
                    user.getUsername(),
                    user.getRole(),
                    user.getId()
            );

            user.setPassword(null);

            LoginResponse response = new LoginResponse();
            response.setToken(token);

            LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo();
            userInfo.setId(user.getId());
            userInfo.setUsername(user.getUsername());
            userInfo.setEmail(user.getEmail());
            userInfo.setAvatar(user.getAvatar());
            userInfo.setRole(user.getRole());
            userInfo.setPreferCity(user.getPreferCity());
            response.setUserInfo(userInfo);

            return ApiResult.success("登录成功", response);
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }
}