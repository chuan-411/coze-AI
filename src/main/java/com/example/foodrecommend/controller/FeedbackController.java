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
/**
 * 反馈控制器
 * 提供用户反馈的提交、查询、商家回复等功能。
 * 支持匿名反馈（userId 可为空），用户登录后可查看自己的历史反馈。
 */
@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {
    /**
     * 反馈数据访问对象
     */
    @Autowired
    private FeedbackMapper feedbackMapper;
    /**
     * 餐厅数据访问对象
     */
    @Autowired
    private RestaurantMapper restaurantMapper;
    //提取当前登录用户ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //接口1：提交反馈

    /**
     *
     * @param restaurantId 餐厅ID
     * @param content 反馈内容
     * @param rating 评分
     * @param userName 用户名
     * @param request HTTP请求
     * @return ApiResult<String> 提交结果消息
     */
    @PostMapping("/submit")
    public ApiResult<String> submitFeedback(
            @Parameter(description = "餐厅ID", example = "1") @RequestParam Long restaurantId,
            @Parameter(description = "反馈内容", example = "菜品很好吃") @RequestParam String content,
            @Parameter(description = "评分（1-5）", example = "4") @RequestParam(required = false) Integer rating,
            @Parameter(description = "用户名", example = "张三") @RequestParam(required = false) String userName,
            HttpServletRequest request) {
        //1.校验反馈内容
        if (content == null || content.trim().isEmpty()) {
            return ApiResult.error("请输入反馈内容");
        }
        //2.校验评分
        if (rating != null && (rating < 1 || rating > 5)) {
            return ApiResult.error("评分必须在1-5之间");
        }
        //3.获取当前用户ID
        Long userId = getUserId(request);

        //4.构建反馈对象
        Feedback feedback = new Feedback();
        feedback.setUserId(userId);   // userId 可以为 null，允许匿名提交
        feedback.setUserName(userName);
        feedback.setRestaurantId(restaurantId);
        feedback.setContent(content);
        feedback.setRating(rating);
        //5.插入数据库
        feedbackMapper.insert(feedback);
        return ApiResult.success("反馈提交成功，商家会尽快回复您");
    }
    //接口2：获取指定餐厅的所有反馈列表

    /**
     *
     * @param restaurantId 餐厅ID
     * @return ApiResult<List<Feedback>> 反馈列表（包含所有字段）
     */
    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<List<Feedback>> getFeedbackByRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId) {
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        return ApiResult.success(feedbackMapper.selectList(wrapper));
    }
    //接口3：商家回复反馈

    /**
     *
     * @param id 反馈ID
     * @param reply 回复内容
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/{id}/reply")
    public ApiResult<String> replyFeedback(
            @Parameter(description = "反馈ID", example = "1") @PathVariable Long id,
            @Parameter(description = "回复内容", example = "谢谢您的评价") @RequestParam String reply) {
        //1.查询反馈是否存在
        Feedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            return ApiResult.error("反馈不存在");
        }
        //2.设置回复信息
        feedback.setReply(reply);
        feedback.setReplyTime(LocalDateTime.now());
        //3.更新数据库
        feedbackMapper.updateById(feedback);
        return ApiResult.success("回复成功");
    }
    //接口4：获取当前登录用户的所有历史反馈

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<List<Map<String, Object>>> 反馈列表，包含餐厅名称
     */
    @GetMapping("/user")
    public ApiResult<List<Map<String, Object>>> getUserFeedbacks(HttpServletRequest request) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.查询用户所有反馈
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        List<Feedback> feedbacks = feedbackMapper.selectList(wrapper);
        //3.提取所有餐厅ID，批量查询餐厅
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
        //4.组装结果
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