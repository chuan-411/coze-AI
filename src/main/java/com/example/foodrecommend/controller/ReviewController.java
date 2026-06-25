package com.example.foodrecommend.controller;

import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        return (Long) userId;
    }

    /**
     * 发表评论
     */
    @PostMapping
    public ApiResult<?> addReview(
            @RequestParam Long restaurantId,
            @RequestParam Integer rating,
            @RequestParam(required = false) String comment,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (rating < 1 || rating > 5) {
            return ApiResult.error("评分必须在1-5之间");
        }
        boolean result = reviewService.addReview(userId, restaurantId, rating, comment);
        if (result) {
            return ApiResult.success("评论成功", null);
        } else {
            return ApiResult.error("评论失败");
        }
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{reviewId}")
    public ApiResult<?> deleteReview(@PathVariable Long reviewId, HttpServletRequest request) {
        Long userId = getUserId(request);
        boolean result = reviewService.deleteReview(userId, reviewId);
        if (result) {
            return ApiResult.success("删除成功", null);
        } else {
            return ApiResult.error("删除失败或无权删除");
        }
    }

    /**
     * 获取餐厅评论列表
     */
    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<?> getReviews(@PathVariable Long restaurantId) {
        return ApiResult.success(reviewService.getReviewsByRestaurant(restaurantId));
    }

    /**
     * 获取餐厅平均评分
     */
    @GetMapping("/restaurant/{restaurantId}/avg")
    public ApiResult<?> getAvgRating(@PathVariable Long restaurantId) {
        Double avg = reviewService.getAvgRating(restaurantId);
        Map<String, Object> result = new HashMap<>();
        result.put("restaurantId", restaurantId);
        result.put("avgRating", avg != null ? Math.round(avg * 10) / 10.0 : 0.0);
        result.put("count", avg != null ? 1 : 0);
        return ApiResult.success(result);
    }
}