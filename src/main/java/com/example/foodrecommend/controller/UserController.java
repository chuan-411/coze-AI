package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.PasswordUpdateRequest;
import com.example.foodrecommend.model.dto.UserProfileUpdateRequest;
import com.example.foodrecommend.service.ReviewService;
import com.example.foodrecommend.service.UserService;
import io.swagger.v3.oas.annotations.Parameter;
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

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping("/profile")
    public ApiResult<User> getProfile(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        User user = userService.findById(userId);
        if (user == null) {
            return ApiResult.error("用户不存在");
        }
        user.setPassword(null);
        return ApiResult.success(user);
    }

    @PutMapping("/profile")
    public ApiResult<User> updateProfile(@RequestBody UserProfileUpdateRequest req, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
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

    @PutMapping("/password")
    public ApiResult<String> updatePassword(@RequestBody PasswordUpdateRequest req, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean result = userService.updatePassword(userId, req.getOldPassword(), req.getNewPassword());
        if (result) {
            return ApiResult.success("密码修改成功", null);
        } else {
            return ApiResult.error("原密码错误");
        }
    }

    @GetMapping("/reviews")
    public ApiResult<List<Review>> getUserReviews(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Review> reviews = reviewService.getUserReviews(userId);
        return ApiResult.success(reviews);
    }

    @PostMapping("/avatar")
    public ApiResult<String> uploadAvatar(
            @Parameter(description = "头像文件", required = true) @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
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

            userService.updateAvatar(userId, avatarUrl);
            return ApiResult.success("上传成功", avatarUrl);
        } catch (Exception e) {
            return ApiResult.error("上传失败: " + e.getMessage());
        }
    }
}