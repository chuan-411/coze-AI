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
import com.example.foodrecommend.utils.JwtUtils;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.service.NoticeService;
import java.util.*;
import java.util.stream.Collectors;
/**
 * 管理员后台控制器
 * 提供系统管理功能，包括用户管理（审核、角色变更、删除）、餐厅管理、评论管理、订单管理、
 * 公告管理以及统计信息查询。
 * 所有接口均要求当前用户具有 "manager" 角色，由 @RequireRole 注解统一控制权限。
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole({"manager"})
public class AdminController {

    @Autowired
    private UserService userService;  //用户服务
    @Autowired
    private NoticeService noticeService;  //公告服务
    @Autowired
    private RestaurantService restaurantService;  //餐厅服务

    @Autowired
    private ReviewService reviewService;  //评论服务

    @Autowired
    private OrderService orderService;  //订单服务
    @Autowired
    private OrderMapper orderMapper;  //订单数据访问对象（用于直接查询）
    @Autowired
    private UserMapper userMapper;  //用户数据访问对象（批量查询用户名）
    @Autowired
    private RestaurantMapper restaurantMapper;  //餐厅数据访问对象（批量查询餐厅）
    @Autowired
    private JwtUtils jwtUtils;  // JWT工具类（解析Token中的用户ID）
    // ===== 获取当前登录用户ID（从请求头 Authorization 中解析） =====
    private Long getCurrentUserId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未登录或Token无效");
        }
        String token = authHeader.substring(7);
        Long userId = jwtUtils.getUserIdFromToken(token);
        if (userId == null) {
            throw new RuntimeException("Token解析失败");
        }
        return userId;
    }
    // ======================== 用户管理 ========================

    //接口1：获取用户列表
    /**
     *
     * @param status 审核状态（可选，如 "pending", "approved", "rejected"）
     * @return ApiResult<List<User>> 用户列表（不含密码）
     */
    @GetMapping("/users")
    public ApiResult<List<User>> listUsers(
            @RequestParam(required = false) String status) {
        List<User> users;
        if (status != null && !status.isEmpty()) {
            // 使用正确的方法名，并传入分页参数（page=1, size=999）
            users = userService.listUsersByAuditStatus(status, 1, 999);
        } else {
            users = userService.listAll();
        }
        // 脱敏处理：移除密码字段
        users.forEach(user -> user.setPassword(null));
        return ApiResult.success(users);
    }
    // 接口2：审核用户接口

    /**
     *
     * @param id 用户ID
     * @param status 审核结果
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/users/{id}/audit")
    public ApiResult<String> auditUser(
            @PathVariable Long id,
            @RequestParam String status) {   // 期望值：approved 或 rejected
        userService.updateAuditStatus(id, status);
        return ApiResult.success("审核操作成功");
    }
    // 接口3：更新用户角色

    /**
     * 包含自我保护逻辑：禁止当前管理员将自己的角色从 "manager" 降级为其他角色。
     * @param id 目标用户ID
     * @param role 新角色
     * @param request HTTP请求（获取当前管理员ID ）
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/users/{id}/role")
    public ApiResult<String> updateUserRole(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id,
            @Parameter(description = "新角色", example = "manager") @RequestParam String role,
            HttpServletRequest request) {
        // 1.获取当前登录的管理员ID
        Long currentUserId = getCurrentUserId(request);

        // 2.检查是否在修改自己的角色
        if (currentUserId.equals(id)) {
            User currentUser = userService.findById(id);
            if (currentUser == null) {
                return ApiResult.error("用户不存在");
            }
            // 如果自己是管理员，且试图将自己改为非管理员，则拒绝
            if ("manager".equals(currentUser.getRole()) && !"manager".equals(role)) {
                return ApiResult.error("不能将自己的管理员角色降级");
            }

        }

        // 3.调用服务层（已包含“最后一个管理员不能降级”的全局校验）
        userService.updateUserRole(id, role);
        return ApiResult.success("角色更新成功");
    }

    // 接口4：删除用户

    /**
     *
     * @param id 目标用户ID
     * @param request HTTP请求
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/users/{id}")
    public ApiResult<String> deleteUser(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id,
            HttpServletRequest request) {
        Long currentUserId = getCurrentUserId(request);
        if (currentUserId.equals(id)) {
            return ApiResult.error("不能删除自己");
        }
        userService.deleteUser(id);
        return ApiResult.success("删除成功");
    }

    // ======================== 餐厅管理 ========================
    //接口1：获取所有餐厅列表
    /**
     * @return ApiResult<List<Restaurant>> 餐厅列表
     */
    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> listRestaurants() {
        return ApiResult.success(restaurantService.listAll());
    }
    //接口2：创建新餐厅

    /**
     *
     * @param restaurant 餐厅实体
     * @return ApiResult<String> 操作结果
     */
    @PostMapping("/restaurants")
    public ApiResult<String> createRestaurant(@RequestBody Restaurant restaurant) {
        restaurantService.create(restaurant);
        return ApiResult.success("餐厅添加成功");
    }
    //接口3：更新餐厅信息

    /**
     *
     * @param id 餐厅ID
     * @param restaurant 更新的餐厅数据
     * @return ApiResult<String> 操作结果
     */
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
    //接口4：删除餐厅

    /**
     *
     * @param id 餐厅ID
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/restaurants/{id}")
    public ApiResult<String> deleteRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long id) {
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) return ApiResult.error("餐厅不存在");
        restaurantService.delete(id);
        return ApiResult.success("删除成功");
    }

    // ======================== 评论管理 ========================
    //接口1：获取所有评论
    /**
     * 获取所有评论（含详细信息，如用户、餐厅等，通过 DTO 返回）
     * @return ApiResult<List<ReviewDTO>> 评论详情列表
     */
    @GetMapping("/reviews")
    public ApiResult<List<ReviewDTO>> listReviews() {
        return ApiResult.success(reviewService.listAllWithDetails());
    }
    //接口2：删除评论

    /**
     *
     * @param id 评论ID
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/reviews/{id}")
    public ApiResult<String> deleteReview(
            @Parameter(description = "评论ID", example = "1") @PathVariable Long id) {
        reviewService.delete(id);
        return ApiResult.success("评论已删除");
    }

    // ======================== 订单管理 ========================
    //接口1：获取所有订单
    /**
     * 获取所有订单（包含用户名和餐厅名）
     * @return ApiResult<List<Map<String, Object>>> 订单详情列表
     */
    @GetMapping("/orders")
    public ApiResult<List<Map<String, Object>>> listOrders() {
        List<Order> orders = orderMapper.selectList(null);
        //提取用户ID
        List<Long> userIds = orders.stream()
                .map(Order::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        //提取餐厅ID
        List<Long> restaurantIds = orders.stream()
                .map(Order::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        //批量查询用户名
        Map<Long, String> userNameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            users.forEach(u -> userNameMap.put(u.getId(), u.getUsername()));
        }
        //批量查询餐厅名
        Map<Long, String> restaurantNameMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            restaurants.forEach(r -> restaurantNameMap.put(r.getId(), r.getName()));
        }
        //组装结果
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
    //接口2：更新订单状态

    /**
     *
     * @param id 订单ID
     * @param status 新状态
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/orders/{id}/status")
    public ApiResult<String> updateOrderStatus(
            @Parameter(description = "订单ID", example = "1") @PathVariable Long id,
            @Parameter(description = "订单状态：0-待处理，1-已接单，2-已完成，3-已取消", example = "1") @RequestParam Integer status) {
        orderService.updateStatus(id, status);
        return ApiResult.success("状态更新成功");
    }
    //接口3：删除订单

    /**
     *
     * @param id 订单id
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/orders/{id}")
    public ApiResult<String> deleteOrder(
            @Parameter(description = "订单ID", example = "1") @PathVariable Long id) {
        orderService.delete(id);
        return ApiResult.success("订单已删除");
    }

    // ======================== 公告管理 ========================
    //接口1：获取所有公告
    /**
     *
     * @return ApiResult<List<Notice>> 公告列表
     */
    @GetMapping("/notices")
    public ApiResult<List<Notice>> listNotices() {
        return ApiResult.success(noticeService.listAll());
    }
    //接口2：发布新公告

    /**
     *
     * @param notice 公告实体
     * @return ApiResult<String> 操作结果
     */
    @PostMapping("/notices")
    public ApiResult<String> createNotice(@RequestBody Notice notice) {
        noticeService.create(notice);
        return ApiResult.success("公告发布成功");
    }
    //接口3：更新公告

    /**
     *
     * @param id 公告ID
     * @param notice 更新数据
     * @return  ApiResult<String> 操作结果
     */
    @PutMapping("/notices/{id}")
    public ApiResult<String> updateNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id,
            @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.update(notice);
        return ApiResult.success("公告更新成功");
    }
    //接口4：删除公告

    /**
     *
     * @param id 公告ID
     * @return  ApiResult<String> 操作结果
     */
    @DeleteMapping("/notices/{id}")
    public ApiResult<String> deleteNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id) {
        noticeService.delete(id);
        return ApiResult.success("公告已删除");
    }

    // ======================== 统计信息 ========================
    //接口1：获取系统统计信息
    /**
     * 获取系统统计信息（用户数、餐厅数、订单数、评论数）
     *
     * @return ApiResult<Map<String, Long>> 统计键值对
     */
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