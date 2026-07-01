package com.example.foodrecommend.controller;

import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.UserStatsService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping("/taste")
    public ApiResult<List<Map<String, Object>>> getTastePreferences(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getTastePreferences(userId));
    }

    @GetMapping("/cuisine")
    public ApiResult<Map<String, Object>> getCuisinePreferences(
            HttpServletRequest request,
            @Parameter(description = "统计天数", example = "30") @RequestParam(value = "days", defaultValue = "30") Integer days) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getCuisinePreferences(userId, days));
    }

    @GetMapping("/consume")
    public ApiResult<Map<String, Object>> getConsumeTrend(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getConsumeTrend(userId));
    }

    @GetMapping("/expense")
    public ApiResult<List<Map<String, Object>>> getExpenseDistribution(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getExpenseDistribution(userId));
    }

    @GetMapping("/summary")
    public ApiResult<Map<String, Object>> getSummary(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getSummary(userId));
    }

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