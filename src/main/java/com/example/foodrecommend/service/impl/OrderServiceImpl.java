package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
/**
 * 订单服务实现类
 *
 * 实现了 OrderService 接口中定义的所有订单管理功能，包括：
 * - 查询所有订单
 * - 根据ID查询订单详情
 * - 更新订单状态（包含更新时间刷新）
 * - 删除订单（物理删除）
 * - 统计订单总数
 * - 创建订单（生成订单号、设置初始状态）
 * - 根据用户ID查询订单（按创建时间倒序）
 * - 根据餐厅ID查询订单（按创建时间倒序）
 */
@Service
public class OrderServiceImpl implements OrderService {
    // ======================== 依赖注入 ========================

    /**
     * 订单数据访问对象（MyBatis-Plus Mapper）
     * 提供订单表的 CRUD 操作
     */
    @Autowired
    private OrderMapper orderMapper;
    // ======================== 业务方法实现 ========================

    /**
     * 获取所有订单列表（不分页，全部订单）
     *
     * @return 所有订单列表，若无则返回空列表
     */
    @Override
    public List<Order> listAll() {
        return orderMapper.selectList(null);
    }
    /**
     * 根据ID查询订单详情
     *
     * @param id 订单ID
     * @return 订单对象，若不存在则返回 null
     */
    @Override
    public Order findById(Long id) {
        return orderMapper.selectById(id);
    }
    /**
     * 更新订单状态
     *
     * @param id     订单ID
     * @param status 新状态码（约定：0-待支付，1-已支付，2-已完成，3-已取消）
     */
    @Override
    public void updateStatus(Long id, Integer status) {
        Order order = orderMapper.selectById(id);
        if (order != null) {
            order.setStatus(status);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }
    }
    /**
     * 删除订单（物理删除）
     *
     * @param id 订单ID
     */
    @Override
    public void delete(Long id) {
        orderMapper.deleteById(id);
    }
    /**
     * 统计订单总数
     *
     * @return 订单总数
     */
    @Override
    public long count() {
        return orderMapper.selectCount(null);
    }
    /**
     * 创建新订单
     *
     * @param userId       下单用户ID
     * @param restaurantId 目标餐厅ID
     * @param totalAmount  订单总金额
     * @return 创建成功的订单对象
     */
    @Override
    public Order create(Long userId, Long restaurantId, BigDecimal totalAmount) {
        Order order = new Order();
        order.setOrderNo("ORD" + System.currentTimeMillis() + (int)(Math.random() * 1000));
        order.setUserId(userId);
        order.setRestaurantId(restaurantId);
        order.setTotalAmount(totalAmount);
        order.setStatus(1);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(order);
        return order;
    }
    /**
     * 根据用户ID查询该用户的所有订单（按创建时间倒序）
     *
     * @param userId 用户ID
     * @return 用户的所有订单列表，若无则返回空列表
     */
    @Override
    public List<Order> findByUserId(Long userId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        wrapper.orderByDesc(Order::getCreateTime);
        return orderMapper.selectList(wrapper);
    }
    /**
     * 根据餐厅ID查询该餐厅的所有订单（按创建时间倒序）
     *
     * @param restaurantId 餐厅ID
     * @return 该餐厅的所有订单列表，若无则返回空列表
     */
    @Override
    public List<Order> findByRestaurantId(Long restaurantId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getRestaurantId, restaurantId);
        wrapper.orderByDesc(Order::getCreateTime);
        return orderMapper.selectList(wrapper);
    }
}