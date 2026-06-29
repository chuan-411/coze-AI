package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/owner")
@RequireRole({"boss"})
public class OwnerController {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private FeedbackMapper feedbackMapper;

    // ✅ 获取当前商家的所有店铺（列表）
    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> getMyRestaurants(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        return ApiResult.success(restaurants);
    }

    // ✅ 获取单个店铺详情
    @GetMapping("/restaurant/{id}")
    public ApiResult<Restaurant> getRestaurantById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权查看此店铺");
        }
        return ApiResult.success(restaurant);
    }

    // ✅ 创建店铺
    @PostMapping("/restaurant")
    public ApiResult<String> createRestaurant(
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        restaurant.setUserId(userId);
        restaurantService.create(restaurant);
        return ApiResult.success("店铺创建成功");
    }

    // ✅ 更新店铺
    @PutMapping("/restaurant/{id}")
    public ApiResult<String> updateRestaurant(
            @PathVariable Long id,
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!exist.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        restaurant.setId(id);
        restaurant.setUserId(userId);
        restaurantService.update(restaurant);
        return ApiResult.success("店铺更新成功");
    }

    // ✅ 删除店铺
    @DeleteMapping("/restaurant/{id}")
    public ApiResult<String> deleteRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权删除此店铺");
        }
        restaurantService.delete(id);
        return ApiResult.success("店铺删除成功");
    }

    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return jwtUtils.getUserIdFromToken(token);
    }

    @GetMapping("/unbound")
    public ApiResult<List<Restaurant>> getUnboundRestaurants(HttpServletRequest request) {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.isNull("user_id");
        wrapper.orderByDesc("create_time");
        return ApiResult.success(restaurantMapper.selectList(wrapper));
    }

    @PostMapping("/bind/{restaurantId}")
    public ApiResult<String> bindRestaurant(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (restaurant.getUserId() != null) {
            return ApiResult.error("该店铺已被绑定");
        }
        restaurant.setUserId(userId);
        restaurantMapper.updateById(restaurant);
        return ApiResult.success("绑定成功");
    }

    @GetMapping("/feedbacks")
    public ApiResult<List<Map<String, Object>>> getMyFeedbacks(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return ApiResult.success(List.of());
        }
        List<Long> restaurantIds = restaurants.stream()
                .map(Restaurant::getId)
                .collect(Collectors.toList());
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.in("restaurant_id", restaurantIds);
        wrapper.orderByDesc("create_time");
        List<Feedback> feedbacks = feedbackMapper.selectList(wrapper);
        Map<Long, String> restaurantNameMap = restaurants.stream()
                .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));
        List<Map<String, Object>> result = feedbacks.stream().map(f -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", f.getId());
            map.put("userId", f.getUserId());
            map.put("userName", f.getUserName());
            map.put("restaurantId", f.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(f.getRestaurantId()));
            map.put("content", f.getContent());
            map.put("rating", f.getRating());
            map.put("reply", f.getReply());
            map.put("createTime", f.getCreateTime());
            map.put("replyTime", f.getReplyTime());
            return map;
        }).collect(Collectors.toList());
        return ApiResult.success(result);
    }

    @PutMapping("/feedback/{id}/reply")
    public ApiResult<String> replyFeedback(@PathVariable Long id, @RequestParam String reply, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Feedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            return ApiResult.error("反馈不存在");
        }
        Restaurant restaurant = restaurantMapper.selectById(feedback.getRestaurantId());
        if (restaurant == null || !userId.equals(restaurant.getUserId())) {
            return ApiResult.error("无权回复此反馈");
        }
        feedback.setReply(reply);
        feedback.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
        return ApiResult.success("回复成功");
    }
}