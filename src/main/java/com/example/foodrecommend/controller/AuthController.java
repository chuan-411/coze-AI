package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.LoginRequest;
import com.example.foodrecommend.model.dto.LoginResponse;
import com.example.foodrecommend.model.dto.RegisterRequest;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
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
 * 2. 用户登录：验证用户名密码，生成并返回双 Token（Access Token + Refresh Token）
 * 3. Token 刷新：使用 Refresh Token 获取新的 Access Token
 * 
 * ==================== 双 Token 机制 ====================
 * 为提升用户体验和安全性，系统采用双 Token 机制：
 * - Access Token：有效期较短（默认24小时），用于日常 API 认证
 * - Refresh Token：有效期较长（默认7天），用于在 Access Token 过期时获取新的 Access Token
 * 
 * 【工作流程】
 * 1. 用户登录成功 → 后端返回 Access Token 和 Refresh Token
 * 2. 前端保存两个 Token 到 localStorage
 * 3. 日常请求携带 Access Token（放在 Authorization 请求头）
 * 4. 当 Access Token 过期返回 401 时，前端使用 Refresh Token 调用 /refresh 接口
 * 5. 后端验证 Refresh Token 有效 → 返回新的 Access Token
 * 6. 前端用新的 Access Token 继续请求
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

    /**
     * 接口1：用户注册
     * 
     * 接收用户注册信息，创建新用户。
     * 
     * @param req 注册请求（包含用户名、密码、邮箱、角色）
     * @return ApiResult<User> 注册成功返回用户信息（不含密码）
     */
    @PostMapping("/register")
    public ApiResult<User> register(@RequestBody RegisterRequest req) {
        try {
            //1.调用服务层执行注册逻辑
            User user = userService.register(req.getUsername(), req.getPassword(), req.getEmail(), req.getRole());
            //2.清除密码字段（敏感信息不返回）
            user.setPassword(null);
            //3.返回成功响应
            return ApiResult.success("注册成功", user);
        } catch (RuntimeException e) {
            //4.捕获业务异常（如用户名已存在）
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 接口2：用户登录
     * 
     * 验证用户名密码，生成并返回双 Token（Access Token + Refresh Token）。
     * 
     * @param req 登录请求（包含用户名、密码）
     * @return ApiResult<LoginResponse> 登录成功返回双 Token 和用户信息
     */
    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@RequestBody LoginRequest req) {
        try {
            //1.调用服务层执行登录验证
            User user = userService.login(req.getUsername(), req.getPassword());
            
            //2.生成 Access Token（访问令牌）
            String accessToken = jwtUtils.generateToken(
                    user.getUsername(),
                    user.getRole(),
                    user.getId()
            );
            
            //3.生成 Refresh Token（刷新令牌）
            //如果用户勾选了"记住我"，生成长期 Refresh Token（30天），否则生成普通 Refresh Token（7天）
            String refreshToken;
            if (Boolean.TRUE.equals(req.getRememberMe())) {
                refreshToken = jwtUtils.generateLongRefreshToken(
                        user.getUsername(),
                        user.getId()
                );
            } else {
                refreshToken = jwtUtils.generateRefreshToken(
                        user.getUsername(),
                        user.getId()
                );
            }
            
            //4.清除密码字段（敏感信息不返回）
            user.setPassword(null);
            
            //5.构建登录响应
            LoginResponse response = new LoginResponse();
            response.setToken(accessToken);           // 设置 Access Token
            response.setRefreshToken(refreshToken);   // 设置 Refresh Token
            
            //5.1 构建用户信息子对象
            LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo();
            userInfo.setId(user.getId());
            userInfo.setUsername(user.getUsername());
            userInfo.setEmail(user.getEmail());
            userInfo.setAvatar(user.getAvatar());
            userInfo.setRole(user.getRole());
            userInfo.setPreferCity(user.getPreferCity());
            response.setUserInfo(userInfo);
            
            //6.返回成功响应
            return ApiResult.success("登录成功", response);
        } catch (RuntimeException e) {
            //7.捕获业务异常（如用户名或密码错误）
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 接口3：Token 刷新
     * 
     * 使用 Refresh Token 获取新的 Access Token。
     * 当 Access Token 过期时，前端可以调用此接口获取新的 Access Token，
     * 无需用户重新登录，提升用户体验。
     * 
     * 【安全验证】
     * 1. 验证 Refresh Token 的签名和格式是否有效
     * 2. 验证 Refresh Token 是否过期
     * 3. 验证 Refresh Token 的类型是否为 refresh
     * 4. 根据 Refresh Token 中的 userId 查询用户信息
     * 5. 生成新的 Access Token 返回给前端
     * 
     * @param request HTTP 请求对象，用于获取 Authorization 请求头中的 Refresh Token
     * @return ApiResult<LoginResponse> 返回新的 Access Token（不含用户信息）
     */
    @PostMapping("/refresh")
    public ApiResult<LoginResponse> refresh(HttpServletRequest request) {
        //1.从请求头中获取 Refresh Token
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ApiResult.error(401, "未提供 Refresh Token");
        }
        String refreshToken = authHeader.substring(7);
        
        try {
            //2.验证 Refresh Token 是否有效（签名和格式）
            if (!jwtUtils.validateToken(refreshToken)) {
                return ApiResult.error(401, "Refresh Token 无效");
            }
            
            //3.验证 Refresh Token 是否已过期
            if (jwtUtils.isTokenExpired(refreshToken)) {
                return ApiResult.error(401, "Refresh Token 已过期，请重新登录");
            }
            
            //4.验证是否为 Refresh Token 类型
            if (!jwtUtils.isRefreshToken(refreshToken)) {
                return ApiResult.error(401, "无效的 Token 类型");
            }
            
            //5.从 Refresh Token 中解析用户信息
            Long userId = jwtUtils.getUserIdFromToken(refreshToken);
            String username = jwtUtils.getUsernameFromToken(refreshToken);
            
            if (userId == null || username == null) {
                return ApiResult.error(401, "Refresh Token 解析失败");
            }
            
            //6.根据 userId 查询用户信息（获取角色）
            User user = userService.findById(userId);
            if (user == null) {
                return ApiResult.error(401, "用户不存在");
            }
            
            //7.生成新的 Access Token
            String newAccessToken = jwtUtils.generateToken(
                    user.getUsername(),
                    user.getRole(),
                    user.getId()
            );
            
            //8.生成新的 Refresh Token（可选：每次刷新都生成新的 Refresh Token，增加安全性）
            String newRefreshToken = jwtUtils.generateRefreshToken(
                    user.getUsername(),
                    user.getId()
            );
            
            //9.构建刷新响应
            LoginResponse response = new LoginResponse();
            response.setToken(newAccessToken);           // 设置新的 Access Token
            response.setRefreshToken(newRefreshToken);   // 设置新的 Refresh Token
            
            //10.返回成功响应
            return ApiResult.success("Token 刷新成功", response);
        } catch (Exception e) {
            //11.捕获异常
            return ApiResult.error(401, "Token 刷新失败: " + e.getMessage());
        }
    }
}