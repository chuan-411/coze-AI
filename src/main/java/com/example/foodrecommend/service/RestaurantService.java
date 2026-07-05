package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Restaurant;

import java.util.List;
/**
 * 餐厅服务接口
 *
 * 定义了餐厅相关的业务操作，包括餐厅的增删改查、按商户查询、以及餐厅维度的
 * 统计和筛选功能（如获取所有城市列表、所有菜系列表）。
 */
public interface RestaurantService {
    /**
     * 根据ID查询餐厅
     *
     * @param id 餐厅ID
     * @return 餐厅对象，若不存在则返回 null
     */
    Restaurant findById(Long id);
    /**
     * 根据商户（用户）ID 查询其拥有的所有餐厅列表
     *
     * @param userId 商户用户ID（通常为拥有 "boss" 角色的用户）
     * @return 餐厅列表，若无则返回空列表
     */
    List<Restaurant> findByUserId(Long userId);
    /**
     * 创建新餐厅
     *
     * @param restaurant 餐厅实体（ID 应为 null，由数据库自动生成）
     * @throws RuntimeException 若校验失败或数据库操作异常
     */
    void create(Restaurant restaurant);
    /**
     * 更新餐厅信息
     *
     * @param restaurant 包含新数据的餐厅对象（必须包含 ID）
     * @throws RuntimeException 若餐厅不存在或数据校验失败
     */
    void update(Restaurant restaurant);
    /**
     * 删除餐厅（物理删除）
     *
     * @param id 餐厅ID
     * @throws RuntimeException 若餐厅不存在或无法删除（有关联数据）
     */
    void delete(Long id);
    /**
     * 获取所有餐厅列表（不分页）
     *
     * @return 所有餐厅列表，若无则返回空列表
     */
    List<Restaurant> listAll();
    /**
     * 统计餐厅总数
     *
     * @return 餐厅总数
     */
    long count();  // 统计餐厅总数
    /**
     * 获取系统中所有不重复的城市列表
     *
     * @return 城市名称列表（去重、排序），若无数据则返回空列表
     */
    List<String> getAllCities();
    /**
     * 获取系统中所有不重复的菜系列表
     *
     * @return 菜系名称列表（去重、排序），若无数据则返回空列表
     */
    List<String> getAllCuisines();
}