package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FavoriteServiceImpl implements FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    @Transactional
    public boolean addFavorite(Long userId, Long restaurantId) {
        // 检查是否已收藏
        if (isFavorited(userId, restaurantId)) {
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setRestaurantId(restaurantId);
        // ✅ 关键：手动设置创建时间
        favorite.setCreateTime(LocalDateTime.now());
        return favoriteMapper.insert(favorite) > 0;
    }

    @Override
    @Transactional
    public boolean removeFavorite(Long userId, Long restaurantId) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("restaurant_id", restaurantId);
        return favoriteMapper.delete(wrapper) > 0;
    }

    @Override
    public boolean isFavorited(Long userId, Long restaurantId) {
        if (userId == null || restaurantId == null) {
            return false;
        }
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("restaurant_id", restaurantId);
        return favoriteMapper.selectCount(wrapper) > 0;
    }

    @Override
    public Page<Restaurant> getUserFavorites(Long userId, int pageNum, int pageSize) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).orderByDesc("create_time");
        List<Favorite> favorites = favoriteMapper.selectList(wrapper);
        List<Long> restaurantIds = favorites.stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());

        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        if (restaurantIds.isEmpty()) {
            return page;
        }
        QueryWrapper<Restaurant> restaurantWrapper = new QueryWrapper<>();
        restaurantWrapper.in("id", restaurantIds);
        return restaurantMapper.selectPage(page, restaurantWrapper);
    }
}