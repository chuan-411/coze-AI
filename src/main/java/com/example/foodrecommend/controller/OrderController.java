package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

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
public class OrderController {

    @Autowired
    private OrderMapper orderMapper;  //订单数据访问对象

    @Autowired
    private RestaurantMapper restaurantMapper;  //餐厅数据访问对象

    @Autowired
    private UserMapper userMapper;  //用户数据访问对象

    /**
     * 获取当前登录用户ID
     * @param request HttpServletRequest对象，包含用户ID属性
     * @return 用户ID，若未登录则返回null
     */
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //接口1；创建订单

    /**
     *
     * @param restaurantId 餐厅ID
     * @param totalAmount 订单总金额
     * @param remark 订单备注
     * @param request 获取当前用户ID
     * @return ApiResult包装的Order对象，成功时包含订单详情，失败时包含错误信息
     */
    @PostMapping("/create")
    public ApiResult<Order> createOrder(
            @RequestParam Long restaurantId,
            @RequestParam BigDecimal totalAmount,
            @RequestParam(required = false) String remark,
            HttpServletRequest request) {
        //1.获取用户ID
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.验证餐厅是否存在
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }
        //3.验证订单金额合法性
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return ApiResult.error("订单金额必须大于0");
        }
        //4.构建订单对象
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setRestaurantId(restaurantId);
        order.setTotalAmount(totalAmount);
        order.setStatus(1);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        //5.插入数据库
        orderMapper.insert(order);
        //6.返回成功结果
        return ApiResult.success(order);
    }
    //接口2：获取当前用户订单列表（分页）
    /**
     * 获取当前用户订单列表（支持分页）
     * 
     * @param request HTTP请求
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Map<String, Object>> 包含分页数据和餐厅名称的结果
     */
    @GetMapping("/my")
    public ApiResult<Map<String, Object>> getMyOrders(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.分页查询当前用户的订单，按创建时间倒序
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        Page<Order> page = new Page<>(pageNum, pageSize);
        orderMapper.selectPage(page, wrapper);
        
        List<Order> orders = page.getRecords();
        //3.提取所有不重复的餐厅ID
        List<Long> restaurantIds = orders.stream()
                .map(Order::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        //4.批量查询餐厅
        Map<Long, String> restaurantNameMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            restaurants.forEach(r -> restaurantNameMap.put(r.getId(), r.getName()));
        }
        //5.将订单对象转换为前端需要的Map结构（增加餐厅名称和状态文本）
        List<Map<String, Object>> resultList = orders.stream().map(order -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("restaurantId", order.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(order.getRestaurantId()));
            map.put("totalAmount", order.getTotalAmount());
            map.put("status", order.getStatus());
            map.put("statusText", getStatusText(order.getStatus()));
            map.put("createTime", order.getCreateTime());
            map.put("updateTime", order.getUpdateTime());
            return map;
        }).collect(Collectors.toList());

        //6.组装分页结果
        Map<String, Object> result = new HashMap<>();
        result.put("records", resultList);
        result.put("total", page.getTotal());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        result.put("pages", page.getPages());

        return ApiResult.success(result);
    }
    //接口3：获取某个餐厅的所有订单（供餐厅管理员查看）

    /**
     *
     * @param restaurantId 餐厅ID
     * @param request HTTP请求
     * @return ApiResult 包含订单列表，每个订单附带下单用户名
     */
    @GetMapping("/restaurant/{restaurantId}")
    @RequireRole({"manager", "boss"})
    public ApiResult<List<Map<String, Object>>> getRestaurantOrders(
            @PathVariable Long restaurantId,
            HttpServletRequest request) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.验证餐厅是否存在
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }
        //3.查询餐厅所有订单
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        List<Order> orders = orderMapper.selectList(wrapper);
        //4.提取所有用户ID，批量查询用户名
        List<Long> userIds = orders.stream()
                .map(Order::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> userNameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            users.forEach(u -> userNameMap.put(u.getId(), u.getUsername()));
        }
        //5.组装结果
        List<Map<String, Object>> result = orders.stream().map(order -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("userId", order.getUserId());
            map.put("username", userNameMap.get(order.getUserId()));
            map.put("totalAmount", order.getTotalAmount());
            map.put("status", order.getStatus());
            map.put("statusText", getStatusText(order.getStatus()));
            map.put("createTime", order.getCreateTime());
            map.put("updateTime", order.getUpdateTime());
            return map;
        }).collect(Collectors.toList());

        return ApiResult.success(result);
    }
    //接口4：查询订单详情

    /**
     *
     * @param id 订单ID
     * @param request HTTP请求
     * @return ApiResult 包含订单详情（含餐厅名称和地址）
     */
    @GetMapping("/{id}")
    public ApiResult<Map<String, Object>> getOrderById(
            @PathVariable Long id,
            HttpServletRequest request) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.查询订单
        Order order = orderMapper.selectById(id);
        if (order == null) {
            return ApiResult.error("订单不存在");
        }
        //3.权限校验 - 只能看自己的订单
        if (!order.getUserId().equals(userId)) {
            return ApiResult.error("无权查看此订单");
        }
        //4.查询餐厅信息
        Map<String, Object> result = new HashMap<>();
        result.put("id", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("userId", order.getUserId());
        result.put("restaurantId", order.getRestaurantId());

        Restaurant restaurant = restaurantMapper.selectById(order.getRestaurantId());
        if (restaurant != null) {
            result.put("restaurantName", restaurant.getName());
            result.put("restaurantAddress", restaurant.getAddress());
        }

        result.put("totalAmount", order.getTotalAmount());
        result.put("status", order.getStatus());
        result.put("statusText", getStatusText(order.getStatus()));
        result.put("createTime", order.getCreateTime());
        result.put("updateTime", order.getUpdateTime());

        return ApiResult.success(result);
    }
    //接口5：更新订单状态

    /**
     *
     * @param id 订单ID
     * @param status 新状态（0-待支付，1-已支付，2-已完成，3-已取消）
     * @param request HTTP请求
     * @return ApiResult 操作结果消息
     */
    @PutMapping("/{id}/status")
    public ApiResult<String> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam Integer status,
            HttpServletRequest request) {
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        //2.查询订单
        Order order = orderMapper.selectById(id);
        if (order == null) {
            return ApiResult.error("订单不存在");
        }
        //3.权限校验
        if (!order.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此订单");
        }
        //4.校验状态码范围
        if (status < 0 || status > 3) {
            return ApiResult.error("无效的订单状态");
        }
        //5.更新时间
        order.setStatus(status);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        return ApiResult.success("订单状态更新成功");
    }

    private String generateOrderNo() {
        return "ORD" + System.currentTimeMillis() + (int)(Math.random() * 1000);
    }

    private String getStatusText(Integer status) {
        return switch (status) {
            case 0 -> "待支付";
            case 1 -> "已支付";
            case 2 -> "已完成";
            case 3 -> "已取消";
            default -> "未知";
        };
    }
}