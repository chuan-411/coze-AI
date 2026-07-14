package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Restaurant;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 餐厅服务接口
 *
 * 定义了餐厅相关的业务操作，包括餐厅的增删改查、按商户查询、以及餐厅维度的
 * 统计和筛选功能（如获取所有城市列表、所有菜系列表）。
 */
public interface RestaurantService {

    Restaurant findById(Long id);

    List<Restaurant> findByUserId(Long userId);

    void create(Restaurant restaurant);

    void update(Restaurant restaurant);

    void delete(Long id);

    List<Restaurant> listAll();

    long count();

    List<String> getAllCities();

    List<String> getAllCuisines();

    /**
     * 分页查询餐厅列表，支持多条件组合筛选
     *
     * @param pageNum 页码（从1开始）
     * @param pageSize 每页数量
     * @param cities 城市列表（可选）
     * @param cuisines 菜系列表（可选）
     * @param keyword 关键词（可选，匹配名称、地址、简介）
     * @param minPrice 最低人均价格（可选）
     * @param maxPrice 最高人均价格（可选）
     * @return 分页结果
     */
    Page<Restaurant> pageQuery(Integer pageNum, Integer pageSize, List<String> cities,
                                List<String> cuisines, String keyword,
                                BigDecimal minPrice, BigDecimal maxPrice);

    /**
     * 获取新品上线数据（最新添加的餐厅）
     *
     * @param limit 返回数量限制
     * @return 新品餐厅列表
     */
    List<Map<String, Object>> getNewDishes(int limit);

    /**
     * 获取排行榜数据
     *
     * @param type 排行榜类型：sales（销量榜）或 rating（好评榜）
     * @param limit 返回数量限制
     * @return 排行榜列表
     */
    List<Map<String, Object>> getRankings(String type, int limit);

    /**
     * 获取销量TOP5餐厅
     *
     * @return 销量前五的餐厅列表
     */
    List<Map<String, Object>> getSalesTop5();

    /**
     * 获取收藏量TOP5餐厅
     *
     * @return 收藏前五的餐厅列表
     */
    List<Map<String, Object>> getFavoritesTop5();

    /**
     * 获取季节美食趋势数据
     *
     * @return 趋势数据（包含月份、菜系、数据值）
     */
    Map<String, Object> getSeasonalTrend();

    /**
     * 获取附近餐厅地图坐标数据
     *
     * @param city 城市（可选）
     * @return 餐厅坐标列表
     */
    List<Map<String, Object>> getNearbyMap(String city);

    /**
     * 获取筛选选项（城市和菜系）
     *
     * @return 筛选选项映射
     */
    Map<String, List<String>> getFilterOptions();

    /**
     * 快捷推荐餐厅列表
     *
     * @param cities 城市列表（可选）
     * @param cuisines 菜系列表（可选）
     * @param taste 口味关键词（可选）
     * @param minPrice 最低价格（可选）
     * @param maxPrice 最高价格（可选）
     * @param limit 返回数量限制
     * @return 推荐餐厅列表
     */
    List<Map<String, Object>> quickRecommend(List<String> cities, List<String> cuisines,
                                              String taste, BigDecimal minPrice,
                                              BigDecimal maxPrice, int limit);
}