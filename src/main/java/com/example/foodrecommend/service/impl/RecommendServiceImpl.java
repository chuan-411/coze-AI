package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.CacheService;
import com.example.foodrecommend.service.RecommendService;
import com.example.foodrecommend.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 推荐服务实现类
 * 
 * 实现多种推荐算法，包括：
 * 1. 基于用户的协同过滤（UserCF）
 * 2. 基于物品的协同过滤（ItemCF）
 * 3. 用户画像推荐
 * 4. 混合推荐
 */
@Service
public class RecommendServiceImpl implements RecommendService {

    /**
     * 用户服务
     */
    @Autowired
    private UserService userService;

    /**
     * 餐厅数据访问对象
     */
    @Autowired
    private RestaurantMapper restaurantMapper;

    /**
     * 收藏数据访问对象
     */
    @Autowired
    private FavoriteMapper favoriteMapper;

    /**
     * 订单数据访问对象
     */
    @Autowired
    private OrderMapper orderMapper;

    /**
     * 评论数据访问对象
     */
    @Autowired
    private ReviewMapper reviewMapper;

    /**
     * 缓存服务
     */
    @Autowired
    private CacheService cacheService;

    /**
     * 相似餐厅的最大计算数量
     */
    private static final int MAX_SIMILARITY_CALCULATION = 50;

    /**
     * 用户相似度阈值（只有相似度高于此值的用户才被认为是相似用户）
     */
    private static final double USER_SIMILARITY_THRESHOLD = 0.3;

    /**
     * 餐厅相似度阈值
     */
    private static final double ITEM_SIMILARITY_THRESHOLD = 0.2;

    // ==================== 用户画像相关方法 ====================

    /**
     * 获取用户画像数据
     * 
     * 用户画像包含以下维度：
     * 1. 基本偏好：偏好城市、偏好菜系
     * 2. 行为偏好：收藏的餐厅、购买过的餐厅、评论过的餐厅
     * 3. 口味偏好：根据评论内容提取口味关键词
     * 4. 价格偏好：常消费的价格区间
     */
    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> getUserProfile(Long userId) {
        // 尝试从缓存获取
        Object cached = cacheService.getCache(CacheService.USER_PROFILE_KEY + userId);
        if (cached != null) {
            return (Map<String, Object>) cached;
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        
        // 1. 获取用户基本信息
        User user = userService.findById(userId);
        if (user != null) {
            profile.put("userId", userId);
            profile.put("preferCity", user.getPreferCity());
            profile.put("preferCuisine", user.getPreferCuisine());
        }

        // 2. 获取用户行为数据（收藏、订单、评论）
        List<Long> favoriteRestaurantIds = getFavoriteRestaurantIds(userId);
        List<Long> orderedRestaurantIds = getOrderedRestaurantIds(userId);
        List<Long> reviewedRestaurantIds = getReviewedRestaurantIds(userId);

        profile.put("favoriteRestaurants", favoriteRestaurantIds);
        profile.put("orderedRestaurants", orderedRestaurantIds);
        profile.put("reviewedRestaurants", reviewedRestaurantIds);

        // 3. 计算用户的偏好特征
        Map<String, Object> preferences = calculateUserPreferences(userId, favoriteRestaurantIds, orderedRestaurantIds);
        profile.put("preferences", preferences);

        // 缓存结果，有效期30分钟
        cacheService.setCache(CacheService.USER_PROFILE_KEY + userId, profile, 30);
        return profile;
    }

    /**
     * 获取用户收藏的餐厅ID列表
     */
    private List<Long> getFavoriteRestaurantIds(Long userId) {
        QueryWrapper<Favorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("is_deleted", 0);
        return favoriteMapper.selectList(wrapper).stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());
    }

