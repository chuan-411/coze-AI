package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RecommendService;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.utils.JwtUtils;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private RecommendService recommendService;

    @Autowired
    private JwtUtils jwtUtils;

    @GetMapping("/list")
    public ApiResult<List<Restaurant>> listAll() {
        return ApiResult.success(restaurantService.listAll());
    }

    @GetMapping("/page")
    public ApiResult<Page<Restaurant>> pageQuery(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") Integer pageSize,
            @Parameter(description = "城市列表（逗号分隔，如北京,上海）", example = "北京,上海") @RequestParam(required = false) List<String> cities,
            @Parameter(description = "菜系列表（逗号分隔，如川菜,粤菜）", example = "川菜,粤菜") @RequestParam(required = false) List<String> cuisines,
            @Parameter(description = "关键词", example = "火锅") @RequestParam(required = false) String keyword,
            @Parameter(description = "最低人均价格", example = "50") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高人均价格", example = "200") @RequestParam(required = false) BigDecimal maxPrice) {
        Page<Restaurant> page = restaurantService.pageQuery(pageNum, pageSize, cities, cuisines, keyword, minPrice, maxPrice);
        return ApiResult.success(page);
    }

    @GetMapping("/{id}")
    public ApiResult<Restaurant> getById(@PathVariable Long id) {
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }
        return ApiResult.success(restaurant);
    }

    @GetMapping("/new-dishes")
    public ApiResult<List<Map<String, Object>>> getNewDishes() {
        return ApiResult.success(restaurantService.getNewDishes(6));
    }

    @GetMapping("/rankings")
    public ApiResult<List<Map<String, Object>>> getRankings(
            @Parameter(description = "排行榜类型：sales（销量榜）或 rating（好评榜）", example = "sales")
            @RequestParam(defaultValue = "sales") String type) {
        return ApiResult.success(restaurantService.getRankings(type, 12));
    }

    @GetMapping("/seasonal-trend")
    public ApiResult<Map<String, Object>> getSeasonalTrend() {
        return ApiResult.success(restaurantService.getSeasonalTrend());
    }

    @GetMapping("/cities")
    public ApiResult<List<String>> getCities() {
        return ApiResult.success(restaurantService.getAllCities());
    }

    @GetMapping("/cuisines")
    public ApiResult<List<String>> getCuisines() {
        return ApiResult.success(restaurantService.getAllCuisines());
    }

    @GetMapping("/rankings/sales")
    public ApiResult<List<Map<String, Object>>> getSalesTop5() {
        return ApiResult.success(restaurantService.getSalesTop5());
    }

    @GetMapping("/rankings/favorites")
    public ApiResult<List<Map<String, Object>>> getFavoritesTop5() {
        return ApiResult.success(restaurantService.getFavoritesTop5());
    }

    @GetMapping("/nearby-map")
    public ApiResult<List<Map<String, Object>>> getNearbyMap(
            @Parameter(description = "城市", example = "北京") @RequestParam(required = false) String city) {
        return ApiResult.success(restaurantService.getNearbyMap(city));
    }

    @GetMapping("/filters")
    public ApiResult<Map<String, List<String>>> getFilterOptions() {
        return ApiResult.success(restaurantService.getFilterOptions());
    }

    @GetMapping("/quick-recommend")
    public ApiResult<List<Map<String, Object>>> quickRecommend(
            @Parameter(description = "城市列表（逗号分隔，如北京,上海）", example = "北京,上海") @RequestParam(required = false) List<String> cities,
            @Parameter(description = "菜系列表（逗号分隔，如川菜,粤菜）", example = "川菜,粤菜") @RequestParam(required = false) List<String> cuisines,
            @Parameter(description = "口味关键词", example = "麻辣") @RequestParam(required = false) String taste,
            @Parameter(description = "最低价格", example = "50") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高价格", example = "200") @RequestParam(required = false) BigDecimal maxPrice) {
        return ApiResult.success(restaurantService.quickRecommend(cities, cuisines, taste, minPrice, maxPrice, 10));
    }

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