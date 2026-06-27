package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Order;
import java.util.List;

public interface OrderService {
    List<Order> listAll();
    Order findById(Long id);
    void updateStatus(Long id, Integer status);
    void delete(Long id);
    long count();
}