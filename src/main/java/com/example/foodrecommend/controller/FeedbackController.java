package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.FeedbackService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 反馈控制器
 * 提供用户反馈的提交、查询、商家回复等功能。
 * 支持匿名反馈（userId 可为空），用户登录后可查看自己的历史反馈。
 * 
 * ==================== 权限要求 ====================
 * - 提交反馈：允许匿名访问（allowAnonymous = true），登录用户会记录用户ID
 * - 查询餐厅反馈列表：公共接口，无需登录
 * - 回复反馈：需要 manager 或 boss 角色（商家回复自己餐厅的反馈）
 * - 查询个人反馈：需要 user、manager、boss 角色（仅能查看自己的反馈）
 */
@RestController
@RequestMapping("/api/feedback")
@RequireRole({"user", "manager", "boss"})
public class FeedbackController extends BaseController {

    @Autowired
    private FeedbackService feedbackService;

    /**
     * 提交反馈
     */
    @PostMapping("/submit")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<String> submitFeedback(
            @Parameter(description = "餐厅ID", example = "1") @RequestParam Long restaurantId,
            @Parameter(description = "反馈内容", example = "菜品很好吃") @RequestParam String content,
            @Parameter(description = "评分（1-5）", example = "4") @RequestParam(required = false) Integer rating,
            @Parameter(description = "用户名", example = "张三") @RequestParam(required = false) String userName,
            HttpServletRequest request) {
        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入反馈内容");
        }
        if (rating != null && (rating < 1 || rating > 5)) {
            return ApiResult.error("评分必须在1-5之间");
        }

        Long userId = getUserId(request);
        feedbackService.submitFeedback(userId, restaurantId, content, rating, userName);
        return ApiResult.success("反馈提交成功，商家会尽快回复您");
    }

    /**
     * 获取指定餐厅的所有反馈列表（支持分页）
     */
    @GetMapping("/restaurant/{restaurantId}")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<Page<Feedback>> getFeedbackByRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResult.success(feedbackService.getFeedbackByRestaurant(restaurantId, pageNum, pageSize));
    }

    /**
     * 商家回复反馈
     */
    @PutMapping("/{id}/reply")
    @RequireRole({"manager", "boss"})
    public ApiResult<String> replyFeedback(
            @Parameter(description = "反馈ID", example = "1") @PathVariable Long id,
            @Parameter(description = "回复内容", example = "谢谢您的评价") @RequestParam String reply) {
        boolean result = feedbackService.replyFeedback(id, reply);
        return result ? ApiResult.success("回复成功") : ApiResult.error("反馈不存在");
    }

    /**
     * 获取当前登录用户的所有历史反馈（支持分页）
     */
    @GetMapping("/user")
    public ApiResult<Map<String, Object>> getUserFeedbacks(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(feedbackService.getUserFeedbacks(userId, pageNum, pageSize));
    }
}