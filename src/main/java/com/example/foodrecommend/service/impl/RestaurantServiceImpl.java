package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.RestaurantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RestaurantServiceImpl implements RestaurantService {

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    public Restaurant findById(Long id) {
        return restaurantMapper.selectById(id);
    }

    @Override
    public List<Restaurant> findByUserId(Long userId) {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Restaurant::getUserId, userId);
        return restaurantMapper.selectList(wrapper);  // ✅ 返回列表
    }

    @Override
    public void create(Restaurant restaurant) {
        restaurantMapper.insert(restaurant);
    }

    @Override
    public void update(Restaurant restaurant) {
        restaurantMapper.updateById(restaurant);
    }

    @Override
    public void delete(Long id) {
        restaurantMapper.deleteById(id);
    }

    @Override
    public List<Restaurant> listAll() {
        return restaurantMapper.selectList(null);
    }
    @Override
    public long count() {
        return restaurantMapper.selectCount(null);
    }
}