package com.example.foodrecommend.controller;

import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.UserStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user/stats")
public class UserStatsController {

    @Autowired
    private UserStatsService userStatsService;

    // 口味偏好数据（环形图）
    @GetMapping("/taste")
    public ApiResult<List<Map<String, Object>>> getTastePreferences(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(userStatsService.getTastePreferences(userId));
    }

    // 菜系偏好（雷达图）
    @GetMapping("/cuisine")
    public ApiResult<Map<String, Object>> getCuisinePreferences(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(userStatsService.getCuisinePreferences(userId));
    }

    // 消费频次趋势（折线图）
    @GetMapping("/consume")
    public ApiResult<Map<String, Object>> getConsumeTrend(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(userStatsService.getConsumeTrend(userId));
    }

    // 开销分布（环形图）
    @GetMapping("/expense")
    public ApiResult<List<Map<String, Object>>> getExpenseDistribution(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(userStatsService.getExpenseDistribution(userId));
    }

    // 汇总数据
    @GetMapping("/summary")
    public ApiResult<Map<String, Object>> getSummary(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResult.success(userStatsService.getSummary(userId));
    }

    // 从 Token 中获取用户 ID
    private Long getUserId(HttpServletRequest request) {
        // TODO: 从 Authorization header 解析 JWT token 获取 userId
        // 示例：暂时返回 1 用于测试
        return 1L;
    }
    // ===== 获取口味-菜系映射表 =====
    @GetMapping("/flavor-cuisine-map")
    public ApiResult<Map<String, List<String>>> getFlavorCuisineMap() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("辣", Arrays.asList("川菜", "湘菜", "赣菜"));
        map.put("麻辣", Arrays.asList("火锅", "麻辣烫", "麻辣香锅"));
        map.put("甜", Arrays.asList("浙菜", "本帮菜", "甜品", "苏菜"));
        map.put("清淡", Arrays.asList("粤菜", "闽菜", "海南菜"));
        map.put("咸鲜", Arrays.asList("北京菜", "鲁菜", "天津菜", "东北菜", "徽菜"));
        map.put("酸", Arrays.asList("东南亚菜", "云贵菜"));
        map.put("西餐", Arrays.asList("西餐", "披萨", "牛排", "意餐"));
        map.put("日料", Arrays.asList("日料", "寿司", "刺身"));
        map.put("西北", Arrays.asList("西北菜", "新疆菜", "兰州拉面"));
        map.put("小吃", Arrays.asList("小吃", "茶餐厅", "港式"));
        return ApiResult.success(map);
    }
}