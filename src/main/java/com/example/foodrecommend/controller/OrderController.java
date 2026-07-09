package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.OrderService;
import com.example.foodrecommend.service.RestaurantService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 订单控制器
 * 
 * ==================== 权限要求 ====================
 * - 创建订单、查询个人订单、查询订单详情、更新订单状态：需要 user、manager、boss 角色
 * - 查询餐厅订单列表：需要 manager、boss 角色（商家管理自己餐厅的订单）
 */
@RestController
@RequestMapping("/api/orders")
@RequireRole({"user", "manager", "boss"})
public class OrderController extends BaseController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private RestaurantService restaurantService;

    /**
     * 创建订单
     */
    @PostMapping("/create")
    public ApiResult<Order> createOrder(
            @RequestParam Long restaurantId,
            @RequestParam BigDecimal totalAmount,
            @RequestParam(required = false) String remark,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Restaurant restaurant = restaurantService.findById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }

        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return ApiResult.error("订单金额必须大于0");
        }

        Order order = orderService.create(userId, restaurantId, totalAmount);
        return ApiResult.success(order);
    }

    /**
     * 获取当前用户订单列表（支持分页）
     */
    @GetMapping("/my")
    public ApiResult<Page<Map<String, Object>>> getMyOrders(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(orderService.getMyOrders(userId, pageNum, pageSize));
    }

    /**
     * 获取某个餐厅的所有订单（供餐厅管理员查看）
     */
    @GetMapping("/restaurant/{restaurantId}")
    @RequireRole({"manager", "boss"})
    public ApiResult<List<Map<String, Object>>> getRestaurantOrders(
            @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Restaurant restaurant = restaurantService.findById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }

        return ApiResult.success(orderService.getRestaurantOrders(restaurantId));
    }

    /**
     * 查询订单详情
     */
    @GetMapping("/{id}")
    public ApiResult<Map<String, Object>> getOrderById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Map<String, Object> detail = orderService.getOrderDetail(id, userId);
        if (detail == null) {
            return ApiResult.error("订单不存在或无权查看");
        }
        return ApiResult.success(detail);
    }

    /**
     * 更新订单状态
     */
    @PutMapping("/{id}/status")
    public ApiResult<String> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam Integer status,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Order order = orderService.findById(id);
        if (order == null) {
            return ApiResult.error("订单不存在");
        }

        if (!order.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此订单");
        }

        if (status < 0 || status > 3) {
            return ApiResult.error("无效的订单状态");
        }

        orderService.updateStatus(id, status);
        return ApiResult.success("订单状态更新成功");
    }
}