package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RestaurantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    @Autowired
    private RestaurantMapper restaurantMapper;
    @Autowired
    private RestaurantService restaurantService;
    // 1. 查询全部（已有）
    @GetMapping("/list")
    public ApiResult<List<Restaurant>> listAll() {
        return ApiResult.success(restaurantMapper.selectList(null));
    }

    // 2. 【新增】分页 + 条件查询（核心接口）
    @GetMapping("/page")
    public ApiResult<Page<Restaurant>> pageQuery(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "5") Integer pageSize,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) String keyword) {

        // 构建查询条件
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(city)) {
            wrapper.eq("city", city);
        }
        if (StringUtils.hasText(cuisine)) {
            // 注意：表字段是 category，对应 Java 的 cuisine
            wrapper.eq("category", cuisine);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like("name", keyword)
                    .or()
                    .like("address", keyword)
                    .or()
                    .like("description", keyword);
        }
        wrapper.orderByDesc("id");

        // 执行分页
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        restaurantMapper.selectPage(page, wrapper);

        return ApiResult.success(page);
    }

    // 3. 【新增】根据 ID 查询详情
    @GetMapping("/{id}")
    public ApiResult<Restaurant> getById(@PathVariable Long id) {
        Restaurant restaurant = restaurantMapper.selectById(id);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }
        return ApiResult.success(restaurant);
    }
    // 4. 各菜系平均价格统计（供前端 ECharts 图表使用）
    @GetMapping("/statistics/price-by-cuisine")
    public ApiResult<List<Restaurant>> getAvgPriceByCuisine() {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.select("category as cuisine, AVG(avg_price) as avgPrice")
                .groupBy("category")
                .orderByAsc("category");
        List<Restaurant> list = restaurantMapper.selectList(wrapper);
        return ApiResult.success(list);
    }
    // RestaurantController.java
    @GetMapping("/filters")
    public ApiResult<Map<String, List<String>>> getFilterOptions() {
        List<String> cities = restaurantService.getAllCities();
        List<String> cuisines = restaurantService.getAllCuisines();
        Map<String, List<String>> data = new HashMap<>();
        data.put("cities", cities);
        data.put("cuisines", cuisines);
        return ApiResult.success(data);
    }
    @PutMapping("/{id}")
    public ApiResult<String> updateRestaurant(@PathVariable Long id, @RequestBody Restaurant restaurant) {
        System.out.println("📝 收到更新请求: id=" + id);
        System.out.println("📝 category=" + restaurant.getCuisine());
        System.out.println("📝 完整 restaurant 对象: " + restaurant);
        restaurant.setId(id);
        restaurantService.update(restaurant);
        return ApiResult.success("更新成功");
    }
}