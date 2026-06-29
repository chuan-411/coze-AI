package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.model.ApiResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackMapper feedbackMapper;

    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        return userId != null ? (Long) userId : null;
    }

    @PostMapping("/submit")
    public ApiResult<?> submitFeedback(
            @RequestParam Long restaurantId,
            @RequestParam String content,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) String userName,
            HttpServletRequest request) {

        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入反馈内容");
        }
        if (rating != null && (rating < 1 || rating > 5)) {
            return ApiResult.error("评分必须在1-5之间");
        }

        Feedback feedback = new Feedback();
        feedback.setUserId(getUserId(request));
        feedback.setUserName(userName);
        feedback.setRestaurantId(restaurantId);
        feedback.setContent(content);
        feedback.setRating(rating);

        feedbackMapper.insert(feedback);
        return ApiResult.success("反馈提交成功，商家会尽快回复您");
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<List<Feedback>> getFeedbackByRestaurant(@PathVariable Long restaurantId) {
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        return ApiResult.success(feedbackMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/reply")
    public ApiResult<?> replyFeedback(
            @PathVariable Long id,
            @RequestParam String reply) {
        Feedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            return ApiResult.error("反馈不存在");
        }
        feedback.setReply(reply);
        feedback.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
        return ApiResult.success("回复成功");
    }

    @GetMapping("/user")
    public ApiResult<List<Feedback>> getUserFeedbacks(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("用户未登录");
        }
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        return ApiResult.success(feedbackMapper.selectList(wrapper));
    }
}
