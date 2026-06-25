package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.PasswordUpdateRequest;
import com.example.foodrecommend.model.dto.UserProfileUpdateRequest;
import com.example.foodrecommend.service.ReviewService;
import com.example.foodrecommend.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ReviewService reviewService;

    /**
     * 从请求中获取当前用户ID
     */
    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        return (Long) userId;
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/profile")
    public ApiResult<?> getProfile(HttpServletRequest request) {
        Long userId = getUserId(request);
        User user = userService.findById(userId);
        user.setPassword(null);
        return ApiResult.success(user);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/profile")
    public ApiResult<?> updateProfile(@RequestBody UserProfileUpdateRequest req, HttpServletRequest request) {
        Long userId = getUserId(request);
        User user = userService.updateUser(
                userId,
                req.getUsername(),
                req.getEmail(),
                req.getPreferCity(),
                req.getPreferCuisine()
        );
        user.setPassword(null);
        return ApiResult.success("更新成功", user);
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public ApiResult<?> updatePassword(@RequestBody PasswordUpdateRequest req, HttpServletRequest request) {
        Long userId = getUserId(request);
        boolean result = userService.updatePassword(userId, req.getOldPassword(), req.getNewPassword());
        if (result) {
            return ApiResult.success("密码修改成功", null);
        } else {
            return ApiResult.error("原密码错误");
        }
    }

    /**
     * 获取当前用户的评论列表
     */
    @GetMapping("/reviews")
    public ApiResult<?> getUserReviews(HttpServletRequest request) {
        Long userId = getUserId(request);
        List<Review> reviews = reviewService.getUserReviews(userId);
        return ApiResult.success(reviews);
    }

    /**
     * 上传头像
     */
    @PostMapping("/avatar")
    public ApiResult<?> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = getUserId(request);
        try {
            String originalName = file.getOriginalFilename();
            String ext = originalName.substring(originalName.lastIndexOf("."));
            String fileName = userId + "_" + System.currentTimeMillis() + ext;
            String uploadPath = System.getProperty("user.dir") + "/uploads/avatars/";
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File destFile = new File(uploadPath + fileName);
            file.transferTo(destFile);
            String avatarUrl = "/uploads/avatars/" + fileName;

            // ✅ 改为调用专门的 updateAvatar 方法
            userService.updateAvatar(userId, avatarUrl);
            return ApiResult.success("上传成功", avatarUrl);
        } catch (Exception e) {
            return ApiResult.error("上传失败: " + e.getMessage());
        }
    }
}