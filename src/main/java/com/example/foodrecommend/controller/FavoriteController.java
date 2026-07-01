package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.FavoriteService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @PostMapping("/{restaurantId}")
    public ApiResult<Void> addFavorite(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        boolean result = favoriteService.addFavorite(userId, restaurantId);
        if (result) {
            return ApiResult.success("收藏成功", null);
        } else {
            return ApiResult.error("已收藏或收藏失败");
        }
    }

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
}