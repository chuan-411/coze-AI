package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @PostMapping("/submit")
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
        // userId 可以为 null，允许匿名提交

        Feedback feedback = new Feedback();
        feedback.setUserId(userId);
        feedback.setUserName(userName);
        feedback.setRestaurantId(restaurantId);
        feedback.setContent(content);
        feedback.setRating(rating);

        feedbackMapper.insert(feedback);
        return ApiResult.success("反馈提交成功，商家会尽快回复您");
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<List<Feedback>> getFeedbackByRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId) {
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        return ApiResult.success(feedbackMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/reply")
    public ApiResult<String> replyFeedback(
            @Parameter(description = "反馈ID", example = "1") @PathVariable Long id,
            @Parameter(description = "回复内容", example = "谢谢您的评价") @RequestParam String reply) {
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
    public ApiResult<List<Map<String, Object>>> getUserFeedbacks(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        List<Feedback> feedbacks = feedbackMapper.selectList(wrapper);

        List<Long> restaurantIds = feedbacks.stream()
                .map(Feedback::getRestaurantId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Restaurant> restaurantMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            restaurantMap = restaurants.stream()
                    .collect(Collectors.toMap(Restaurant::getId, r -> r));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Feedback feedback : feedbacks) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", feedback.getId());
            map.put("userId", feedback.getUserId());
            map.put("userName", feedback.getUserName());
            map.put("restaurantId", feedback.getRestaurantId());
            Restaurant restaurant = restaurantMap.get(feedback.getRestaurantId());
            map.put("restaurantName", restaurant != null ? restaurant.getName() : "未知餐厅");
            map.put("content", feedback.getContent());
            map.put("rating", feedback.getRating());
            map.put("reply", feedback.getReply());
            map.put("createTime", feedback.getCreateTime());
            map.put("replyTime", feedback.getReplyTime());
            result.add(map);
        }

        return ApiResult.success(result);
    }
}