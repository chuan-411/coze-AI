package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.FavoriteService;
import java.util.List;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 收藏控制器
 * 
 * ==================== 核心功能 ====================
 * 1. 添加收藏
 * 2. 取消收藏
 * 3. 检查是否已收藏
 * 4. 获取收藏列表（分页）
 * 5. 获取收藏数量
 * 6. 批量检查收藏状态
 * 
 * ==================== 权限要求 ====================
 * 所有接口均需用户登录，支持 user、manager、boss 三种角色访问。
 * 用户只能访问自己的收藏数据，业务层已实现数据隔离。
 */
@RestController
@RequestMapping("/api/favorites")
@RequireRole({"user", "manager", "boss"})
public class FavoriteController {
    /**
     * 收藏业务服务层
     */
    @Autowired
    private FavoriteService favoriteService;
    //私有辅助方法，获取当前登录的用户ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //接口1：添加收藏

    /**
     *
     * @param restaurantId 餐厅 ID（路径变量）
     * @param request HTTP 请求，用于获取当前用户 ID
     * @return ApiResult<Void> 操作结果（成功或失败消息）
     */
    @PostMapping("/{restaurantId}")
    public ApiResult<Void> addFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        //1.获取用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.执行收藏操作
        boolean result = favoriteService.addFavorite(userId, restaurantId);
        //3.根据结果返回响应
        if (result) {
            return ApiResult.success("收藏成功", null);
        } else {
            return ApiResult.error("已收藏或收藏失败");
        }
    }
    //接口2：取消收藏

    /**
     *
     * @param restaurantId 餐厅ID
     * @param request HTTP请求
     * @return ApiResult<Void> 操作结果
     */
    @DeleteMapping("/{restaurantId}")
    public ApiResult<Void> removeFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean result = favoriteService.removeFavorite(userId, restaurantId);
        if (result) {
            return ApiResult.success("已取消收藏", null);
        } else {
            return ApiResult.error("取消收藏失败");
        }
    }
    //接口3：检查当前用户是否已收藏指定餐厅

    /**
     *
     * @param restaurantId 餐厅ID
     * @param request HTTP请求
     * @return ApiResult<Boolean> 收藏状态
     */
    @GetMapping("/check/{restaurantId}")
    public ApiResult<Boolean> checkFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean favorited = favoriteService.isFavorited(userId, restaurantId);
        return ApiResult.success(favorited);
    }
    //接口4：分页获取当前用户收藏的餐厅列表

    /**
     *
     * @param pageNum 当前页面
     * @param pageSize 每页记录数
     * @param request HTTP请求
     * @return ApiResult<Page<Restaurant>> 分页数据
     */
    @GetMapping("/list")
    public ApiResult<Page<Restaurant>> getFavorites(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Page<Restaurant> data = favoriteService.getUserFavorites(userId, pageNum, pageSize);
        return ApiResult.success(data);
    }

    //接口5：获取当前用户收藏数量

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<Integer> 收藏数量
     */
    @GetMapping("/count")
    public ApiResult<Integer> getFavoriteCount(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        int count = favoriteService.getUserFavoriteCount(userId);
        return ApiResult.success(count);
    }

    @GetMapping("/batch-check")
    public ApiResult<List<Long>> batchCheckFavorites(
            @Parameter(description = "餐厅ID列表", example = "[1,2,3]") @RequestParam List<Long> restaurantIds,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Long> favoritedIds = favoriteService.getUserFavoriteRestaurantIds(userId);
        if (restaurantIds == null || restaurantIds.isEmpty()) {
            return ApiResult.success(favoritedIds);
        }
        List<Long> result = restaurantIds.stream()
                .filter(favoritedIds::contains)
                .collect(java.util.stream.Collectors.toList());
        return ApiResult.success(result);
    }
}