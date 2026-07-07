package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.NoticeMapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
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
    private ReviewMapper reviewMapper;  //评论数据访问对象（用于分页查询）
    @Autowired
    private NoticeMapper noticeMapper;  //公告数据访问对象（用于分页查询）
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

    //接口1：获取用户列表（支持分页）
    /**
     * 获取用户列表（支持分页和状态筛选）
     * 
     * @param status 审核状态（可选，如 "pending", "approved", "rejected"）
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<User>> 分页用户列表（不含密码）
     */
    @GetMapping("/users")
    public ApiResult<Page<User>> listUsers(
            @RequestParam(required = false) String status,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        List<User> users;
        long total;
        
        if (status != null && !status.isEmpty()) {
            users = userService.listUsersByAuditStatus(status, pageNum, pageSize);
            total = userService.countByAuditStatus(status);
        } else {
            users = userService.listAll(pageNum, pageSize);
            total = userService.countAll();
        }
        users.forEach(user -> user.setPassword(null));
        page.setRecords(users);
        page.setTotal(total);
        return ApiResult.success(page);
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
    //接口1：获取所有餐厅列表（支持分页）
    /**
     * 获取餐厅列表（支持分页）
     * 
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Restaurant>> 分页餐厅列表
     */
    @GetMapping("/restaurants")
    public ApiResult<Page<Restaurant>> listRestaurants(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Restaurant> page = new Page<>(pageNum, pageSize);
        restaurantMapper.selectPage(page, new QueryWrapper<Restaurant>().orderByDesc("create_time"));
        return ApiResult.success(page);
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
    //接口1：获取所有评论（支持分页）
    /**
     * 获取所有评论（含详细信息，如用户、餐厅等，通过 DTO 返回，支持分页）
     * 
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<ReviewDTO>> 分页评论详情列表
     */
    @GetMapping("/reviews")
    public ApiResult<Page<ReviewDTO>> listReviews(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        // 分页查询评论
        Page<Review> page = new Page<>(pageNum, pageSize);
        reviewMapper.selectPage(page, new QueryWrapper<Review>().orderByDesc("create_time"));
        List<Review> reviews = page.getRecords();
        
        if (reviews.isEmpty()) {
            Page<ReviewDTO> resultPage = new Page<>();
            resultPage.setRecords(new ArrayList<>());
            resultPage.setTotal(0);
            return ApiResult.success(resultPage);
        }
        
        // 批量查询用户和餐厅
        List<Long> userIds = reviews.stream().map(Review::getUserId).distinct().collect(Collectors.toList());
        List<Long> restaurantIds = reviews.stream().map(Review::getRestaurantId).distinct().collect(Collectors.toList());
        
        // 必须使用 final 变量，因为 Lambda 表达式中引用的局部变量必须是 final 或 effectively final
        final Map<Long, String> userMap;
        if (!userIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getUsername));
        } else {
            userMap = new HashMap<>();
        }
        
        final Map<Long, String> restaurantMap;
        if (!restaurantIds.isEmpty()) {
            restaurantMap = restaurantMapper.selectBatchIds(restaurantIds).stream()
                    .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));
        } else {
            restaurantMap = new HashMap<>();
        }
        
        // 组装DTO
        List<ReviewDTO> dtoList = reviews.stream().map(review -> {
            ReviewDTO dto = new ReviewDTO();
            dto.setId(review.getId());
            dto.setUsername(userMap.getOrDefault(review.getUserId(), "未知用户"));
            dto.setRestaurantName(restaurantMap.getOrDefault(review.getRestaurantId(), "未知餐厅"));
            dto.setRating(review.getRating());
            dto.setComment(review.getComment());
            dto.setCreateTime(review.getCreateTime());
            return dto;
        }).collect(Collectors.toList());
        
        Page<ReviewDTO> resultPage = new Page<>();
        resultPage.setRecords(dtoList);
        resultPage.setTotal(page.getTotal());
        resultPage.setCurrent(page.getCurrent());
        resultPage.setSize(page.getSize());
        resultPage.setPages(page.getPages());
        
        return ApiResult.success(resultPage);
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
    //接口1：获取所有订单（支持分页）
    /**
     * 获取所有订单（包含用户名和餐厅名，支持分页）
     * 
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Map<String, Object>>> 分页订单详情列表
     */
    @GetMapping("/orders")
    public ApiResult<Page<Map<String, Object>>> listOrders(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        // 分页查询订单
        Page<Order> page = new Page<>(pageNum, pageSize);
        orderMapper.selectPage(page, new QueryWrapper<Order>().orderByDesc("create_time"));
        List<Order> orders = page.getRecords();
        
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
        
        // 组装分页结果
        Page<Map<String, Object>> resultPage = new Page<>();
        resultPage.setRecords(result);
        resultPage.setTotal(page.getTotal());
        resultPage.setCurrent(page.getCurrent());
        resultPage.setSize(page.getSize());
        resultPage.setPages(page.getPages());

        return ApiResult.success(resultPage);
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
    //接口1：获取所有公告（支持分页）
    /**
     * 获取所有公告（支持分页）
     * 
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Notice>> 分页公告列表
     */
    @GetMapping("/notices")
    public ApiResult<Page<Notice>> listNotices(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Notice> page = new Page<>(pageNum, pageSize);
        noticeMapper.selectPage(page, new QueryWrapper<Notice>().orderByDesc("create_time"));
        return ApiResult.success(page);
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