package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.entity.Favorite;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.service.UserStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserStatsServiceImpl implements UserStatsService {

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    // 口味映射（菜系 → 口味）
    private static final Map<String, String> CUISINE_TO_FLAVOR = new HashMap<>();
    static {
        CUISINE_TO_FLAVOR.put("川菜", "辣");
        CUISINE_TO_FLAVOR.put("湘菜", "辣");
        CUISINE_TO_FLAVOR.put("火锅", "麻辣");
        CUISINE_TO_FLAVOR.put("麻辣烫", "麻辣");
        CUISINE_TO_FLAVOR.put("麻辣香锅", "麻辣");
        CUISINE_TO_FLAVOR.put("浙菜", "甜");
        CUISINE_TO_FLAVOR.put("本帮菜", "甜");
        CUISINE_TO_FLAVOR.put("甜品", "甜");
        CUISINE_TO_FLAVOR.put("粤菜", "清淡");
        CUISINE_TO_FLAVOR.put("闽菜", "清淡");
        CUISINE_TO_FLAVOR.put("云贵菜", "酸");
        CUISINE_TO_FLAVOR.put("东南亚菜", "酸");
        CUISINE_TO_FLAVOR.put("鲁菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("徽菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("京菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("北京菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("天津菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("东北菜", "咸鲜");
        CUISINE_TO_FLAVOR.put("西餐", "西餐");
        CUISINE_TO_FLAVOR.put("披萨", "西餐");
        CUISINE_TO_FLAVOR.put("牛排", "西餐");
        CUISINE_TO_FLAVOR.put("日料", "日料");
        CUISINE_TO_FLAVOR.put("新疆菜", "西北");
        CUISINE_TO_FLAVOR.put("西北菜", "西北");
        CUISINE_TO_FLAVOR.put("小吃", "小吃");
        CUISINE_TO_FLAVOR.put("茶餐厅", "茶餐厅");
    }

    // ========== 1. 口味偏好（环形图） ==========
    @Override
    public List<Map<String, Object>> getTastePreferences(Long userId) {
        List<Favorite> favorites = getFavoritesByUser(userId);
        if (favorites.isEmpty()) {
            return getDefaultTasteData();
        }

        List<Long> restaurantIds = favorites.stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());
        List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);

        Map<String, Integer> flavorCount = new LinkedHashMap<>();
        for (Restaurant r : restaurants) {
            String cuisine = r.getCuisine();
            if (cuisine == null || cuisine.trim().isEmpty()) continue;
            String flavor = CUISINE_TO_FLAVOR.getOrDefault(cuisine, cuisine);
            flavorCount.put(flavor, flavorCount.getOrDefault(flavor, 0) + 1);
        }

        if (flavorCount.isEmpty()) {
            return getDefaultTasteData();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        int total = flavorCount.values().stream().mapToInt(Integer::intValue).sum();
        for (Map.Entry<String, Integer> entry : flavorCount.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            item.put("percent", Math.round(entry.getValue() * 100.0 / total));
            result.add(item);
        }
        result.sort((a, b) -> Integer.compare((int) b.get("value"), (int) a.get("value")));
        return result;
    }

    private List<Map<String, Object>> getDefaultTasteData() {
        List<Map<String, Object>> defaultData = new ArrayList<>();
        String[][] items = {{"辣", "35"}, {"甜", "20"}, {"清淡", "15"}, {"酸", "10"}, {"咸鲜", "12"}, {"麻辣", "8"}};
        for (String[] item : items) {
            Map<String, Object> map = new HashMap<>();
            map.put("name", item[0]);
            map.put("value", Integer.parseInt(item[1]));
            map.put("percent", Integer.parseInt(item[1]));
            defaultData.add(map);
        }
        return defaultData;
    }

    // ========== 2. 菜系偏好（雷达图）—— 支持时间范围 ==========
    /**
     * 兼容旧接口：默认查询近30天
     */
    @Override
    public Map<String, Object> getCuisinePreferences(Long userId) {
        return getCuisinePreferences(userId, 30);
    }

    /**
     * 根据天数查询用户收藏餐厅的菜系分布（雷达图数据）
     */
    @Override
    public Map<String, Object> getCuisinePreferences(Long userId, Integer days) {
        // 获取指定天数内的收藏记录
        LocalDateTime startTime = LocalDateTime.now().minus(days, ChronoUnit.DAYS);
        LambdaQueryWrapper<Favorite> favWrapper = new LambdaQueryWrapper<>();
        favWrapper.eq(Favorite::getUserId, userId)
                .ge(Favorite::getCreateTime, startTime);
        List<Favorite> favorites = favoriteMapper.selectList(favWrapper);

        if (favorites.isEmpty()) {
            return getDefaultRadarData();
        }

        List<Long> restaurantIds = favorites.stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());
        List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);

        // 固定雷达图指标（便于不同时间范围对比）
        List<String> fixedIndicators = Arrays.asList("川菜", "粤菜", "日料", "火锅", "烘焙", "小吃", "西餐");
        Map<String, Integer> indicatorCount = new LinkedHashMap<>();
        for (String ind : fixedIndicators) {
            indicatorCount.put(ind, 0);
        }

        for (Restaurant r : restaurants) {
            String cuisine = r.getCuisine();
            if (cuisine == null || cuisine.trim().isEmpty()) continue;
            if (indicatorCount.containsKey(cuisine)) {
                indicatorCount.put(cuisine, indicatorCount.get(cuisine) + 1);
            }
            // 忽略其他菜系，保持指标固定
        }

        int max = indicatorCount.values().stream().max(Integer::compare).orElse(1);
        List<Integer> values = new ArrayList<>();
        for (String ind : fixedIndicators) {
            int count = indicatorCount.get(ind);
            int normalized = (max == 0) ? 10 : Math.max(10, count * 100 / max);
            values.add(normalized);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("indicators", fixedIndicators);
        result.put("values", values);
        return result;
    }

    private Map<String, Object> getDefaultRadarData() {
        Map<String, Object> defaultResult = new HashMap<>();
        defaultResult.put("indicators", Arrays.asList("川菜", "粤菜", "日料", "火锅", "烘焙", "小吃", "西餐"));
        defaultResult.put("values", Arrays.asList(10, 10, 10, 10, 10, 10, 10));
        return defaultResult;
    }

    // ========== 3. 消费频次趋势（折线图） ==========
    @Override
    public Map<String, Object> getConsumeTrend(Long userId) {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minus(30, ChronoUnit.DAYS);
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId)
                .ge(Review::getCreateTime, thirtyDaysAgo)
                .orderByAsc(Review::getCreateTime);
        List<Review> reviews = reviewMapper.selectList(wrapper);

        Map<String, Integer> dayCount = new LinkedHashMap<>();
        for (int i = 29; i >= 0; i--) {
            LocalDateTime date = LocalDateTime.now().minus(i, ChronoUnit.DAYS);
            String key = date.getMonthValue() + "/" + date.getDayOfMonth();
            dayCount.put(key, 0);
        }
        for (Review r : reviews) {
            String key = r.getCreateTime().getMonthValue() + "/" + r.getCreateTime().getDayOfMonth();
            dayCount.put(key, dayCount.getOrDefault(key, 0) + 1);
        }

        List<String> dates = new ArrayList<>(dayCount.keySet());
        List<Integer> values = new ArrayList<>(dayCount.values());
        int maxVal = values.stream().mapToInt(Integer::intValue).max().orElse(0);
        int maxIdx = values.indexOf(maxVal);

        Map<String, Object> result = new HashMap<>();
        result.put("dates", dates);
        result.put("values", values);
        result.put("peakDate", maxVal > 0 ? dates.get(maxIdx) : null);
        result.put("peakLabel", maxVal >= 3 ? "聚餐" : (maxVal > 0 ? "一人食" : ""));
        result.put("lowTip", values.stream().filter(v -> v <= 1).count() > 5 ? "好久没吃火锅啦，要不要来一顿？" : "");
        return result;
    }

    // ========== 4. 开销分布（环形图） ==========
    @Override
    public List<Map<String, Object>> getExpenseDistribution(Long userId) {
        // 获取评论和收藏，估算开销
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId);
        List<Review> reviews = reviewMapper.selectList(wrapper);

        List<Favorite> favorites = getFavoritesByUser(userId);
        List<Long> restaurantIds = favorites.stream()
                .map(Favorite::getRestaurantId)
                .collect(Collectors.toList());

        Map<Long, BigDecimal> priceMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            for (Restaurant r : restaurants) {
                if (r.getAvgPrice() != null) {
                    priceMap.put(r.getId(), r.getAvgPrice());
                }
            }
        }

        String[] categories = {"正餐", "奶茶甜品", "夜宵", "小吃", "外卖", "堂食"};
        int[] defaultValues = {1200, 350, 200, 150, 400, 300};
        Map<String, Integer> categoryCount = new LinkedHashMap<>();

        int totalReviews = reviews.size();
        for (Review r : reviews) {
            BigDecimal price = priceMap.getOrDefault(r.getRestaurantId(), new BigDecimal(50));
            double p = price.doubleValue();
            String category;
            if (p > 150) category = "正餐";
            else if (p > 80) category = "正餐";
            else if (p > 50) category = "小吃";
            else if (r.getRating() >= 4) category = "奶茶甜品";
            else category = "夜宵";
            if (Math.random() < 0.4) category = "外卖";
            categoryCount.put(category, categoryCount.getOrDefault(category, 0) + 1);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        if (totalReviews == 0) {
            for (int i = 0; i < categories.length; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", categories[i]);
                item.put("value", defaultValues[i]);
                result.add(item);
            }
            return result;
        }

        for (int i = 0; i < categories.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", categories[i]);
            int count = categoryCount.getOrDefault(categories[i], 0);
            int value = defaultValues[i] + count * 50;
            value = Math.max(value, 50);
            item.put("value", value);
            result.add(item);
        }
        return result;
    }

    // ========== 5. 汇总数据 ==========
    @Override
    public Map<String, Object> getSummary(Long userId) {
        // 最近3条评论，提取新尝试菜系
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime)
                .last("LIMIT 3");
        List<Review> recentReviews = reviewMapper.selectList(wrapper);

        String newTry = "探索更多美食";
        if (!recentReviews.isEmpty()) {
            for (Review r : recentReviews) {
                Restaurant restaurant = restaurantMapper.selectById(r.getRestaurantId());
                if (restaurant != null && restaurant.getCuisine() != null) {
                    newTry = restaurant.getCuisine();
                    break;
                }
            }
        }

        long favoritesCount = favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>().eq(Favorite::getUserId, userId));
        long reviewsCount = reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getUserId, userId));

        int totalExpense = 0;
        String topCategory = "正餐";
        List<Map<String, Object>> expenseList = getExpenseDistribution(userId);
        if (!expenseList.isEmpty()) {
            Map<String, Object> maxItem = expenseList.stream()
                    .max((a, b) -> Integer.compare((int) a.get("value"), (int) b.get("value")))
                    .orElse(null);
            if (maxItem != null) {
                topCategory = (String) maxItem.get("name");
            }
            for (Map<String, Object> item : expenseList) {
                totalExpense += (int) item.get("value");
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("newTryCuisine", newTry);
        result.put("totalExpense", totalExpense);
        result.put("topCategory", topCategory);
        result.put("favoritesCount", favoritesCount);
        result.put("reviewsCount", reviewsCount);
        return result;
    }

    // ========== 辅助方法 ==========
    private List<Favorite> getFavoritesByUser(Long userId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId);
        return favoriteMapper.selectList(wrapper);
    }
}