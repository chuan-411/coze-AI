package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 订单服务接口
 *
 * 定义订单相关的核心业务操作，包括：
 * - 订单的创建（用户下单）
 * - 订单的查询（根据用户、餐厅、ID、全部）
 * - 订单状态更新（如支付、完成、取消）
 * - 订单删除（管理员功能）
 * - 统计订单总数
 * - 分页查询（带用户名和餐厅名）
 */
public interface OrderService {
    List<Order> listAll();
    Order findById(Long id);
    void updateStatus(Long id, Integer status);
    void delete(Long id);
    long count();
    Order create(Long userId, Long restaurantId, BigDecimal totalAmount);
    List<Order> findByUserId(Long userId);
    List<Order> findByRestaurantId(Long restaurantId);
    Page<Map<String, Object>> listAllWithDetails(Integer pageNum, Integer pageSize);
    Page<Map<String, Object>> getMyOrders(Long userId, Integer pageNum, Integer pageSize);
    List<Map<String, Object>> getRestaurantOrders(Long restaurantId);
    Map<String, Object> getOrderDetail(Long orderId, Long userId);
}