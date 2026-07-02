package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RestaurantService;
import io.swagger.v3.oas.annotations.Parameter;   // ← 新增 import
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    @Autowired
    private RestaurantMapper restaurantMapper;

    // ============ 原有接口 ============
    @GetMapping("/list")
    public ApiResult<List<Restaurant>> listAll() {
        return ApiResult.success(restaurantMapper.selectList(null));
    }

    // ===== 修改1：pageQuery 的 5 个参数全部加上 @Parameter =====
    @GetMapping("/page")
    public ApiResult<Page<Restaurant>> pageQuery(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小", example = "5") @RequestParam(defaultValue = "5") Integer pageSize,
            @Parameter(description = "城市", example = "北京") @RequestParam(required = false) String city,
            @Parameter(description = "菜系", example = "川菜") @RequestParam(required = false) String cuisine,
            @Parameter(description = "关键词", example = "火锅") @RequestParam(required = false) String keyword) {

        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(city)) wrapper.eq("city", city);
        if (StringUtils.hasText(cuisine)) wrapper.eq("category", cuisine);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("name", keyword)
                    .or()
                    .like("address", keyword)
                    .or()
                    .like("description", keyword));
        }
        wrapper.orderByDesc("rating");
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        restaurantMapper.selectPage(page, wrapper);
        return ApiResult.success(page);
    }

    @GetMapping("/{id}")
    public ApiResult<Restaurant> getById(@PathVariable Long id) {
        Restaurant restaurant = restaurantMapper.selectById(id);
        if (restaurant == null) return ApiResult.error("餐厅不存在");
        return ApiResult.success(restaurant);
    }

    // --- 菜品上新轮播 ---
    @GetMapping("/new-dishes")
    public ApiResult<List<Map<String, Object>>> getNewDishes() {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("create_time").last("LIMIT 6");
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
        return ApiResult.success(result);
    }

    // ===== 修改2：getRankings 的 type 参数加上 @Parameter =====
    @GetMapping("/rankings")
    public ApiResult<List<Map<String, Object>>> getRankings(
            @Parameter(description = "排行榜类型：sales（销量榜）或 rating（好评榜）", example = "sales")
            @RequestParam(defaultValue = "sales") String type) {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Map<String, Object>> result = all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());

                    BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();

                    if ("sales".equalsIgnoreCase(type)) {
                        int sales = rating.multiply(BigDecimal.valueOf(500)).intValue()
                                + (r.getId().intValue() * 37) % 1200 + 500;
                        item.put("score", sales);
                        item.put("scoreLabel", "月售 " + sales + " 单");
                    } else if ("rating".equalsIgnoreCase(type)) {
                        double ratingScore = rating.doubleValue() * 20;
                        item.put("score", (int) ratingScore);
                        item.put("scoreLabel", "评分 " + rating + " 星");
                    } else {
                        item.put("score", rating.multiply(BigDecimal.valueOf(50)).intValue());
                        item.put("scoreLabel", "综合评分");
                    }
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("score")).compareTo((Integer) a.get("score")))
                .limit(12)
                .collect(Collectors.toList());
        return ApiResult.success(result);
    }

    // --- 季节美食折线图 ---
    @GetMapping("/seasonal-trend")
    public ApiResult<Map<String, Object>> getSeasonalTrend() {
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
            int[] weights = seasonWeights.get(cuisine);
            if (weights == null) weights = new int[]{60, 60, 60, 60, 60, 60, 60, 60, 60, 60, 60, 60};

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
        return ApiResult.success(result);
    }

    // --- 所有城市列表 ---
    @GetMapping("/cities")
    public ApiResult<List<String>> getCities() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<String> cities = all.stream()
                .map(Restaurant::getCity)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        return ApiResult.success(cities);
    }

    // --- 所有菜系列表 ---
    @GetMapping("/cuisines")
    public ApiResult<List<String>> getCuisines() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<String> cuisines = all.stream()
                .map(Restaurant::getCuisine)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        return ApiResult.success(cuisines);
    }

    // --- 月销售量榜 TOP5 ---
    @GetMapping("/rankings/sales")
    public ApiResult<List<Map<String, Object>>> getSalesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Map<String, Object>> result = all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                    int sales = rating.multiply(BigDecimal.valueOf(500)).intValue()
                            + (r.getId().intValue() * 37) % 1200 + 500;
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());
                    item.put("sales", sales);
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("sales")).compareTo((Integer) a.get("sales")))
                .limit(5)
                .collect(Collectors.toList());
        return ApiResult.success(result);
    }

    // --- 收藏量榜 TOP5 ---
    @GetMapping("/rankings/favorites")
    public ApiResult<List<Map<String, Object>>> getFavoritesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Map<String, Object>> result = all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                    int favorites = rating.multiply(BigDecimal.valueOf(180)).intValue()
                            + (r.getId().intValue() * 53) % 600 + 120;
                    item.put("id", r.getId());
                    item.put("name", r.getName());
                    item.put("cuisine", r.getCuisine());
                    item.put("city", r.getCity());
                    item.put("rating", r.getRating());
                    item.put("avgPrice", r.getAvgPrice());
                    item.put("imageUrl", r.getImageUrl());
                    item.put("favorites", favorites);
                    return item;
                }).sorted((a, b) -> ((Integer) b.get("favorites")).compareTo((Integer) a.get("favorites")))
                .limit(5)
                .collect(Collectors.toList());
        return ApiResult.success(result);
    }

    // ===== 修改3：getNearbyMap 的 city 参数加上 @Parameter =====
    @GetMapping("/nearby-map")
    public ApiResult<List<Map<String, Object>>> getNearbyMap(
            @Parameter(description = "城市", example = "北京") @RequestParam(required = false) String city) {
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
        return ApiResult.success(result);
    }

    // --- 筛选选项 ---
    @GetMapping("/filters")
    public ApiResult<Map<String, List<String>>> getFilterOptions() {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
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
        return ApiResult.success(data);
    }

    // --- 快捷推荐接口（支持城市、菜系、口味、价格筛选）---
    @GetMapping("/quick-recommend")
    public ApiResult<List<Map<String, Object>>> quickRecommend(
            @Parameter(description = "城市", example = "北京") @RequestParam(required = false) String city,
            @Parameter(description = "菜系", example = "川菜") @RequestParam(required = false) String cuisine,
            @Parameter(description = "口味关键词", example = "麻辣") @RequestParam(required = false) String taste,
            @Parameter(description = "最低价格", example = "50") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高价格", example = "200") @RequestParam(required = false) BigDecimal maxPrice) {

        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(city)) {
            wrapper.eq("city", city);
        }
        if (StringUtils.hasText(cuisine)) {
            wrapper.eq("category", cuisine);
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
        List<Map<String, Object>> result = list.stream().map(r -> {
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
        }).limit(10).collect(Collectors.toList());

        return ApiResult.success(result);
    }
}