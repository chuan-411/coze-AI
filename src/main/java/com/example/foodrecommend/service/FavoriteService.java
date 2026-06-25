package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;

public interface FavoriteService {

    /**
     * 添加收藏
     */
    boolean addFavorite(Long userId, Long restaurantId);

    /**
     * 取消收藏
     */
    boolean removeFavorite(Long userId, Long restaurantId);

    /**
     * 检查是否已收藏
     */
    boolean isFavorited(Long userId, Long restaurantId);

    /**
     * 获取用户的收藏列表（分页）
     */
    Page<Restaurant> getUserFavorites(Long userId, int pageNum, int pageSize);
}