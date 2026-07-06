package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Restaurant;

import java.util.List;
import java.util.Map;

/**
 * 推荐服务接口
 * 
 * 提供基于多种算法的餐厅推荐功能：
 * 1. 基于用户的协同过滤推荐（UserCF）
 * 2. 基于物品的协同过滤推荐（ItemCF）
 * 3. 用户画像推荐
 * 4. 混合推荐（综合多种算法）
 */
public interface RecommendService {

    /**
     * 获取用户画像数据
     * 
     * @param userId 用户ID
     * @return 用户画像Map，包含偏好城市、偏好菜系、价格区间、口味偏好等
     */
    Map<String, Object> getUserProfile(Long userId);

    /**
     * 基于用户的协同过滤推荐（UserCF）
     * 
     * 核心思想：找到与当前用户口味相似的其他用户，推荐这些相似用户喜欢的餐厅
     * 
     * @param userId 用户ID
     * @param limit 推荐数量
     * @return 推荐的餐厅列表
     */
    List<Restaurant> recommendByUserCF(Long userId, int limit);

    /**
     * 基于物品的协同过滤推荐（ItemCF）
     * 
     * 核心思想：根据用户喜欢的餐厅，推荐与这些餐厅相似的其他餐厅
     * 
     * @param userId 用户ID
     * @param limit 推荐数量
     * @return 推荐的餐厅列表
     */
    List<Restaurant> recommendByItemCF(Long userId, int limit);

    /**
     * 基于用户画像的推荐
     * 
     * 根据用户的偏好信息（城市、菜系、价格、口味等）进行个性化推荐
     * 
     * @param userId 用户ID
     * @param limit 推荐数量
     * @return 推荐的餐厅列表
     */
    List<Restaurant> recommendByProfile(Long userId, int limit);

    /**
     * 混合推荐（综合多种算法）
     * 
     * 将UserCF、ItemCF、用户画像推荐的结果进行融合，生成最终推荐列表
     * 
     * @param userId 用户ID
     * @param limit 推荐数量
     * @return 推荐的餐厅列表
     */
    List<Restaurant> hybridRecommend(Long userId, int limit);

    /**
     * 获取热门推荐（未登录用户使用）
     * 
     * 基于餐厅的评分、销量、收藏量等综合指标推荐热门餐厅
     * 
     * @param limit 推荐数量
     * @return 热门餐厅列表
     */
    List<Restaurant> getHotRecommendations(int limit);

    /**
     * 获取相似餐厅推荐
     * 
     * 根据给定餐厅ID，推荐与其相似的餐厅
     * 
     * @param restaurantId 餐厅ID
     * @param limit 推荐数量
     * @return 相似餐厅列表
     */
    List<Restaurant> getSimilarRestaurants(Long restaurantId, int limit);
}
