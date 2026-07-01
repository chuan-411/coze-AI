package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Order;
import java.math.BigDecimal;
import java.util.List;

public interface OrderService {
    List<Order> listAll();
    Order findById(Long id);
    void updateStatus(Long id, Integer status);
    void delete(Long id);
    long count();
    Order create(Long userId, Long restaurantId, BigDecimal totalAmount);
    List<Order> findByUserId(Long userId);
    List<Order> findByRestaurantId(Long restaurantId);
}