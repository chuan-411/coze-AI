package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FavoriteServiceImpl implements FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Override
    @Transactional
    public boolean addFavorite(Long userId, Long restaurantId) {
        if (isFavorited(userId, restaurantId)) {
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setRestaurantId(restaurantId);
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
        return favoriteMapper.countByUserAndRestaurant(userId, restaurantId) > 0;
    }

    @Override
    public Page<Restaurant> getUserFavorites(Long userId, int pageNum, int pageSize) {
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        int total = favoriteMapper.countByUserId(userId);
        page.setTotal(total);
        if (total == 0) {
            return page;
        }
        int offset = (pageNum - 1) * pageSize;
        List<Restaurant> records = favoriteMapper.selectFavoriteRestaurants(userId, offset, pageSize);
        page.setRecords(records);
        return page;
    }

    public int getUserFavoriteCount(Long userId) {
        return favoriteMapper.countByUserId(userId);
    }

    public List<Long> getUserFavoriteRestaurantIds(Long userId) {
        return favoriteMapper.selectFavoriteRestaurantIds(userId);
    }
}