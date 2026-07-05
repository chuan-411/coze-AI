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
/**
 * 餐厅服务实现类
 *
 * 实现了 RestaurantService 接口中定义的所有餐厅管理功能，包括：
 * - 根据ID查询餐厅
 * - 根据商户（用户）ID查询其名下的餐厅列表
 * - 创建餐厅
 * - 更新餐厅（使用 LambdaUpdateWrapper 强制更新所有字段）
 * - 删除餐厅（物理删除）
 * - 获取所有餐厅列表
 * - 统计餐厅总数
 * - 获取所有不重复的城市列表（使用 GROUP BY）
 * - 获取所有不重复的菜系列表（使用 GROUP BY）
 *
 */
@Service
public class RestaurantServiceImpl implements RestaurantService {
    // ======================== 依赖注入 ========================

    /**
     * 餐厅数据访问对象
     * 提供餐厅表的 CRUD 操作
     */
    @Autowired
    private RestaurantMapper restaurantMapper;
    // ======================== 业务方法实现 ========================

    /**
     * 根据ID查询餐厅
     * @param id 餐厅ID
     * @return 餐厅对象，若不存在则返回 null
     */
    @Override
    public Restaurant findById(Long id) {
        return restaurantMapper.selectById(id);
    }
    /**
     * 根据商户（用户）ID查询其拥有的所有餐厅
     *
     * @param userId 用户ID（通常为拥有 "boss" 角色的用户）
     * @return 餐厅列表，若无则返回空列表
     */
    @Override
    public List<Restaurant> findByUserId(Long userId) {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Restaurant::getUserId, userId);
        return restaurantMapper.selectList(wrapper);  // ✅ 返回列表
    }
    /**
     * 创建新餐厅
     *
     * @param restaurant 餐厅实体（ID 应为 null，由数据库生成）
     */
    @Override
    public void create(Restaurant restaurant) {
        restaurantMapper.insert(restaurant);
    }
    /**
     * 更新餐厅信息（强制更新所有字段）
     *
     * @param restaurant 包含新数据的餐厅对象（必须包含 ID）
     */
    @Override
    public void update(Restaurant restaurant) {
        // 使用 LambdaUpdateWrapper 强制更新所有字段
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
    /**
     * 删除餐厅（物理删除）
     *
     * 调用 Mapper 的 deleteById 方法从数据库彻底移除记录。
     * @param id 餐厅ID
     */
    @Override
    public void delete(Long id) {
        restaurantMapper.deleteById(id);
    }
    /**
     * 获取所有餐厅列表（不分页）
     *
     * @return 所有餐厅列表，若无则返回空列表
     */
    @Override
    public List<Restaurant> listAll() {
        return restaurantMapper.selectList(null);
    }
    /**
     * 统计餐厅总数
     *
     * @return 餐厅总数
     */
    @Override
    public long count() {
        return restaurantMapper.selectCount(null);
    }
    /**
     * 获取系统中所有不重复的城市列表
     *
     * @return 不重复的城市名称列表（已去重，不含 null），按数据库默认顺序排列
     */
    @Override
    public List<String> getAllCities() {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Restaurant::getCity).groupBy(Restaurant::getCity);
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return list.stream().map(Restaurant::getCity).filter(Objects::nonNull).collect(Collectors.toList());
    }
    /**
     * 获取系统中所有不重复的菜系列表
     * @return 不重复的菜系名称列表（已去重，不含 null），按数据库默认顺序排列
     */
    @Override
    public List<String> getAllCuisines() {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(Restaurant::getCuisine).groupBy(Restaurant::getCuisine).isNotNull(Restaurant::getCuisine);
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return list.stream().map(Restaurant::getCuisine).filter(Objects::nonNull).collect(Collectors.toList());
    }
}