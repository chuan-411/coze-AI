package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.ReviewService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @PostMapping
    public ApiResult<String> addReview(
            @Parameter(description = "餐厅ID", example = "1") @RequestParam Long restaurantId,
            @Parameter(description = "评分（1-5）", example = "4") @RequestParam Integer rating,
            @Parameter(description = "评论内容", example = "味道很好") @RequestParam(required = false) String comment,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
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

    @DeleteMapping("/{reviewId}")
    public ApiResult<String> deleteReview(
            @Parameter(description = "评论ID", example = "1") @PathVariable Long reviewId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean result = reviewService.deleteReview(userId, reviewId);
        if (result) {
            return ApiResult.success("删除成功", null);
        } else {
            return ApiResult.error("删除失败或无权删除");
        }
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<List<Review>> getReviews(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId) {
        return ApiResult.success(reviewService.getReviewsByRestaurant(restaurantId));
    }

    @GetMapping("/restaurant/{restaurantId}/avg")
    public ApiResult<Map<String,Object>> getAvgRating(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId) {
        Double avg = reviewService.getAvgRating(restaurantId);
        Map<String, Object> result = new HashMap<>();
        result.put("restaurantId", restaurantId);
        result.put("avgRating", avg != null ? Math.round(avg * 10) / 10.0 : 0.0);
        result.put("count", avg != null ? 1 : 0);
        return ApiResult.success(result);
    }
}