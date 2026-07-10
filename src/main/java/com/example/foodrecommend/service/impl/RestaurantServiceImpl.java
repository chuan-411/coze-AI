package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.CacheService;
import com.example.foodrecommend.service.RestaurantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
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
 * - 分页查询餐厅（支持多条件筛选）
 * - 排行榜数据（销量榜/好评榜）
 * - 季节美食趋势
 * - 附近餐厅地图
 * - 快捷推荐
 */
@Service
public class RestaurantServiceImpl implements RestaurantService {

    private static final Logger log = LoggerFactory.getLogger(RestaurantServiceImpl.class);

    private static final String CACHE_KEY_CITIES = "restaurant_cities";
    private static final String CACHE_KEY_CUISINES = "restaurant_cuisines";
    private static final String CACHE_KEY_FILTERS = "restaurant_filters";
    private static final long CACHE_TIMEOUT_HOURS = 24;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private CacheService cacheService;

    @Override
    public Restaurant findById(Long id) {
        return restaurantMapper.selectById(id);
    }

    @Override
    public List<Restaurant> findByUserId(Long userId) {
        LambdaQueryWrapper<Restaurant> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Restaurant::getUserId, userId);
        return restaurantMapper.selectList(wrapper);
    }

    @Override
    public void create(Restaurant restaurant) {
        restaurantMapper.insert(restaurant);
    }

    @Override
    public void update(Restaurant restaurant) {
        LambdaUpdateWrapper<Restaurant> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Restaurant::getId, restaurant.getId())
                .set(Restaurant::getName, restaurant.getName())
                .set(Restaurant::getAddress, restaurant.getAddress())
                .set(Restaurant::getCity, restaurant.getCity())
                .set(Restaurant::getCuisine, restaurant.getCuisine())
                .set(Restaurant::getAvgPrice, restaurant.getAvgPrice())
                .set(Restaurant::getRating, restaurant.getRating())
                .set(Restaurant::getImageUrl, restaurant.getImageUrl())
                .set(Restaurant::getDescription, restaurant.getDescription())
                .set(Restaurant::getUserId, restaurant.getUserId());
        restaurantMapper.update(null, wrapper);
    }

    @Override
    public void delete(Long id) {
        restaurantMapper.deleteById(id);
    }

    @Override
    public List<Restaurant> listAll() {
        return restaurantMapper.selectList(null);
    }

    @Override
    public long count() {
        return restaurantMapper.selectCount(null);
    }

    @Override
    public List<String> getAllCities() {
        try {
            Object cached = cacheService.getCache(CACHE_KEY_CITIES);
            if (cached != null) {
                return (List<String>) cached;
            }
        } catch (Exception e) {
            log.warn("Redis缓存获取城市列表失败，直接从数据库查询: {}", e.getMessage());
        }

        List<Restaurant> all = restaurantMapper.selectList(null);
        List<String> cities = all.stream()
                .map(Restaurant::getCity)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        try {
            cacheService.setCache(CACHE_KEY_CITIES, cities, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置城市列表失败: {}", e.getMessage());
        }
        return cities;
    }

    @Override
    public List<String> getAllCuisines() {
        try {
            Object cached = cacheService.getCache(CACHE_KEY_CUISINES);
            if (cached != null) {
                return (List<String>) cached;
            }
        } catch (Exception e) {
            log.warn("Redis缓存获取菜系列表失败，直接从数据库查询: {}", e.getMessage());
        }

        List<Restaurant> all = restaurantMapper.selectList(null);
        List<String> cuisines = all.stream()
                .map(Restaurant::getCuisine)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        try {
            cacheService.setCache(CACHE_KEY_CUISINES, cuisines, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置菜系列表失败: {}", e.getMessage());
        }
        return cuisines;
    }

    @Override
    public Page<Restaurant> pageQuery(Integer pageNum, Integer pageSize, List<String> cities,
                                       List<String> cuisines, String keyword,
                                       BigDecimal minPrice, BigDecimal maxPrice) {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (cities != null && !cities.isEmpty()) {
            wrapper.in("city", cities);
        }
        if (cuisines != null && !cuisines.isEmpty()) {
            wrapper.in("category", cuisines);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("name", keyword)
                    .or()
                    .like("address", keyword)
                    .or()
                    .like("description", keyword));
        }
        if (minPrice != null) {
            wrapper.ge("avg_price", minPrice);
        }
        if (maxPrice != null) {
            wrapper.le("avg_price", maxPrice);
        }
        wrapper.orderByDesc("rating");

        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        restaurantMapper.selectPage(page, wrapper);
        return page;
    }

    @Override
    public List<Map<String, Object>> getNewDishes(int limit) {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("create_time").last("LIMIT " + limit);
        List<Restaurant> list = restaurantMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        String[] suffixes = {"招牌", "经典", "人气", "主厨推荐", "限定"};
        for (int i = 0; i < list.size(); i++) {
            Restaurant r = list.get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("restaurantName", r.getName());
            m.put("cuisine", r.getCuisine());
            m.put("city", r.getCity());
            m.put("imageUrl", r.getImageUrl());
            m.put("avgPrice", r.getAvgPrice());

            String dishName = suffixes[i % suffixes.length] + "·" + r.getName() + "套餐";
            m.put("dishName", dishName);

            BigDecimal price = (r.getAvgPrice() == null)
                    ? BigDecimal.valueOf(68)
                    : r.getAvgPrice().multiply(BigDecimal.valueOf(0.8 + (i % 5) * 0.1))
                    .setScale(0, RoundingMode.HALF_UP);
            m.put("dishPrice", price);
            result.add(m);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getRankings(String type, int limit) {
        List<Restaurant> all = restaurantMapper.selectList(null);
        Map<Long, Integer> salesMap = calculateSalesMap(all);
        Map<Long, Integer> favoritesMap = calculateFavoritesMap(all);

        return all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());

                    if ("sales".equalsIgnoreCase(type)) {
                        int sales = salesMap.getOrDefault(r.getId(), 0);
                        item.put("score", sales);
                        item.put("scoreLabel", "月售 " + sales + " 单");
                    } else if ("rating".equalsIgnoreCase(type)) {
                        BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                        double ratingScore = rating.doubleValue() * 20;
                        item.put("score", (int) ratingScore);
                        item.put("scoreLabel", "评分 " + rating + " 星");
                    } else {
                        BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                        item.put("score", rating.multiply(BigDecimal.valueOf(50)).intValue());
                        item.put("scoreLabel", "综合评分");
                    }
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("score")).compareTo((Integer) a.get("score")))
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getSalesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        Map<Long, Integer> salesMap = calculateSalesMap(all);

        return all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());
                    item.put("sales", salesMap.getOrDefault(r.getId(), 0));
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("sales")).compareTo((Integer) a.get("sales")))
                .limit(5)
                .collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getFavoritesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        Map<Long, Integer> favoritesMap = calculateFavoritesMap(all);

        return all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());
                    item.put("favorites", favoritesMap.getOrDefault(r.getId(), 0));
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("favorites")).compareTo((Integer) a.get("favorites")))
                .limit(5)
                .collect(Collectors.toList());
    }

    /**
     * 计算餐厅销量映射
     *
     * @param restaurants 餐厅列表
     * @return 餐厅ID到销量的映射
     */
    private Map<Long, Integer> calculateSalesMap(List<Restaurant> restaurants) {
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());
        if (restaurantIds.isEmpty()) {
            return Map.of();
        }
        List<Map<String, Object>> resultList = orderMapper.countByRestaurantIds(restaurantIds);
        Map<Long, Integer> resultMap = new HashMap<>();
        for (Map<String, Object> row : resultList) {
            Long restaurantId = ((Number) row.get("restaurant_id")).longValue();
            Integer count = ((Number) row.get("count")).intValue();
            resultMap.put(restaurantId, count);
        }
        return resultMap;
    }

    /**
     * 计算餐厅收藏量映射
     *
     * @param restaurants 餐厅列表
     * @return 餐厅ID到收藏量的映射
     */
    private Map<Long, Integer> calculateFavoritesMap(List<Restaurant> restaurants) {
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());
        if (restaurantIds.isEmpty()) {
            return Map.of();
        }
        List<Map<String, Object>> resultList = favoriteMapper.countByRestaurantIds(restaurantIds);
        Map<Long, Integer> resultMap = new HashMap<>();
        for (Map<String, Object> row : resultList) {
            Long restaurantId = ((Number) row.get("restaurant_id")).longValue();
            Integer count = ((Number) row.get("count")).intValue();
            resultMap.put(restaurantId, count);
        }
        return resultMap;
    }

    @Override
    public Map<String, Object> getSeasonalTrend() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        Set<String> cuisines = all.stream()
                .map(Restaurant::getCuisine)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        String[] months = {"1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"};

        Map<String, int[]> seasonWeights = new HashMap<>();
        seasonWeights.put("火锅", new int[]{85, 90, 70, 45, 30, 25, 35, 40, 55, 75, 95, 98});
        seasonWeights.put("川菜", new int[]{70, 65, 55, 40, 35, 30, 45, 55, 70, 80, 85, 88});
        seasonWeights.put("北京菜", new int[]{60, 55, 50, 45, 50, 55, 60, 65, 70, 80, 85, 82});
        seasonWeights.put("粤菜", new int[]{65, 68, 70, 72, 70, 68, 65, 68, 72, 75, 78, 75});
        seasonWeights.put("西北菜", new int[]{55, 58, 65, 70, 75, 80, 85, 82, 78, 70, 65, 58});
        seasonWeights.put("日料", new int[]{75, 78, 85, 88, 90, 85, 80, 85, 88, 80, 72, 75});
        seasonWeights.put("湘菜", new int[]{60, 62, 65, 55, 45, 40, 55, 65, 72, 78, 80, 82});
        seasonWeights.put("浙菜", new int[]{70, 75, 80, 85, 80, 75, 72, 75, 80, 82, 78, 75});
        seasonWeights.put("东北菜", new int[]{55, 50, 45, 50, 60, 70, 75, 78, 80, 85, 90, 92});

        List<Map<String, Object>> series = new ArrayList<>();
        for (String cuisine : cuisines) {
            int[] weights = seasonWeights.getOrDefault(cuisine, new int[12]);
            if (weights.length != 12) {
                weights = new int[12];
                Arrays.fill(weights, 60);
            }

            long count = all.stream().filter(r -> cuisine.equals(r.getCuisine())).count();
            int baseFactor = (int) (count * 25 + 100);

            List<Integer> data = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                int value = (int) (weights[i] * baseFactor / 100.0 + ((i * 17) % 30 - 15));
                data.add(Math.max(value, 20));
            }

            Map<String, Object> seriesItem = new LinkedHashMap<>();
            seriesItem.put("name", cuisine);
            seriesItem.put("data", data);
            seriesItem.put("type", "line");
            series.add(seriesItem);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("months", months);
        result.put("series", series);
        result.put("cuisines", cuisines);
        return result;
    }

    @Override
    public List<Map<String, Object>> getNearbyMap(String city) {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (city != null && !city.trim().isEmpty()) {
            wrapper.eq("city", city);
        }
        List<Restaurant> all = restaurantMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        int idx = 0;
        for (Restaurant r : all) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("name", r.getName());
            item.put("cuisine", r.getCuisine());
            item.put("city", r.getCity());
            item.put("rating", r.getRating());
            item.put("avgPrice", r.getAvgPrice());
            item.put("imageUrl", r.getImageUrl());
            item.put("address", r.getAddress());

            int seed = r.getId().intValue();
            double x = 10 + ((seed * 37) % 80) + ((seed * 13) % 10) * 0.5;
            double y = 12 + ((seed * 53) % 76) + ((seed * 7) % 10) * 0.5;
            item.put("x", Math.round(x * 100) / 100.0);
            item.put("y", Math.round(y * 100) / 100.0);

            BigDecimal rating = r.getRating() == null ? BigDecimal.valueOf(4.0) : r.getRating();
            item.put("heat", rating.doubleValue());

            item.put("index", ++idx);
            result.add(item);
        }
        return result;
    }

    @Override
    public Map<String, List<String>> getFilterOptions() {
        try {
            Object cached = cacheService.getCache(CACHE_KEY_FILTERS);
            if (cached != null) {
                return (Map<String, List<String>>) cached;
            }
        } catch (Exception e) {
            log.warn("Redis缓存获取筛选选项失败，直接从数据库查询: {}", e.getMessage());
        }

        List<Restaurant> all = restaurantMapper.selectList(null);
        List<String> cities = all.stream()
                .map(Restaurant::getCity)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        List<String> cuisines = all.stream()
                .map(Restaurant::getCuisine)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        Map<String, List<String>> data = new HashMap<>();
        data.put("cities", cities);
        data.put("cuisines", cuisines);

        try {
            cacheService.setCache(CACHE_KEY_FILTERS, data, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置筛选选项失败: {}", e.getMessage());
        }
        return data;
    }

    @Override
    public List<Map<String, Object>> quickRecommend(List<String> cities, List<String> cuisines,
                                                     String taste, BigDecimal minPrice,
                                                     BigDecimal maxPrice, int limit) {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (cities != null && !cities.isEmpty()) {
            wrapper.in("city", cities);
        }
        if (cuisines != null && !cuisines.isEmpty()) {
            wrapper.in("category", cuisines);
        }
        if (StringUtils.hasText(taste)) {
            wrapper.like("description", taste);
        }
        if (minPrice != null) {
            wrapper.ge("avg_price", minPrice);
        }
        if (maxPrice != null) {
            wrapper.le("avg_price", maxPrice);
        }
        wrapper.orderByDesc("rating");

        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return list.stream().map(r -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("name", r.getName());
            item.put("city", r.getCity());
            item.put("cuisine", r.getCuisine());
            item.put("avgPrice", r.getAvgPrice());
            item.put("rating", r.getRating());
            item.put("imageUrl", r.getImageUrl());
            item.put("address", r.getAddress());
            item.put("description", r.getDescription());
            return item;
        }).limit(limit).collect(Collectors.toList());
    }
}