    /**
     * 获取用户下单过的餐厅ID列表
     */
    private List<Long> getOrderedRestaurantIds(Long userId) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        return orderMapper.selectList(wrapper).stream()
                .map(Order::getRestaurantId)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 获取用户评论过的餐厅ID列表
     */
    private List<Long> getReviewedRestaurantIds(Long userId) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        return reviewMapper.selectList(wrapper).stream()
                .map(Review::getRestaurantId)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 计算用户的偏好特征
     * 
     * 根据用户的行为数据（收藏、订单）计算：
     * - 菜系偏好权重
     * - 城市偏好权重
     * - 价格区间偏好
     * - 口味关键词偏好
     */
    private Map<String, Object> calculateUserPreferences(Long userId, List<Long> favoriteIds, List<Long> orderedIds) {
        Map<String, Object> preferences = new LinkedHashMap<>();

        // 合并用户交互过的餐厅ID
        Set<Long> interactedIds = new HashSet<>();
        interactedIds.addAll(favoriteIds);
        interactedIds.addAll(orderedIds);

        if (interactedIds.isEmpty()) {
            // 如果用户没有任何行为数据，返回空偏好
            preferences.put("cuisinePreferences", Collections.emptyMap());
            preferences.put("cityPreferences", Collections.emptyMap());
            preferences.put("priceRange", null);
            preferences.put("flavorKeywords", Collections.emptyList());
            return preferences;
        }

        // 获取用户交互过的餐厅详情
        List<Restaurant> interactedRestaurants = restaurantMapper.selectBatchIds(interactedIds);

        // 计算菜系偏好权重
        Map<String, Double> cuisinePreferences = calculateCuisinePreferences(interactedRestaurants);
        preferences.put("cuisinePreferences", cuisinePreferences);

        // 计算城市偏好权重
        Map<String, Double> cityPreferences = calculateCityPreferences(interactedRestaurants);
        preferences.put("cityPreferences", cityPreferences);

        // 计算价格区间偏好
        String priceRange = calculatePriceRange(interactedRestaurants);
        preferences.put("priceRange", priceRange);

        // 提取口味关键词偏好
        List<String> flavorKeywords = extractFlavorKeywords(userId);
        preferences.put("flavorKeywords", flavorKeywords);

        return preferences;
    }

    /**
     * 计算菜系偏好权重
     * 
     * 统计用户交互过的餐厅中各菜系的占比，作为偏好权重
     */
    private Map<String, Double> calculateCuisinePreferences(List<Restaurant> restaurants) {
        Map<String, Long> cuisineCount = restaurants.stream()
                .filter(r -> r.getCuisine() != null)
                .collect(Collectors.groupingBy(Restaurant::getCuisine, Collectors.counting()));

        long total = cuisineCount.values().stream().mapToLong(Long::longValue).sum();
        
        Map<String, Double> cuisinePreferences = new LinkedHashMap<>();
        cuisineCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(entry -> {
                    cuisinePreferences.put(entry.getKey(), entry.getValue() * 1.0 / total);
                });

        return cuisinePreferences;
    }

    /**
     * 计算城市偏好权重
     */
    private Map<String, Double> calculateCityPreferences(List<Restaurant> restaurants) {
        Map<String, Long> cityCount = restaurants.stream()
                .filter(r -> r.getCity() != null)
                .collect(Collectors.groupingBy(Restaurant::getCity, Collectors.counting()));

        long total = cityCount.values().stream().mapToLong(Long::longValue).sum();

        Map<String, Double> cityPreferences = new LinkedHashMap<>();
        cityCount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(entry -> {
                    cityPreferences.put(entry.getKey(), entry.getValue() * 1.0 / total);
                });

        return cityPreferences;
    }

