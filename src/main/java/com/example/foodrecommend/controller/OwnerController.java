package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.OwnerService;
import com.example.foodrecommend.service.RestaurantService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 商户控制器
 * 提供餐厅老板对自己店铺的管理功能，包括：
 * - 店铺的增删改查、绑定/解绑、营业状态切换、营业时间设置
 * - 查看店铺的反馈并回复
 * - 查看和管理店铺的预约
 * - 店铺经营数据统计（概览、收入趋势、菜品排行、订单趋势、客户统计）
 *
 * 所有接口均要求当前用户具有 "boss" 角色，由 @RequireRole 注解统一控制权限。
 */
@RestController
@RequestMapping("/api/owner")
@RequireRole({"boss"})
public class OwnerController extends BaseController {

    @Autowired
    private OwnerService ownerService;

    @Autowired
    private RestaurantService restaurantService;

    /**
     * 获取当前商家拥有的所有餐厅列表
     */
    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> getMyRestaurants(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getMyRestaurants(userId));
    }

    /**
     * 根据ID获取某个餐厅的详细信息
     */
    @GetMapping("/restaurant/{id}")
    public ApiResult<Restaurant> getRestaurantById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权查看此店铺");
        }
        return ApiResult.success(restaurant);
    }

    /**
     * 创建新餐厅
     */
    @PostMapping("/restaurant")
    public ApiResult<String> createRestaurant(@RequestBody Restaurant restaurant, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        restaurant.setUserId(userId);
        restaurantService.create(restaurant);
        return ApiResult.success("店铺创建成功");
    }

    /**
     * 更新餐厅信息
     */
    @PutMapping("/restaurant/{id}")
    public ApiResult<String> updateRestaurant(@PathVariable Long id, @RequestBody Restaurant restaurant, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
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

    /**
     * 删除餐厅
     */
    @DeleteMapping("/restaurant/{id}")
    public ApiResult<String> deleteRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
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

    /**
     * 解绑餐厅
     */
    @PutMapping("/restaurant/{id}/unbind")
    public ApiResult<String> unbindRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权解绑此店铺");
        }
        ownerService.unbindRestaurant(id);
        return ApiResult.success("解绑成功，店铺已解除绑定");
    }

    /**
     * 切换餐厅营业状态（开启/关闭）
     */
    @PutMapping("/restaurant/{id}/status")
    public ApiResult<String> toggleBusinessStatus(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        ownerService.toggleBusinessStatus(id);
        restaurant = restaurantService.findById(id);
        return ApiResult.success(restaurant.getBusinessStatus() == 1 ? "店铺已开启营业" : "店铺已关闭营业");
    }

    /**
     * 更新营业时间
     */
    @PutMapping("/restaurant/{id}/hours")
    public ApiResult<String> updateBusinessHours(
            @PathVariable Long id,
            @RequestParam String openTime,
            @RequestParam String closeTime,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        ownerService.updateBusinessHours(id, openTime, closeTime);
        return ApiResult.success("营业时间更新成功");
    }

    /**
     * 获取所有未绑定拥有者的餐厅列表（用于商家选择并绑定自己的店铺）
     */
    @GetMapping("/unbound")
    public ApiResult<List<Restaurant>> getUnboundRestaurants(HttpServletRequest request) {
        return ApiResult.success(ownerService.getUnboundRestaurants());
    }

    /**
     * 绑定一个未绑定的餐厅到当前用户
     */
    @PostMapping("/bind/{restaurantId}")
    public ApiResult<String> bindRestaurant(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        try {
            ownerService.bindRestaurant(restaurantId, userId);
            return ApiResult.success("绑定成功");
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 获取当前用户所有餐厅收到的反馈列表
     */
    @GetMapping("/feedbacks")
    public ApiResult<List<Map<String, Object>>> getMyFeedbacks(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getMyFeedbacks(userId));
    }

    /**
     * 回复反馈
     */
    @PutMapping("/feedback/{id}/reply")
    public ApiResult<String> replyFeedback(
            @PathVariable Long id,
            @Parameter(description = "回复内容", example = "感谢反馈，我们会改进") @RequestParam String reply,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        try {
            ownerService.replyFeedback(id, userId, reply);
            return ApiResult.success("回复成功");
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 获取当前用户所有餐厅的预约列表（含用户名）
     */
    @GetMapping("/reservations")
    public ApiResult<List<Map<String, Object>>> getMyReservations(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getMyReservations(userId));
    }

    /**
     * 更新预约状态
     */
    @PutMapping("/reservation/{id}/status")
    public ApiResult<String> updateReservationStatus(@PathVariable Long id, @RequestParam Integer status, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        try {
            ownerService.updateReservationStatus(id, userId, status);
            return ApiResult.success("预约状态更新成功");
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 获取经营概览数据（今日/昨日订单、收入增长、总客户、回头客等）
     */
    @GetMapping("/stats/overview")
    public ApiResult<Map<String, Object>> getStatsOverview(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getStatsOverview(userId));
    }

    /**
     * 获取收入趋势
     *
     * @param period 周期：day 表示最近7天，week 表示最近4周，month 表示最近6个月
     */
    @GetMapping("/stats/revenue-trend")
    public ApiResult<Map<String, Object>> getRevenueTrend(
            @Parameter(description = "周期：day/week/month", example = "day") @RequestParam(defaultValue = "day") String period,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getRevenueTrend(userId, period));
    }

    /**
     * 获取热销菜品排行
     */
    @GetMapping("/stats/top-dishes")
    public ApiResult<List<Map<String, Object>>> getTopDishes(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getTopDishes(userId));
    }

    /**
     * 获取订单趋势
     */
    @GetMapping("/stats/order-trend")
    public ApiResult<Map<String, Object>> getOrderTrend(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getOrderTrend(userId));
    }

    /**
     * 获取客户统计
     */
    @GetMapping("/stats/customer-stats")
    public ApiResult<Map<String, Object>> getCustomerStats(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(ownerService.getCustomerStats(userId));
    }
}