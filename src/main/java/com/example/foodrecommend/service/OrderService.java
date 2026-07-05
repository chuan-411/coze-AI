package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Order;
import java.math.BigDecimal;
import java.util.List;
/**
 * 订单服务接口
 *
 * 定义订单相关的核心业务操作，包括：
 * - 订单的创建（用户下单）
 * - 订单的查询（根据用户、餐厅、ID、全部）
 * - 订单状态更新（如支付、完成、取消）
 * - 订单删除（管理员功能）
 * - 统计订单总数
 *
 */
public interface OrderService {
    List<Order> listAll();  //获取所有订单列表
    Order findById(Long id);  //根据ID查询订单详情
    void updateStatus(Long id, Integer status);  //更新订单状态
    void delete(Long id);  //删除订单
    long count();  //统计订单总数
    Order create(Long userId, Long restaurantId, BigDecimal totalAmount);  //创建新订单
    List<Order> findByUserId(Long userId);   // 根据用户ID查询该用户的所有订单
    List<Order> findByRestaurantId(Long restaurantId);//根据餐厅ID查询该餐厅的所有订单
}