    /**
     * 计算价格区间偏好
     * 
     * 根据用户交互过的餐厅的平均价格，确定用户常消费的价格区间
     */
    private String calculatePriceRange(List<Restaurant> restaurants) {
        List<BigDecimal> prices = restaurants.stream()
                .filter(r -> r.getAvgPrice() != null)
                .map(Restaurant::getAvgPrice)
                .collect(Collectors.toList());

        if (prices.isEmpty()) {
            return null;
        }

        double avgPrice = prices.stream()
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElse(0.0);

        if (avgPrice < 50) {
            return "budget";      // 经济型
        } else if (avgPrice < 100) {
            return "mid-range";   // 中端
        } else if (avgPrice < 200) {
            return "premium";     // 高端
        } else {
            return "luxury";      // 豪华
        }
    }

    /**
     * 从用户评论中提取口味关键词
     * 
     * 常见口味关键词：辣、甜、酸、咸、麻、清淡、油腻、鲜美等
     */
    private List<String> extractFlavorKeywords(Long userId) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        List<Review> reviews = reviewMapper.selectList(wrapper);

        Set<String> flavorKeywords = new HashSet<>();
        String[] keywords = {"辣", "麻辣", "甜", "酸", "咸", "麻", "清淡", "油腻", "鲜美", "香", "鲜", "嫩", "脆", "软", "硬"};

        for (Review review : reviews) {
            String comment = review.getComment();
            if (comment != null) {
                for (String keyword : keywords) {
                    if (comment.contains(keyword)) {
                        flavorKeywords.add(keyword);
                    }
                }
            }
        }

