package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/owner")
@RequireRole({"boss"})
public class OwnerController {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private JwtUtils jwtUtils;

    // ✅ 获取当前商家的所有店铺（列表）
    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> getMyRestaurants(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        return ApiResult.success(restaurants);
    }

    // ✅ 获取单个店铺详情
    @GetMapping("/restaurant/{id}")
    public ApiResult<Restaurant> getRestaurantById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权查看此店铺");
        }
        return ApiResult.success(restaurant);
    }

    // ✅ 创建店铺
    @PostMapping("/restaurant")
    public ApiResult<String> createRestaurant(
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        restaurant.setUserId(userId);
        restaurantService.create(restaurant);
        return ApiResult.success("店铺创建成功");
    }

    // ✅ 更新店铺
    @PutMapping("/restaurant/{id}")
    public ApiResult<String> updateRestaurant(
            @PathVariable Long id,
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!exist.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        restaurant.setId(id);
        restaurant.setUserId(userId);
        restaurantService.update(restaurant);
        return ApiResult.success("店铺更新成功");
    }

    // ✅ 删除店铺
    @DeleteMapping("/restaurant/{id}")
    public ApiResult<String> deleteRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权删除此店铺");
        }
        restaurantService.delete(id);
        return ApiResult.success("店铺删除成功");
    }

    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return jwtUtils.getUserIdFromToken(token);
    }
}