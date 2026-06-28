package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.RestaurantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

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
        // 方法1：使用 updateById（默认行为，字段为 null 不更新）
        // restaurantMapper.updateById(restaurant);

        // 方法2：使用 LambdaUpdateWrapper 强制更新所有字段
        LambdaUpdateWrapper<Restaurant> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Restaurant::getId, restaurant.getId())
                .set(Restaurant::getName, restaurant.getName())
                .set(Restaurant::getAddress, restaurant.getAddress())
                .set(Restaurant::getCity, restaurant.getCity())
                .set(Restaurant::getCuisine, restaurant.getCuisine())   // ✅ 强制更新菜系
                .set(Restaurant::getAvgPrice, restaurant.getAvgPrice())
                .set(Restaurant::getRating, restaurant.getRating())
                .set(Restaurant::getImageUrl, restaurant.getImageUrl())
                .set(Restaurant::getDescription, restaurant.getDescription())
                .set(Restaurant::getUserId, restaurant.getUserId());
        restaurantMapper.update(null, wrapper);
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
    @Override
    public List<String> getAllCities() {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Restaurant::getCity).groupBy(Restaurant::getCity);
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return list.stream().map(Restaurant::getCity).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public List<String> getAllCuisines() {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Restaurant::getCuisine).groupBy(Restaurant::getCuisine).isNotNull(Restaurant::getCuisine);
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return list.stream().map(Restaurant::getCuisine).filter(Objects::nonNull).collect(Collectors.toList());
    }
}