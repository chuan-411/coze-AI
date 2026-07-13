package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.ReviewService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论控制器
 * 提供餐厅评论的增、删、查及平均评分统计等 RESTful API。
 * 添加和删除评论需要用户登录，查询评论和平均分可匿名访问。
 * 
 * ==================== 权限要求 ====================
 * - 添加评论、删除评论：需要 user、manager、boss 角色
 * - 查询餐厅评论、获取平均分：允许匿名访问（公共接口）
 */
@RestController
@RequestMapping("/api/reviews")
@RequireRole({"user", "manager", "boss"})
public class ReviewController {
    /**
     * 评论业务服务层
     */
    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;
    //提取用户ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //接口1；添加评论

    /**
     *
     * @param restaurantId 餐厅ID
     * @param rating 评分
     * @param comment 评论内容
     * @param request HTTP请求
     * @return ApiResult<String> 操作结果消息
     */
    @PostMapping
    public ApiResult<String> addReview(
            @Parameter(description = "餐厅ID", example = "1") @RequestParam Long restaurantId,
            @Parameter(description = "评分（1-5）", example = "4") @RequestParam Integer rating,
            @Parameter(description = "评论内容", example = "味道很好") @RequestParam(required = false) String comment,
            HttpServletRequest request) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.校验评分范围
        if (rating < 1 || rating > 5) {
            return ApiResult.error("评分必须在1-5之间");
        }
        //3.执行业务
        boolean result = reviewService.addReview(userId, restaurantId, rating, comment);
        //4.返回结果
        if (result) {
            return ApiResult.success("评论成功", null);
        } else {
            return ApiResult.error("评论失败");
        }
    }
    //接口2：删除评论

    /**
     *
     * @param reviewId 评论ID
     * @param request HTTP请求
     * @return ApiResult<String> 操作结果消息
     */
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
    //接口3：获取指定餐厅的所有评论列表（分页）

    /**
     * 获取指定餐厅的所有评论列表（支持分页）
     * 
     * @param restaurantId 餐厅ID
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Review>> 分页评论列表
     */
    @GetMapping("/restaurant/{restaurantId}")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<Page<Review>> getReviews(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        List<Review> allReviews = reviewMapper.selectByRestaurantId(restaurantId);
        int total = allReviews.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<Review> pageReviews = start < total ? allReviews.subList(start, end) : List.of();
        
        Page<Review> page = new Page<>(pageNum, pageSize);
        page.setRecords(pageReviews);
        page.setTotal(total);
        return ApiResult.success(page);
    }
    //接口4：获取指定餐厅的平均评分及评论总数

    /**
     *
     * @param restaurantId 餐厅ID
     * @return ApiResult<Map<String,Object>> 包含平均分和评论数的 Map
     */
    @GetMapping("/restaurant/{restaurantId}/avg")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<Map<String,Object>> getAvgRating(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId) {
        Double avg = reviewService.getAvgRating(restaurantId);
        Map<String, Object> result = new HashMap<>();
        result.put("restaurantId", restaurantId);
        result.put("avgRating", avg != null ? Math.round(avg * 10) / 10.0 : 0.0);
        result.put("count", avg != null ? 1 : 0);
        return ApiResult.success(result);
    }

    @PutMapping("/{reviewId}/reply")
    @RequireRole({"manager", "boss"})
    public ApiResult<String> replyReview(
            @Parameter(description = "评论ID", example = "1") @PathVariable Long reviewId,
            @Parameter(description = "回复内容", example = "感谢您的评价") @RequestParam String reply,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            return ApiResult.error("评论不存在");
        }
        
        Restaurant restaurant = restaurantMapper.selectById(review.getRestaurantId());
        if (restaurant == null || !restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权回复此评论");
        }
        
        int result = reviewMapper.replyReview(reviewId, reply);
        if (result > 0) {
            return ApiResult.success("回复成功");
        } else {
            return ApiResult.error("回复失败");
        }
    }
}