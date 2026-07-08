package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.FavoriteMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.CacheService;
import com.example.foodrecommend.service.RecommendService;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.utils.JwtUtils;
import io.swagger.v3.oas.annotations.Parameter;   // ← 新增 import
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 餐厅控制器
 * ==================== 核心功能 ====================
 * 1. 餐厅列表查询（全量/分页/条件筛选）
 * 2. 餐厅详情查询
 * 3. 菜品上新轮播（首页展示最新添加的餐厅）
 * 4. 排行榜数据（销量榜/好评榜）
 * 5. 季节美食趋势（折线图数据）
 * 6. 城市/菜系列表（搜索筛选选项）
 * 7. 美食地图数据（附近餐厅坐标）
 * 8. 快捷推荐（多条件组合筛选）
 */
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {
    /**
     * 餐厅数据访问层
     */
    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private RecommendService recommendService;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private CacheService cacheService;

    private static final Logger log = LoggerFactory.getLogger(RestaurantController.class);

    /**
     * 缓存键常量
     */
    private static final String CACHE_KEY_CITIES = "restaurant_cities";
    private static final String CACHE_KEY_CUISINES = "restaurant_cuisines";
    private static final String CACHE_KEY_FILTERS = "restaurant_filters";
    private static final long CACHE_TIMEOUT_HOURS = 24;

    // 接口1：获取所有餐厅列表

    /**
     *
     * @return ApiResult<List<Restaurant>> 所有餐厅列表
     */
    @GetMapping("/list")
    public ApiResult<List<Restaurant>> listAll() {
        return ApiResult.success(restaurantMapper.selectList(null));
    }

    // 接口2：分页查询餐厅（支持多城市、多菜系、价格区间、关键词筛选）

    /**
     * 分页查询餐厅列表，支持多条件组合筛选
     * 
     * 【多值参数说明】
     * - cities: 支持多个城市，用逗号分隔（如 "北京,上海"）或数组形式
     * - cuisines: 支持多个菜系，用逗号分隔（如 "川菜,粤菜"）或数组形式
     * - 后端使用 IN 查询实现多值匹配
     * 
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param cities 城市列表（逗号分隔或数组，如 "北京,上海"）
     * @param cuisines 菜系列表（逗号分隔或数组，如 "川菜,粤菜"）
     * @param keyword 关键词（匹配餐厅名称、地址、简介）
     * @param minPrice 最低人均价格
     * @param maxPrice 最高人均价格
     * @return ApiResult<Page<Restaurant>> 分页结果
     */
    @GetMapping("/page")
    public ApiResult<Page<Restaurant>> pageQuery(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") Integer pageSize,
            @Parameter(description = "城市列表（逗号分隔，如北京,上海）", example = "北京,上海") @RequestParam(required = false) List<String> cities,
            @Parameter(description = "菜系列表（逗号分隔，如川菜,粤菜）", example = "川菜,粤菜") @RequestParam(required = false) List<String> cuisines,
            @Parameter(description = "关键词", example = "火锅") @RequestParam(required = false) String keyword,
            @Parameter(description = "最低人均价格", example = "50") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高人均价格", example = "200") @RequestParam(required = false) BigDecimal maxPrice) {
        //1.创建查询条件包装器
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        //2.多城市筛选（IN 查询）
        if (cities != null && !cities.isEmpty()) {
            wrapper.in("city", cities);
        }
        //3.多菜系筛选（IN 查询），注意数据库列名为 category
        if (cuisines != null && !cuisines.isEmpty()) {
            wrapper.in("category", cuisines);
        }
        //4.关键词搜索（匹配名称、地址、简介）
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("name", keyword)
                    .or()
                    .like("address", keyword)
                    .or()
                    .like("description", keyword));
        }
        //5.最低价格筛选（大于等于）
        if (minPrice != null) {
            wrapper.ge("avg_price", minPrice);
        }
        //6.最高价格筛选（小于等于）
        if (maxPrice != null) {
            wrapper.le("avg_price", maxPrice);
        }
        //7.按评分降序排列
        wrapper.orderByDesc("rating");
        //8.创建分页对象
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        //9.执行分页查询
        restaurantMapper.selectPage(page, wrapper);
        //10.返回分页结果
        return ApiResult.success(page);
    }
    //接口3：获取餐厅详情

    /**
     *
     * @param id 餐厅ID
     * @return ApiResult<Restaurant> 餐厅详情
     */
    @GetMapping("/{id}")
    public ApiResult<Restaurant> getById(@PathVariable Long id) {
        Restaurant restaurant = restaurantMapper.selectById(id);
        if (restaurant == null) return ApiResult.error("餐厅不存在");
        return ApiResult.success(restaurant);
    }

    // 接口4：菜品上新轮播（首页）

    /**
     * 获取菜品上新数据
     * @return ApiResult<List<Map<String, Object>>> 菜品列表
     */
    @GetMapping("/new-dishes")
    public ApiResult<List<Map<String, Object>>> getNewDishes() {
        //1.查询最新6家餐厅
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("create_time").last("LIMIT 6");
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        //2.生成菜品数据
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

    // 接口5：排行榜（销量榜/好评榜）

    /**
     * 获取排行榜数据
     * @param type 排行榜类型
     * @return ApiResult<List<Map<String, Object>>> 排行榜列表
     */
    @GetMapping("/rankings")
    public ApiResult<List<Map<String, Object>>> getRankings(
            @Parameter(description = "排行榜类型：sales（销量榜）或 rating（好评榜）", example = "sales")
            @RequestParam(defaultValue = "sales") String type) {
        //1.获取所有餐厅
        List<Restaurant> all = restaurantMapper.selectList(null);
        //2.计算每个餐厅的得分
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

    // 接口6：季节美食趋势（折线图）

    /**
     * 获取季节美食趋势数据
     * @return ApiResult<Map<String, Object>> 趋势数据
     */
    @GetMapping("/seasonal-trend")
    public ApiResult<Map<String, Object>> getSeasonalTrend() {
        //1.获取所有餐厅，提取菜系
        List<Restaurant> all = restaurantMapper.selectList(null);
        Set<String> cuisines = all.stream()
                .map(Restaurant::getCuisine)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        //2.定义月份
        String[] months = {"1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"};
        //3.定义各菜系的季节性权重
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
        //4.生成各菜系的趋势数据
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
        //5.封装返回结果
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("months", months);
        result.put("series", series);
        result.put("cuisines", cuisines);
        return ApiResult.success(result);
    }

    // 接口7：获取所有城市列表

    /**
     *
     * @return ApiResult<List<String>> 城市列表
     */
    @GetMapping("/cities")
    @SuppressWarnings("unchecked")
    public ApiResult<List<String>> getCities() {
        // 尝试从缓存获取城市列表，减少数据库全表扫描
        try {
            Object cached = cacheService.getCache(CACHE_KEY_CITIES);
            if (cached != null) {
                return ApiResult.success((List<String>) cached);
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

        // 缓存城市列表，有效期24小时（城市数据不经常变化）
        try {
            cacheService.setCache(CACHE_KEY_CITIES, cities, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置城市列表失败: {}", e.getMessage());
        }
        return ApiResult.success(cities);
    }

    // 接口8：获取所有菜系列表

    /**
     *
     * @return ApiResult<List<String>> 菜系列表
     */
    @GetMapping("/cuisines")
    @SuppressWarnings("unchecked")
    public ApiResult<List<String>> getCuisines() {
        // 尝试从缓存获取菜系列表，减少数据库全表扫描
        try {
            Object cached = cacheService.getCache(CACHE_KEY_CUISINES);
            if (cached != null) {
                return ApiResult.success((List<String>) cached);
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

        // 缓存菜系列表，有效期24小时（菜系数据不经常变化）
        try {
            cacheService.setCache(CACHE_KEY_CUISINES, cuisines, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置菜系列表失败: {}", e.getMessage());
        }
        return ApiResult.success(cuisines);
    }

    // 接口9：月销售量TOP5

    /**
     *
     * @return ApiResult<List<Map<String, Object>>> 前 5 名餐厅列表
     */
    @GetMapping("/rankings/sales")
    public ApiResult<List<Map<String, Object>>> getSalesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Map<String, Object>> result = all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    QueryWrapper<com.example.foodrecommend.entity.Order> orderWrapper = new QueryWrapper<>();
                    orderWrapper.eq("restaurant_id", r.getId());
                    Long salesLong = orderMapper.selectCount(orderWrapper);
                    Integer sales = salesLong != null ? salesLong.intValue() : 0;
                    if (sales == 0) {
                        BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                        sales = rating.multiply(BigDecimal.valueOf(500)).intValue()
                                + (r.getId().intValue() * 37) % 1200 + 500;
                    }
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

    // 接口10：收藏量榜 TOP5

    /**
     *
     * @return ApiResult<List<Map<String, Object>>> 前 5 名餐厅列表
     */
    @GetMapping("/rankings/favorites")
    public ApiResult<List<Map<String, Object>>> getFavoritesTop5() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Map<String, Object>> result = all.stream().map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    QueryWrapper<com.example.foodrecommend.entity.Favorite> favWrapper = new QueryWrapper<>();
                    favWrapper.eq("restaurant_id", r.getId());
                    Long favLong = favoriteMapper.selectCount(favWrapper);
                    Integer favorites = favLong != null ? favLong.intValue() : 0;
                    if (favorites == 0) {
                        BigDecimal rating = r.getRating() == null ? BigDecimal.ZERO : r.getRating();
                        favorites = rating.multiply(BigDecimal.valueOf(180)).intValue()
                                + (r.getId().intValue() * 53) % 600 + 120;
                    }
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

    // 接口11：附近餐厅地图

    /**
     * 获取附近餐厅的地图坐标数据
     * @param city 城市（可选）
     * @return ApiResult<List<Map<String, Object>>> 餐厅坐标列表
     */
    @GetMapping("/nearby-map")
    public ApiResult<List<Map<String, Object>>> getNearbyMap(
            @Parameter(description = "城市", example = "北京") @RequestParam(required = false) String city) {
        //1.查询餐厅（按城市筛选）
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (city != null && !city.trim().isEmpty()) {
            wrapper.eq("city", city);
        }
        List<Restaurant> all = restaurantMapper.selectList(wrapper);
        //2.为每个餐厅生成地图坐标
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
            // 生成伪随机坐标（使用餐厅 ID 作为种子，保证每次生成的位置固定）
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

    // 接口12：获取筛选选项

    /**
     *
     * @return ApiResult<Map<String, List<String>>> 筛选选项
     */
    @GetMapping("/filters")
    @SuppressWarnings("unchecked")
    public ApiResult<Map<String, List<String>>> getFilterOptions() {
        // 尝试从缓存获取筛选选项，减少数据库全表扫描
        try {
            Object cached = cacheService.getCache(CACHE_KEY_FILTERS);
            if (cached != null) {
                return ApiResult.success((Map<String, List<String>>) cached);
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

        // 缓存筛选选项，有效期24小时
        try {
            cacheService.setCache(CACHE_KEY_FILTERS, data, CACHE_TIMEOUT_HOURS * 60);
        } catch (Exception e) {
            log.warn("Redis缓存设置筛选选项失败: {}", e.getMessage());
        }
        return ApiResult.success(data);
    }

    // 接口13： 快捷推荐接口（支持多城市、多菜系、口味、价格筛选）

    /**
     * 快捷推荐餐厅列表，支持多条件组合筛选
     * 
     * 【多值参数说明】
     * - cities: 支持多个城市，用逗号分隔（如 "北京,上海"）或数组形式
     * - cuisines: 支持多个菜系，用逗号分隔（如 "川菜,粤菜"）或数组形式
     * - 后端使用 IN 查询实现多值匹配
     * 
     * @param cities 城市列表（逗号分隔或数组，如北京,上海）
     * @param cuisines 菜系列表（逗号分隔或数组，如川菜,粤菜）
     * @param taste 口味关键词
     * @param minPrice 最低价格
     * @param maxPrice 最高价格
     * @return ApiResult<List<Map<String, Object>>> 推荐餐厅列表（最多 10 条）
     */
    @GetMapping("/quick-recommend")
    public ApiResult<List<Map<String, Object>>> quickRecommend(
            @Parameter(description = "城市列表（逗号分隔，如北京,上海）", example = "北京,上海") @RequestParam(required = false) List<String> cities,
            @Parameter(description = "菜系列表（逗号分隔，如川菜,粤菜）", example = "川菜,粤菜") @RequestParam(required = false) List<String> cuisines,
            @Parameter(description = "口味关键词", example = "麻辣") @RequestParam(required = false) String taste,
            @Parameter(description = "最低价格", example = "50") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高价格", example = "200") @RequestParam(required = false) BigDecimal maxPrice) {
        //1.创建查询条件
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        //2.多城市筛选（IN 查询）
        if (cities != null && !cities.isEmpty()) {
            wrapper.in("city", cities);
        }
        //3.多菜系筛选（IN 查询），注意数据库列名为 category
        if (cuisines != null && !cuisines.isEmpty()) {
            wrapper.in("category", cuisines);
        }
        //4.口味关键词筛选
        if (StringUtils.hasText(taste)) {
            wrapper.like("description", taste);
        }
        //5.最低价格筛选（大于等于）
        if (minPrice != null) {
            wrapper.ge("avg_price", minPrice);
        }
        //6.最高价格筛选（小于等于）
        if (maxPrice != null) {
            wrapper.le("avg_price", maxPrice);
        }
        //7.按评分降序排列
        wrapper.orderByDesc("rating");
        //8.执行查询，限制10条
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        //8.转换为前端需要的格式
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

    // 接口14：首页个性化推荐（使用新算法）
    /**
     * 获取首页个性化推荐
     * 
     * 根据用户登录状态返回不同的推荐结果：
     * - 已登录：返回混合推荐结果（UserCF + ItemCF + 用户画像）
     * - 未登录：返回热门推荐结果
     * 
     * @param request HTTP请求对象
     * @param limit 推荐数量（默认10）
     * @return ApiResult<List<Restaurant>> 推荐餐厅列表
     */
    @GetMapping("/recommend")
    public ApiResult<List<Restaurant>> getRecommendations(
            HttpServletRequest request,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = getUserIdFromRequest(request);
        
        try {
            List<Restaurant> recommendations;
            if (userId != null) {
                recommendations = recommendService.hybridRecommend(userId, limit);
            } else {
                recommendations = recommendService.getHotRecommendations(limit);
            }
            return ApiResult.success(recommendations);
        } catch (Exception e) {
            return ApiResult.success(recommendService.getHotRecommendations(limit));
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
    private Long getUserIdFromRequest(HttpServletRequest request) {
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