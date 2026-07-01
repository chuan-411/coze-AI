package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.ReviewDTO;
import com.example.foodrecommend.service.OrderService;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.service.ReviewService;
import com.example.foodrecommend.service.UserService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.service.NoticeService;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequireRole({"manager"})
public class AdminController {

    @Autowired
    private UserService userService;
    @Autowired
    private NoticeService noticeService;
    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private RestaurantMapper restaurantMapper;

    // ===== 用户管理 =====
    @GetMapping("/users")
    public ApiResult<List<User>> listUsers() {
        List<User> users = userService.listAll();
        users.forEach(user -> user.setPassword(null));
        return ApiResult.success(users);
    }

    @PutMapping("/users/{id}/role")
    public ApiResult<String> updateUserRole(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id,
            @Parameter(description = "新角色", example = "manager") @RequestParam String role) {
        User user = userService.findById(id);
        if (user == null) return ApiResult.error("用户不存在");
        userService.updateUserRole(id, role);
        return ApiResult.success("角色更新成功");
    }

    @DeleteMapping("/users/{id}")
    public ApiResult<String> deleteUser(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id) {
        userService.deleteUser(id);
        return ApiResult.success("删除成功");
    }

    // ===== 餐厅管理 =====
    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> listRestaurants() {
        return ApiResult.success(restaurantService.listAll());
    }

    @PostMapping("/restaurants")
    public ApiResult<String> createRestaurant(@RequestBody Restaurant restaurant) {
        restaurantService.create(restaurant);
        return ApiResult.success("餐厅添加成功");
    }

    @PutMapping("/restaurants/{id}")
    public ApiResult<String> updateRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long id,
            @RequestBody Restaurant restaurant) {
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) return ApiResult.error("餐厅不存在");
        restaurant.setId(id);
        restaurantService.update(restaurant);
        return ApiResult.success("更新成功");
    }

    @DeleteMapping("/restaurants/{id}")
    public ApiResult<String> deleteRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long id) {
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) return ApiResult.error("餐厅不存在");
        restaurantService.delete(id);
        return ApiResult.success("删除成功");
    }

    // ===== 评论管理 =====
    @GetMapping("/reviews")
    public ApiResult<List<ReviewDTO>> listReviews() {
        return ApiResult.success(reviewService.listAllWithDetails());
    }

    @DeleteMapping("/reviews/{id}")
    public ApiResult<String> deleteReview(
            @Parameter(description = "评论ID", example = "1") @PathVariable Long id) {
        reviewService.delete(id);
        return ApiResult.success("评论已删除");
    }

    // ===== 订单管理 =====
    @GetMapping("/orders")
    public ApiResult<List<Map<String, Object>>> listOrders() {
        List<Order> orders = orderMapper.selectList(null);
        
        List<Long> userIds = orders.stream()
                .map(Order::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        
        List<Long> restaurantIds = orders.stream()
                .map(Order::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        
        Map<Long, String> userNameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            users.forEach(u -> userNameMap.put(u.getId(), u.getUsername()));
        }
        
        Map<Long, String> restaurantNameMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            restaurants.forEach(r -> restaurantNameMap.put(r.getId(), r.getName()));
        }
        
        List<Map<String, Object>> result = orders.stream().map(order -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("userId", order.getUserId());
            map.put("username", userNameMap.get(order.getUserId()));
            map.put("restaurantId", order.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(order.getRestaurantId()));
            map.put("totalAmount", order.getTotalAmount());
            map.put("status", order.getStatus());
            map.put("createTime", order.getCreateTime());
            map.put("updateTime", order.getUpdateTime());
            return map;
        }).collect(Collectors.toList());
        
        return ApiResult.success(result);
    }

    @PutMapping("/orders/{id}/status")
    public ApiResult<String> updateOrderStatus(
            @Parameter(description = "订单ID", example = "1") @PathVariable Long id,
            @Parameter(description = "订单状态：0-待处理，1-已接单，2-已完成，3-已取消", example = "1") @RequestParam Integer status) {
        orderService.updateStatus(id, status);
        return ApiResult.success("状态更新成功");
    }

    @DeleteMapping("/orders/{id}")
    public ApiResult<String> deleteOrder(
            @Parameter(description = "订单ID", example = "1") @PathVariable Long id) {
        orderService.delete(id);
        return ApiResult.success("订单已删除");
    }

    // ===== 公告管理 =====
    @GetMapping("/notices")
    public ApiResult<List<Notice>> listNotices() {
        return ApiResult.success(noticeService.listAll());
    }

    @PostMapping("/notices")
    public ApiResult<String> createNotice(@RequestBody Notice notice) {
        noticeService.create(notice);
        return ApiResult.success("公告发布成功");
    }

    @PutMapping("/notices/{id}")
    public ApiResult<String> updateNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id,
            @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.update(notice);
        return ApiResult.success("公告更新成功");
    }

    @DeleteMapping("/notices/{id}")
    public ApiResult<String> deleteNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id) {
        noticeService.delete(id);
        return ApiResult.success("公告已删除");
    }

    // ===== 统计 =====
    @GetMapping("/stats")
    public ApiResult<Map<String, Long>> getStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("users", userService.count());
        stats.put("restaurants", restaurantService.count());
        stats.put("orders", orderService.count());
        stats.put("reviews", reviewService.count());
        return ApiResult.success(stats);
    }
}