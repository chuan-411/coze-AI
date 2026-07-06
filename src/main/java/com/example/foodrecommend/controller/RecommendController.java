package com.example.foodrecommend.controller;

import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RecommendService;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 推荐控制器
 * 
 * 提供多种推荐算法的API接口，包括：
 * 1. 基于用户的协同过滤推荐（UserCF）
 * 2. 基于物品的协同过滤推荐（ItemCF）
 * 3. 用户画像推荐
 * 4. 混合推荐
 * 5. 热门推荐
 * 6. 相似餐厅推荐
 * 7. 获取用户画像
 */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    /**
     * 推荐服务
     */
    @Autowired
    private RecommendService recommendService;

    /**
     * JWT工具类
     */
    @Autowired
    private JwtUtils jwtUtils;

    /**
     * 获取用户画像
     * 
     * 返回用户的偏好特征信息，包括：
     * - 基本信息：偏好城市、偏好菜系
     * - 行为数据：收藏的餐厅、下单的餐厅、评论的餐厅
     * - 偏好特征：菜系偏好权重、城市偏好权重、价格区间偏好、口味关键词
     * 
     * @param request HTTP请求对象
     * @return 用户画像数据
     */
    @GetMapping("/profile")
    public ApiResult<Map<String, Object>> getUserProfile(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        
        try {
            Map<String, Object> profile = recommendService.getUserProfile(userId);
            return ApiResult.success(profile);
        } catch (Exception e) {
            return ApiResult.error("获取用户画像失败：" + e.getMessage());
        }
    }

    /**
     * 基于用户的协同过滤推荐
     * 
     * 推荐逻辑：找到与当前用户口味相似的其他用户，推荐这些相似用户喜欢的餐厅
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return 推荐的餐厅列表
     */
    @GetMapping("/user-cf")
    public ApiResult<List<Restaurant>> recommendByUserCF(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.success(recommendService.getHotRecommendations(limit));
        }
        
        try {
            List<Restaurant> recommendations = recommendService.recommendByUserCF(userId, limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("推荐失败：" + e.getMessage());
        }
    }

    /**
     * 基于物品的协同过滤推荐
     * 
     * 推荐逻辑：根据用户喜欢的餐厅，推荐与这些餐厅相似的其他餐厅
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return 推荐的餐厅列表
     */
    @GetMapping("/item-cf")
    public ApiResult<List<Restaurant>> recommendByItemCF(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.success(recommendService.getHotRecommendations(limit));
        }
        
        try {
            List<Restaurant> recommendations = recommendService.recommendByItemCF(userId, limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("推荐失败：" + e.getMessage());
        }
    }

    /**
     * 基于用户画像的推荐
     * 
     * 推荐逻辑：根据用户的偏好信息（城市、菜系、价格、口味等）进行个性化推荐
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return 推荐的餐厅列表
     */
    @GetMapping("/profile-based")
    public ApiResult<List<Restaurant>> recommendByProfile(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.success(recommendService.getHotRecommendations(limit));
        }
        
        try {
            List<Restaurant> recommendations = recommendService.recommendByProfile(userId, limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("推荐失败：" + e.getMessage());
        }
    }

    /**
     * 混合推荐（综合多种算法）
     * 
     * 推荐逻辑：将UserCF、ItemCF、用户画像推荐的结果进行融合
     * 权重分配：UserCF(40%) + ItemCF(30%) + 画像推荐(30%)
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return 推荐的餐厅列表
     */
    @GetMapping("/hybrid")
    public ApiResult<List<Restaurant>> hybridRecommend(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.success(recommendService.getHotRecommendations(limit));
        }
        
        try {
            List<Restaurant> recommendations = recommendService.hybridRecommend(userId, limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("推荐失败：" + e.getMessage());
        }
    }

    /**
     * 获取热门推荐
     * 
     * 推荐逻辑：基于餐厅的评分、销量、收藏量等综合指标推荐热门餐厅
     * 适合未登录用户使用
     * 
     * @param limit 推荐数量（默认10）
     * @return 热门餐厅列表
     */
    @GetMapping("/hot")
    public ApiResult<List<Restaurant>> getHotRecommendations(
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Restaurant> recommendations = recommendService.getHotRecommendations(limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("获取热门推荐失败：" + e.getMessage());
        }
    }

    /**
     * 获取相似餐厅推荐
     * 
     * 根据给定餐厅ID，推荐与其相似的餐厅
     * 基于餐厅的属性（菜系、城市、价格、评分等）计算相似度
     * 
     * @param restaurantId 餐厅ID
     * @param limit 推荐数量（默认10）
     * @return 相似餐厅列表
     */
    @GetMapping("/similar")
    public ApiResult<List<Restaurant>> getSimilarRestaurants(
            @RequestParam Long restaurantId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Restaurant> recommendations = recommendService.getSimilarRestaurants(restaurantId, limit);
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("获取相似餐厅失败：" + e.getMessage());
        }
    }

    /**
     * 获取首页推荐
     * 
     * 根据用户登录状态返回不同的推荐结果：
     * - 已登录：返回混合推荐结果
     * - 未登录：返回热门推荐结果
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return 推荐的餐厅列表
     */
    @GetMapping("/home")
    public ApiResult<List<Restaurant>> getHomeRecommendations(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserId(request);
        
        try {
            List<Restaurant> recommendations;
            if (userId != null) {
                recommendations = recommendService.hybridRecommend(userId, limit);
            } else {
                recommendations = recommendService.getHotRecommendations(limit);
            }
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.error("获取推荐失败：" + e.getMessage());
        }
    }

    /**
     * 从请求中获取用户ID
     * 
     * 通过解析JWT Token获取用户ID，如果Token无效或不存在则返回null
     * 
     * @param request HTTP请求对象
     * @return 用户ID，如果未登录则返回null
     */
    private Long getUserId(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            try {
                return jwtUtils.getUserIdFromToken(token);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
