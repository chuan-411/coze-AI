package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Restaurant;

import java.util.List;

public interface RestaurantService {
    Restaurant findById(Long id);
    List<Restaurant> findByUserId(Long userId);  // ✅ 返回列表
    void create(Restaurant restaurant);
    void update(Restaurant restaurant);
    void delete(Long id);
    List<Restaurant> listAll();
    long count();  // 统计餐厅总数
    List<String> getAllCities();
    List<String> getAllCuisines();
}