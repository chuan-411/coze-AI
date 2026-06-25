package com.example.foodrecommend.controller;

import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    /**
     * 获取当前用户ID（从请求属性中获取，由 JwtAuthenticationFilter 设置）
     */
    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        return (Long) userId;
    }

    /**
     * 添加收藏
     */
    @PostMapping("/{restaurantId}")
    public ApiResult<?> addFavorite(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserId(request);
        boolean result = favoriteService.addFavorite(userId, restaurantId);
        if (result) {
            return ApiResult.success("收藏成功", null);
        } else {
            return ApiResult.error("已收藏或收藏失败");
        }
    }

    /**
     * 取消收藏
     */
    @DeleteMapping("/{restaurantId}")
    public ApiResult<?> removeFavorite(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserId(request);
        boolean result = favoriteService.removeFavorite(userId, restaurantId);
        if (result) {
            return ApiResult.success("已取消收藏", null);
        } else {
            return ApiResult.error("取消收藏失败");
        }
    }

    /**
     * 检查是否已收藏
     */
    @GetMapping("/check/{restaurantId}")
    public ApiResult<?> checkFavorite(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserId(request);
        boolean favorited = favoriteService.isFavorited(userId, restaurantId);
        return ApiResult.success(favorited);
    }

    /**
     * 获取我的收藏列表
     */
    @GetMapping("/list")
    public ApiResult<?> getFavorites(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(favoriteService.getUserFavorites(userId, pageNum, pageSize));
    }
}