package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.PasswordUpdateRequest;
import com.example.foodrecommend.model.dto.UserProfileUpdateRequest;
import com.example.foodrecommend.service.ReviewService;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.ImageUtils;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * 用户控制器
 * ==================== 核心功能 ====================
 * 1. 获取当前登录用户的个人信息
 * 2. 更新用户的个人信息（用户名、邮箱、偏好城市、偏好菜系）
 * 3. 修改用户密码（需要验证旧密码）
 * 4. 获取当前用户的评论列表
 * 5. 上传用户头像
 * 
 * ==================== 权限要求 ====================
 * 所有接口均需用户登录，支持 user、manager、boss 三种角色访问。
 * 用户只能访问和修改自己的个人信息，业务层已实现数据隔离。
 */
@RestController
@RequestMapping("/api/user")
@RequireRole({"user", "manager", "boss"})
public class UserController extends BaseController {
    /**
     * 用户服务层
     */
    @Autowired
    private UserService userService;
    /**
     * 评论服务层
     */
    @Autowired
    private ReviewService reviewService;
    //接口1：获取用户个人信息
    /**
     * 获取当前登录用户的个人信息
     * @param request HTTP 请求对象（用于获取用户ID）
     * @return ApiResult<User> 包含用户信息（不含密码）
     */

    @GetMapping("/profile")
    public ApiResult<User> getProfile(HttpServletRequest request) {
        //1.获取当前登录用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            //未登录，返回401
            return ApiResult.error("请先登录");
        }
        //2.查询用户信息
        User user = userService.findById(userId);
        if (user == null) {
            return ApiResult.error("用户不存在");
        }
        //3.清除密码
        user.setPassword(null);
        //4.返回用户信息
        return ApiResult.success(user);
    }
    //接口2：更新用户个人信息

    /**
     *
     * @param req 用户信息更新请求 DTO（包含用户名、邮箱、偏好城市、偏好菜系）
     * @param request HTTP请求对象（获取userId）
     * @return ApiResult<User> 包含更新后的用户信息
     */
    @PutMapping("/profile")
    public ApiResult<User> updateProfile(@RequestBody UserProfileUpdateRequest req, HttpServletRequest request) {
        //1.获取当前登录用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.调用服务层更新用户信息
        User user = userService.updateUser(
                userId,
                req.getUsername(),
                req.getEmail(),
                req.getPreferCity(),
                req.getPreferCuisine()
        );
        //3.清除密码
        user.setPassword(null);
        //4.返回更新后的用户信息
        return ApiResult.success("更新成功", user);
    }
    //接口3：修改用户密码

    /**
     *
     * @param req 密码更新请求 DTO(包含旧密码和新密码)
     * @param request HTTP 请求对象 （获取userId）
     * @return ApiResult<String> 成功或失败信息
     */
    @PutMapping("/password")
    public ApiResult<String> updatePassword(@RequestBody PasswordUpdateRequest req, HttpServletRequest request) {
        //1. 获取当前登录用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //调用服务层修改密码
        boolean result = userService.updatePassword(userId, req.getOldPassword(), req.getNewPassword());
        if (result) {
            return ApiResult.success("密码修改成功", null);
        } else {
            return ApiResult.error("原密码错误");
        }
    }
    //接口4：获取用户评论列表（分页）

    /**
     * 获取用户评论列表（支持分页）
     * 
     * @param request HTTP请求对象（获取userId）
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Review>> 分页评论列表
     */
    @GetMapping("/reviews")
    public ApiResult<Page<Review>> getUserReviews(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        //1. 获取当前登录用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.查询用户的所有评论（分页）
        Page<Review> reviews = reviewService.getUserReviews(userId, pageNum, pageSize);
        //3.返回评论列表
        return ApiResult.success(reviews);
    }
    //接口5：上传头像

    /**
     *
     * @param file 上传的图片文件
     * @param request HTTP请求对象（获取userId）
     * @return ApiResult<String> 头像访问URL
     */
    @PostMapping("/avatar")
    public ApiResult<String> uploadAvatar(
            @Parameter(description = "头像文件", required = true) @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        //1.获取登录用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        if (!ImageUtils.isAllowedContentType(file.getContentType()) || !ImageUtils.isAllowedExtension(file.getOriginalFilename())) {
            return ApiResult.error("不支持的图片格式，请上传 JPG/PNG/WebP/GIF/BMP 格式");
        }
        try {
            //2.构建上传目录路径
            String uploadPath = System.getProperty("user.dir") + "/uploads/avatars/";
            //3.确保目录存在（不存在则递归创建）
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            //4.保留原文件名和扩展名
            String originalName = file.getOriginalFilename();
            String fileName = userId + "_" + System.currentTimeMillis() + originalName.substring(originalName.lastIndexOf("."));
            //5.创建目标文件对象
            File destFile = new File(uploadPath + fileName);
            //6.保存上传的文件
            file.transferTo(destFile);
            //7.构建访问URL（相对路径）
            String avatarUrl = "/uploads/avatars/" + fileName;
            //8.更新数据库中的头像URL
            userService.updateAvatar(userId, avatarUrl);
            //9.返回头像URL
            return ApiResult.success("上传成功", avatarUrl);
        } catch (Exception e) {
            //捕获异常
            return ApiResult.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传餐厅图片 - 商家上传餐厅图片
     *
     * @param file 上传的图片文件
     * @return ApiResult<String> 文件访问路径
     */
    @PostMapping("/upload/restaurant")
    @RequireRole({"manager", "boss"})
    public ApiResult<String> uploadRestaurantImage(
            @Parameter(description = "上传的图片文件", required = true) @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ApiResult.error("文件不能为空");
        }
        if (!ImageUtils.isAllowedContentType(file.getContentType()) || !ImageUtils.isAllowedExtension(file.getOriginalFilename())) {
            return ApiResult.error("不支持的图片格式，请上传 JPG/PNG/WebP/GIF/BMP 格式");
        }
        try {
            String uploadPath = System.getProperty("user.dir") + "/uploads/restaurants/";
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String originalName = file.getOriginalFilename();
            String fileName = UUID.randomUUID() + "_" + originalName;
            File dest = new File(uploadPath + fileName);
            file.transferTo(dest);
            
            return ApiResult.success("/uploads/restaurants/" + fileName);
        } catch (IOException e) {
            return ApiResult.error("上传失败：" + e.getMessage());
        }
    }
}