package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.FavoriteService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
public class FavoriteController extends BaseController {

    @Autowired
    private FavoriteService favoriteService;

    /**
     * 添加收藏
     */
    @PostMapping("/{restaurantId}")
    public ApiResult<Void> addFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean result = favoriteService.addFavorite(userId, restaurantId);
        return result ? ApiResult.success("收藏成功", null) : ApiResult.error("已收藏或收藏失败");
    }

    /**
     * 取消收藏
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
        return result ? ApiResult.success("已取消收藏", null) : ApiResult.error("取消收藏失败");
    }

    /**
     * 检查当前用户是否已收藏指定餐厅
     */
    @GetMapping("/check/{restaurantId}")
    public ApiResult<Boolean> checkFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(favoriteService.isFavorited(userId, restaurantId));
    }

    /**
     * 分页获取当前用户收藏的餐厅列表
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
        return ApiResult.success(favoriteService.getUserFavorites(userId, pageNum, pageSize));
    }

    /**
     * 获取当前用户收藏数量
     */
    @GetMapping("/count")
    public ApiResult<Integer> getFavoriteCount(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(favoriteService.getUserFavoriteCount(userId));
    }

    /**
     * 批量检查收藏状态
     */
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
        return ApiResult.success(restaurantIds.stream()
                .filter(favoritedIds::contains)
                .collect(java.util.stream.Collectors.toList()));
    }
}