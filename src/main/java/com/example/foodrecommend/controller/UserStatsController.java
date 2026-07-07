package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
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
/**
 * 用户个人统计控制器
 * 提供当前登录用户的口味偏好、菜系偏好、消费趋势、支出分布、个人概览等数据统计接口。
 * 所有接口均需用户登录，通过 HttpServletRequest 中的 userId 属性识别当前用户。
 * 数据来源于用户的订单、收藏、浏览等行为（由 UserStatsService 提供）。
 *
 * 注意：该控制器主要服务于前端“个人中心”或“数据分析”模块，为用户提供消费行为画像。
 *
 */
@RestController
@RequestMapping("/api/user/stats")
@RequireRole({"user", "manager", "boss"})
public class UserStatsController {

    @Autowired
    private UserStatsService userStatsService;  //用户统计服务层
    //提取当前用户ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    //接口1：获取用户的口味偏好数据

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<List<Map<String, Object>>> 口味偏好列表
     */
    @GetMapping("/taste")
    public ApiResult<List<Map<String, Object>>> getTastePreferences(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getTastePreferences(userId));
    }

    //接口2：获取用户的菜系偏好统计

    /**
     *
     * @param request HTTP请求
     * @param days 统计天数
     * @return ApiResult<Map<String, Object>> 菜系偏好数据
     */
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
    //接口3：获取用户的消费趋势

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<Map<String, Object>> 消费趋势数据
     */
    @GetMapping("/consume")
    public ApiResult<Map<String, Object>> getConsumeTrend(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getConsumeTrend(userId));
    }
    //接口4：获取用户的支出分布

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<List<Map<String, Object>>> 支出分布数据
     */
    @GetMapping("/expense")
    public ApiResult<List<Map<String, Object>>> getExpenseDistribution(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getExpenseDistribution(userId));
    }
    //接口5：获取用户的个人统计概览（总订单数、总消费金额、平均客单价、收藏数等）

    /**
     *
     * @param request HTTP请求
     * @return ApiResult<Map<String, Object>> 统计概览
     */
    @GetMapping("/summary")
    public ApiResult<Map<String, Object>> getSummary(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(userStatsService.getSummary(userId));
    }
    //接口6：获取“口味-菜系”映射关系

    /**
     *
     * @return ApiResult<Map<String, List<String>>> 口味到菜系的映射
     */
    @GetMapping("/flavor-cuisine-map")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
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