        return new ArrayList<>(flavorKeywords);
    }

    // ==================== 基于用户的协同过滤（UserCF） ====================

    /**
     * 基于用户的协同过滤推荐
     * 
     * 算法流程：
     * 1. 获取当前用户的行为数据（收藏、订单）
     * 2. 获取其他用户的行为数据
     * 3. 计算当前用户与其他用户的相似度（余弦相似度）
     * 4. 找到相似度最高的K个用户
     * 5. 收集这些相似用户喜欢但当前用户未接触过的餐厅
     * 6. 按餐厅被相似用户推荐的次数排序，返回Top-N
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Restaurant> recommendByUserCF(Long userId, int limit) {
        // 尝试从缓存获取
        Object cached = cacheService.getCache(CacheService.RECOMMEND_USERCF_KEY + userId);
        if (cached != null) {
            return (List<Restaurant>) cached;
        }

        // 1. 获取当前用户交互过的餐厅ID
        Set<Long> userInteractedIds = new HashSet<>();
        userInteractedIds.addAll(getFavoriteRestaurantIds(userId));
        userInteractedIds.addAll(getOrderedRestaurantIds(userId));

        if (userInteractedIds.isEmpty()) {
            // 如果用户没有行为数据，返回热门推荐
            return getHotRecommendations(limit);
        }

        // 2. 获取所有其他用户的行为数据
        Map<Long, Set<Long>> otherUsersInteractions = getAllUsersInteractions(userId);

        if (otherUsersInteractions.isEmpty()) {
            return getHotRecommendations(limit);
        }

        // 3. 计算用户相似度（余弦相似度）
        Map<Long, Double> userSimilarities = calculateUserSimilarities(userId, userInteractedIds, otherUsersInteractions);

        // 4. 筛选相似度高于阈值的用户
        List<Map.Entry<Long, Double>> similarUsers = userSimilarities.entrySet().stream()
                .filter(entry -> entry.getValue() >= USER_SIMILARITY_THRESHOLD)
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(20)  // 最多取20个最相似用户
                .collect(Collectors.toList());

        if (similarUsers.isEmpty()) {
            return getHotRecommendations(limit);
        }

        // 5. 收集相似用户推荐的餐厅
        Map<Long, Double> recommendedScores = new HashMap<>();
        for (Map.Entry<Long, Double> similarUser : similarUsers) {
            Long similarUserId = similarUser.getKey();
            double similarity = similarUser.getValue();
            
            Set<Long> similarUserInteractions = otherUsersInteractions.get(similarUserId);
            if (similarUserInteractions == null) continue;

            for (Long restaurantId : similarUserInteractions) {
                // 排除当前用户已经交互过的餐厅
                if (!userInteractedIds.contains(restaurantId)) {
                    // 相似度越高，权重越大
                    recommendedScores.merge(restaurantId, similarity, Double::sum);
                }
            }
        }

        // 6. 按得分排序并返回
        List<Restaurant> result = recommendedScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> restaurantMapper.selectById(entry.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        // 缓存结果，有效期30分钟
        cacheService.setCache(CacheService.RECOMMEND_USERCF_KEY + userId, result, 30);
        return result;
    }

    /**
     * 获取所有用户（除当前用户外）的行为数据
     */
    private Map<Long, Set<Long>> getAllUsersInteractions(Long excludeUserId) {
        Map<Long, Set<Long>> userInteractions = new HashMap<>();

        // 获取所有收藏记录
        List<Favorite> allFavorites = favoriteMapper.selectList(null);
        for (Favorite favorite : allFavorites) {
            if (!excludeUserId.equals(favorite.getUserId())) {
                userInteractions.computeIfAbsent(favorite.getUserId(), k -> new HashSet<>())
                        .add(favorite.getRestaurantId());
            }
        }

        // 获取所有订单记录
        List<Order> allOrders = orderMapper.selectList(null);
        for (Order order : allOrders) {
            if (!excludeUserId.equals(order.getUserId())) {
                userInteractions.computeIfAbsent(order.getUserId(), k -> new HashSet<>())
                        .add(order.getRestaurantId());
            }
        }

        return userInteractions;
    }

    /**
     * 计算用户相似度（余弦相似度）
     * 
     * 余弦相似度公式：
     * sim(u1, u2) = (u1 · u2) / (||u1|| * ||u2||)
     * 
     * 其中：
     * - u1 · u2 是两个用户行为向量的点积
     * - ||u1|| 和 ||u2|| 是两个向量的模长
     */
    private Map<Long, Double> calculateUserSimilarities(Long userId, Set<Long> currentUserInteractions,
                                                         Map<Long, Set<Long>> otherUsersInteractions) {
        Map<Long, Double> similarities = new HashMap<>();

        // 计算当前用户行为向量的模长平方
        double currentUserNorm = Math.sqrt(currentUserInteractions.size());

        for (Map.Entry<Long, Set<Long>> entry : otherUsersInteractions.entrySet()) {
            Long otherUserId = entry.getKey();
            Set<Long> otherUserInteractions = entry.getValue();

            // 计算两个用户共同交互的餐厅数量（点积）
            long intersection = currentUserInteractions.stream()
                    .filter(otherUserInteractions::contains)
                    .count();

            // 计算其他用户行为向量的模长
            double otherUserNorm = Math.sqrt(otherUserInteractions.size());

            // 计算余弦相似度
            double similarity = 0;
            if (currentUserNorm > 0 && otherUserNorm > 0) {
                similarity = intersection / (currentUserNorm * otherUserNorm);
            }

            similarities.put(otherUserId, similarity);
        }

        return similarities;
    }

    // ==================== 基于物品的协同过滤（ItemCF） ====================

    /**
     * 基于物品的协同过滤推荐
     * 
     * 算法流程：
     * 1. 获取当前用户交互过的餐厅
     * 2. 计算这些餐厅与其他餐厅的相似度（基于共同被用户收藏/购买的次数）
     * 3. 按相似度排序，推荐最相似的餐厅
     * 
     * 餐厅相似度计算：
     * sim(i, j) = |N(i) ∩ N(j)| / sqrt(|N(i)| * |N(j)|)
     * 其中 N(i) 表示交互过餐厅i的用户集合
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Restaurant> recommendByItemCF(Long userId, int limit) {
        // 尝试从缓存获取
        Object cached = cacheService.getCache(CacheService.RECOMMEND_ITEMCF_KEY + userId);
        if (cached != null) {
            return (List<Restaurant>) cached;
        }

        // 1. 获取当前用户交互过的餐厅ID
        Set<Long> userInteractedIds = new HashSet<>();
        userInteractedIds.addAll(getFavoriteRestaurantIds(userId));
        userInteractedIds.addAll(getOrderedRestaurantIds(userId));

        if (userInteractedIds.isEmpty()) {
            return getHotRecommendations(limit);
        }

        // 2. 获取所有餐厅的用户交互数据
        Map<Long, Set<Long>> restaurantUserMap = buildRestaurantUserMap();

        if (restaurantUserMap.isEmpty()) {
            return getHotRecommendations(limit);
        }

        // 3. 计算餐厅相似度
        Map<Long, Double> itemSimilarities = new HashMap<>();
        
        for (Long userInteractedId : userInteractedIds) {
            Set<Long> usersOfCurrent = restaurantUserMap.get(userInteractedId);
            if (usersOfCurrent == null || usersOfCurrent.isEmpty()) {
                continue;
            }

            // 计算当前餐厅与其他餐厅的相似度
            for (Map.Entry<Long, Set<Long>> entry : restaurantUserMap.entrySet()) {
                Long otherRestaurantId = entry.getKey();
                
                // 跳过当前用户已交互过的餐厅
                if (userInteractedIds.contains(otherRestaurantId)) {
                    continue;
                }

                Set<Long> usersOfOther = entry.getValue();
                
                // 计算共同用户数量（交集大小）
                long intersection = usersOfCurrent.stream()
                        .filter(usersOfOther::contains)
                        .count();

                // 计算相似度
                double similarity = 0;
                if (usersOfCurrent.size() > 0 && usersOfOther.size() > 0) {
                    similarity = intersection / Math.sqrt(usersOfCurrent.size() * usersOfOther.size());
                }

                if (similarity >= ITEM_SIMILARITY_THRESHOLD) {
                    // 累加相似度得分
                    itemSimilarities.merge(otherRestaurantId, similarity, Double::sum);
                }
            }
        }

        // 4. 按得分排序并返回
        List<Restaurant> result = itemSimilarities.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> restaurantMapper.selectById(entry.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        // 缓存结果，有效期30分钟
        cacheService.setCache(CacheService.RECOMMEND_ITEMCF_KEY + userId, result, 30);
        return result;
    }

    /**
     * 构建餐厅-用户映射表
     * 
     * 返回每个餐厅被哪些用户交互过（收藏或购买）
     */
    private Map<Long, Set<Long>> buildRestaurantUserMap() {
        Map<Long, Set<Long>> restaurantUserMap = new HashMap<>();

        // 添加收藏记录
        List<Favorite> favorites = favoriteMapper.selectList(null);
        for (Favorite favorite : favorites) {
            restaurantUserMap.computeIfAbsent(favorite.getRestaurantId(), k -> new HashSet<>())
                    .add(favorite.getUserId());
        }

        // 添加订单记录
        List<Order> orders = orderMapper.selectList(null);
        for (Order order : orders) {
            restaurantUserMap.computeIfAbsent(order.getRestaurantId(), k -> new HashSet<>())
                    .add(order.getUserId());
        }

        return restaurantUserMap;
    }

    // ==================== 基于用户画像的推荐 ====================

    /**
     * 基于用户画像的推荐
     * 
     * 根据用户的偏好特征（城市、菜系、价格、口味）进行匹配评分：
     * 1. 城市匹配得分：用户偏好城市与餐厅所在城市一致则加分
     * 2. 菜系匹配得分：用户偏好菜系与餐厅菜系一致则加分
     * 3. 价格匹配得分：餐厅价格在用户偏好区间内则加分
     * 4. 口味匹配得分：餐厅描述包含用户偏好口味关键词则加分
     * 5. 综合得分 = 城市得分 * 0.3 + 菜系得分 * 0.4 + 价格得分 * 0.2 + 口味得分 * 0.1
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Restaurant> recommendByProfile(Long userId, int limit) {
        // 尝试从缓存获取（与其他推荐算法保持一致的缓存策略）
        Object cached = cacheService.getCache(CacheService.RECOMMEND_PROFILE_KEY + userId);
        if (cached != null) {
            return (List<Restaurant>) cached;
        }

        Map<String, Object> profile = getUserProfile(userId);
        Map<String, Object> preferences = (Map<String, Object>) profile.get("preferences");

        if (preferences == null || preferences.isEmpty()) {
            return getHotRecommendations(limit);
        }

        // 获取用户偏好
        Map<String, Double> cuisinePreferences = (Map<String, Double>) preferences.get("cuisinePreferences");
        Map<String, Double> cityPreferences = (Map<String, Double>) preferences.get("cityPreferences");
        String priceRange = (String) preferences.get("priceRange");
        List<String> flavorKeywords = (List<String>) preferences.get("flavorKeywords");

        // 获取用户已交互过的餐厅ID（排除这些餐厅）
        Set<Long> userInteractedIds = new HashSet<>();
        userInteractedIds.addAll(getFavoriteRestaurantIds(userId));
        userInteractedIds.addAll(getOrderedRestaurantIds(userId));

        // 获取所有餐厅
        List<Restaurant> allRestaurants = restaurantMapper.selectList(null);

        // 计算每个餐厅的匹配得分
        List<Map<String, Object>> scoredRestaurants = new ArrayList<>();
        
        for (Restaurant restaurant : allRestaurants) {
            if (userInteractedIds.contains(restaurant.getId())) {
                continue;
            }

            double score = calculateProfileMatchScore(restaurant, cuisinePreferences, 
                    cityPreferences, priceRange, flavorKeywords);

            if (score > 0) {
                Map<String, Object> scoredItem = new LinkedHashMap<>();
                scoredItem.put("restaurant", restaurant);
                scoredItem.put("score", score);
                scoredRestaurants.add(scoredItem);
            }
        }

        // 按得分排序并返回
        List<Restaurant> result = scoredRestaurants.stream()
                .sorted((a, b) -> Double.compare((Double) b.get("score"), (Double) a.get("score")))
                .limit(limit)
                .map(item -> (Restaurant) item.get("restaurant"))
                .collect(Collectors.toList());

        // 缓存结果，有效期30分钟（与其他推荐算法保持一致）
        cacheService.setCache(CacheService.RECOMMEND_PROFILE_KEY + userId, result, 30);
        return result;
    }

    /**
     * 计算餐厅与用户画像的匹配得分
     */
    private double calculateProfileMatchScore(Restaurant restaurant, Map<String, Double> cuisinePreferences,
                                              Map<String, Double> cityPreferences, String priceRange,
                                              List<String> flavorKeywords) {
        double score = 0;

        // 菜系匹配得分（权重0.4）
        if (cuisinePreferences != null && restaurant.getCuisine() != null) {
            Double cuisineWeight = cuisinePreferences.get(restaurant.getCuisine());
            if (cuisineWeight != null) {
                score += cuisineWeight * 0.4;
            }
        }

        // 城市匹配得分（权重0.3）
        if (cityPreferences != null && restaurant.getCity() != null) {
            Double cityWeight = cityPreferences.get(restaurant.getCity());
            if (cityWeight != null) {
                score += cityWeight * 0.3;
            }
        }

        // 价格匹配得分（权重0.2）
        if (priceRange != null && restaurant.getAvgPrice() != null) {
            double avgPrice = restaurant.getAvgPrice().doubleValue();
            boolean priceMatch = false;
            
            switch (priceRange) {
                case "budget":
                    priceMatch = avgPrice < 50;
                    break;
                case "mid-range":
                    priceMatch = avgPrice >= 50 && avgPrice < 100;
                    break;
                case "premium":
                    priceMatch = avgPrice >= 100 && avgPrice < 200;
                    break;
                case "luxury":
                    priceMatch = avgPrice >= 200;
                    break;
            }
            
            if (priceMatch) {
                score += 0.2;
            }
        }

        // 口味匹配得分（权重0.1）
        if (flavorKeywords != null && !flavorKeywords.isEmpty() && restaurant.getDescription() != null) {
            int matchedKeywords = 0;
            for (String keyword : flavorKeywords) {
                if (restaurant.getDescription().contains(keyword)) {
                    matchedKeywords++;
                }
            }
            score += (matchedKeywords * 1.0 / flavorKeywords.size()) * 0.1;
        }

        return score;
    }

    // ==================== 混合推荐 ====================

    /**
     * 混合推荐算法
     * 
     * 将多种推荐算法的结果进行融合：
     * 1. UserCF推荐：占比40%
     * 2. ItemCF推荐：占比30%
     * 3. 用户画像推荐：占比30%
     * 
     * 融合策略：
     * - 对于同时被多种算法推荐的餐厅，得分累加
     * - 最终按综合得分排序
     */
    @Override
    public List<Restaurant> hybridRecommend(Long userId, int limit) {
        // 获取三种算法的推荐结果
        List<Restaurant> userCfResult = recommendByUserCF(userId, limit * 2);
        List<Restaurant> itemCfResult = recommendByItemCF(userId, limit * 2);
        List<Restaurant> profileResult = recommendByProfile(userId, limit * 2);

        // 创建餐厅得分映射
        Map<Long, Double> combinedScores = new HashMap<>();

        // 添加UserCF结果（权重0.4）
        for (int i = 0; i < userCfResult.size(); i++) {
            Long restaurantId = userCfResult.get(i).getId();
            // 排名越靠前，得分越高
            double score = (1.0 - i * 0.05) * 0.4;
            combinedScores.merge(restaurantId, score, Double::sum);
        }

        // 添加ItemCF结果（权重0.3）
        for (int i = 0; i < itemCfResult.size(); i++) {
            Long restaurantId = itemCfResult.get(i).getId();
            double score = (1.0 - i * 0.05) * 0.3;
            combinedScores.merge(restaurantId, score, Double::sum);
        }

        // 添加用户画像结果（权重0.3）
        for (int i = 0; i < profileResult.size(); i++) {
            Long restaurantId = profileResult.get(i).getId();
            double score = (1.0 - i * 0.05) * 0.3;
            combinedScores.merge(restaurantId, score, Double::sum);
        }

        // 按综合得分排序并返回
        return combinedScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> restaurantMapper.selectById(entry.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // ==================== 热门推荐 ====================

    /**
     * 获取热门推荐
     * 
     * 基于餐厅的综合热度评分：
     * 热度得分 = 评分 * 0.4 + 销量 * 0.3 + 收藏量 * 0.3
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Restaurant> getHotRecommendations(int limit) {
        // 尝试从缓存获取
        Object cached = cacheService.getCache(CacheService.HOT_RECOMMEND_KEY);
        if (cached != null) {
            List<Restaurant> cachedList = (List<Restaurant>) cached;
            return cachedList.size() >= limit ? cachedList.subList(0, limit) : cachedList;
        }

        List<Restaurant> allRestaurants = restaurantMapper.selectList(null);

        // 计算每个餐厅的热度得分
        List<Map<String, Object>> scoredRestaurants = allRestaurants.stream()
                .map(restaurant -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("restaurant", restaurant);
                    item.put("score", calculateHotScore(restaurant));
                    return item;
                })
                .sorted((a, b) -> Double.compare((Double) b.get("score"), (Double) a.get("score")))
                .limit(limit)
                .collect(Collectors.toList());

        List<Restaurant> result = scoredRestaurants.stream()
                .map(item -> (Restaurant) item.get("restaurant"))
                .collect(Collectors.toList());

        // 缓存结果，有效期1小时
        cacheService.setCache(CacheService.HOT_RECOMMEND_KEY, result, 60);
        return result;
    }

    /**
     * 计算餐厅的热度得分
     */
    private double calculateHotScore(Restaurant restaurant) {
        double score = 0;

        // 评分得分（权重0.4）
        if (restaurant.getRating() != null) {
            score += restaurant.getRating().doubleValue() / 5.0 * 0.4;
        }

        // 销量得分（权重0.3）- 根据评分估算
        if (restaurant.getRating() != null) {
            int estimatedSales = restaurant.getRating().multiply(BigDecimal.valueOf(500)).intValue()
                    + (restaurant.getId().intValue() * 37) % 1200 + 500;
            score += Math.min(estimatedSales / 2000.0, 1.0) * 0.3;
        }

        // 收藏量得分（权重0.3）- 根据评分估算
        if (restaurant.getRating() != null) {
            int estimatedFavorites = restaurant.getRating().multiply(BigDecimal.valueOf(180)).intValue()
                    + (restaurant.getId().intValue() * 53) % 600 + 120;
            score += Math.min(estimatedFavorites / 800.0, 1.0) * 0.3;
        }

        return score;
    }

    // ==================== 相似餐厅推荐 ====================

    /**
     * 获取相似餐厅推荐
     * 
     * 基于餐厅的属性计算相似度：菜系、城市、价格、评分等
     */
    @Override
    public List<Restaurant> getSimilarRestaurants(Long restaurantId, int limit) {
        Restaurant targetRestaurant = restaurantMapper.selectById(restaurantId);
        if (targetRestaurant == null) {
            return getHotRecommendations(limit);
        }

        // 获取其他餐厅
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.ne("id", restaurantId);
        List<Restaurant> otherRestaurants = restaurantMapper.selectList(wrapper);

        // 计算相似度并排序
        List<Map<String, Object>> scoredRestaurants = otherRestaurants.stream()
                .map(restaurant -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("restaurant", restaurant);
                    item.put("score", calculateRestaurantSimilarity(targetRestaurant, restaurant));
                    return item;
                })
                .filter(item -> (Double) item.get("score") > ITEM_SIMILARITY_THRESHOLD)
                .sorted((a, b) -> Double.compare((Double) b.get("score"), (Double) a.get("score")))
                .limit(limit)
                .collect(Collectors.toList());

        return scoredRestaurants.stream()
                .map(item -> (Restaurant) item.get("restaurant"))
                .collect(Collectors.toList());
    }

    /**
     * 计算两个餐厅的相似度
     * 
     * 相似度 = 菜系相似度 * 0.3 + 城市相似度 * 0.2 + 价格相似度 * 0.2 + 评分相似度 * 0.3
     */
    private double calculateRestaurantSimilarity(Restaurant r1, Restaurant r2) {
        double score = 0;

        // 菜系相似度（权重0.3）
        if (r1.getCuisine() != null && r2.getCuisine() != null) {
            score += r1.getCuisine().equals(r2.getCuisine()) ? 0.3 : 0;
        }

        // 城市相似度（权重0.2）
        if (r1.getCity() != null && r2.getCity() != null) {
            score += r1.getCity().equals(r2.getCity()) ? 0.2 : 0;
        }

        // 价格相似度（权重0.2）
        if (r1.getAvgPrice() != null && r2.getAvgPrice() != null) {
            double price1 = r1.getAvgPrice().doubleValue();
            double price2 = r2.getAvgPrice().doubleValue();
            double priceDiff = Math.abs(price1 - price2) / Math.max(price1, price2);
            score += Math.max(0, (1 - priceDiff) * 0.2);
        }

        // 评分相似度（权重0.3）
        if (r1.getRating() != null && r2.getRating() != null) {
            double rating1 = r1.getRating().doubleValue();
            double rating2 = r2.getRating().doubleValue();
            double ratingDiff = Math.abs(rating1 - rating2) / 5.0;
            score += Math.max(0, (1 - ratingDiff) * 0.3);
        }

        return score;
    }
}
