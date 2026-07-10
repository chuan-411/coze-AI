package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.NoticeMapper;
import com.example.foodrecommend.entity.Notice;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.model.dto.ReviewDTO;
import com.example.foodrecommend.service.NoticeService;
import com.example.foodrecommend.service.OrderService;
import com.example.foodrecommend.service.RestaurantService;
import com.example.foodrecommend.service.ReviewService;
import com.example.foodrecommend.service.UserService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理员后台控制器
 * 提供系统管理功能，包括用户管理（审核、角色变更、删除）、餐厅管理、评论管理、订单管理、
 * 公告管理以及统计信息查询。
 * 所有接口均要求当前用户具有 "manager" 角色，由 @RequireRole 注解统一控制权限。
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole({"manager"})
public class AdminController extends BaseController {

    @Autowired
    private UserService userService;

    @Autowired
    private NoticeService noticeService;

    @Autowired
    private NoticeMapper noticeMapper;

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private OrderService orderService;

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
        page.setRecords(status != null && !status.isEmpty()
                ? userService.listUsersByAuditStatus(status, pageNum, pageSize)
                : userService.listAll(pageNum, pageSize));
        page.setTotal(status != null && !status.isEmpty()
                ? userService.countByAuditStatus(status)
                : userService.countAll());
        page.getRecords().forEach(user -> user.setPassword(null));
        return ApiResult.success(page);
    }

    /**
     * 审核用户
     *
     * @param id 用户ID
     * @param status 审核结果（approved/rejected）
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/users/{id}/audit")
    public ApiResult<String> auditUser(
            @PathVariable Long id,
            @RequestParam String status) {
        userService.updateAuditStatus(id, status);
        return ApiResult.success("审核操作成功");
    }

    /**
     * 更新用户角色
     * 包含自我保护逻辑：禁止当前管理员将自己的角色从 "manager" 降级为其他角色。
     *
     * @param id 目标用户ID
     * @param role 新角色
     * @param request HTTP请求（获取当前管理员ID）
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/users/{id}/role")
    public ApiResult<String> updateUserRole(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id,
            @Parameter(description = "新角色", example = "manager") @RequestParam String role,
            HttpServletRequest request) {
        Long currentUserId = getUserId(request);

        if (currentUserId.equals(id)) {
            User currentUser = userService.findById(id);
            if (currentUser == null) {
                return ApiResult.error("用户不存在");
            }
            if ("manager".equals(currentUser.getRole()) && !"manager".equals(role)) {
                return ApiResult.error("不能将自己的管理员角色降级");
            }
        }

        userService.updateUserRole(id, role);
        return ApiResult.success("角色更新成功");
    }

    /**
     * 删除用户
     *
     * @param id 目标用户ID
     * @param request HTTP请求
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/users/{id}")
    public ApiResult<String> deleteUser(
            @Parameter(description = "用户ID", example = "1") @PathVariable Long id,
            HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId.equals(id)) {
            return ApiResult.error("不能删除自己");
        }
        userService.deleteUser(id);
        return ApiResult.success("删除成功");
    }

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
        return ApiResult.success(restaurantService.pageQuery(pageNum, pageSize, null, null, null, null, null));
    }

    /**
     * 创建新餐厅
     *
     * @param restaurant 餐厅实体
     * @return ApiResult<String> 操作结果
     */
    @PostMapping("/restaurants")
    public ApiResult<String> createRestaurant(@RequestBody Restaurant restaurant) {
        restaurantService.create(restaurant);
        return ApiResult.success("餐厅添加成功");
    }

    /**
     * 更新餐厅信息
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
        if (exist == null) {
            return ApiResult.error("餐厅不存在");
        }
        restaurant.setId(id);
        restaurantService.update(restaurant);
        return ApiResult.success("更新成功");
    }

    /**
     * 删除餐厅
     *
     * @param id 餐厅ID
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/restaurants/{id}")
    public ApiResult<String> deleteRestaurant(
            @Parameter(description = "餐厅ID", example = "1") @PathVariable Long id) {
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) {
            return ApiResult.error("餐厅不存在");
        }
        restaurantService.delete(id);
        return ApiResult.success("删除成功");
    }

    /**
     * 获取所有评论（含详细信息，支持分页）
     *
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<ReviewDTO>> 分页评论详情列表
     */
    @GetMapping("/reviews")
    public ApiResult<Page<ReviewDTO>> listReviews(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResult.success(reviewService.listAllWithDetails(pageNum, pageSize));
    }

    /**
     * 删除评论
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
        return ApiResult.success(orderService.listAllWithDetails(pageNum, pageSize));
    }

    /**
     * 更新订单状态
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

    /**
     * 删除订单
     *
     * @param id 订单ID
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/orders/{id}")
    public ApiResult<String> deleteOrder(
            @Parameter(description = "订单ID", example = "1") @PathVariable Long id) {
        orderService.delete(id);
        return ApiResult.success("订单已删除");
    }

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
        return ApiResult.success(noticeService.listAll(pageNum, pageSize));
    }

    /**
     * 发布新公告
     *
     * @param notice 公告实体
     * @return ApiResult<String> 操作结果
     */
    @PostMapping("/notices")
    public ApiResult<String> createNotice(@RequestBody Notice notice) {
        noticeService.create(notice);
        return ApiResult.success("公告发布成功");
    }

    /**
     * 更新公告
     *
     * @param id 公告ID
     * @param notice 更新数据
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/notices/{id}")
    public ApiResult<String> updateNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id,
            @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.update(notice);
        return ApiResult.success("公告更新成功");
    }

    /**
     * 删除公告
     *
     * @param id 公告ID
     * @return ApiResult<String> 操作结果
     */
    @DeleteMapping("/notices/{id}")
    public ApiResult<String> deleteNotice(
            @Parameter(description = "公告ID", example = "1") @PathVariable Long id) {
        noticeService.delete(id);
        return ApiResult.success("公告已删除");
    }

    /**
     * 获取已发布公告列表（支持分页）- 公开接口，无需登录
     *
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Page<Notice>> 分页公告列表
     */
    @GetMapping("/notices/public")
    @RequireRole(value = {"manager"}, allowAnonymous = true)
    public ApiResult<Page<Notice>> getPublicNotices(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        QueryWrapper<Notice> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.orderByDesc("create_time");
        Page<Notice> page = new Page<>(pageNum, pageSize);
        noticeMapper.selectPage(page, wrapper);
        return ApiResult.success(page);
    }

    /**
     * 获取单条公告详情 - 公开接口，无需登录
     *
     * @param id 公告ID
     * @return ApiResult<Notice> 公告信息，若不存在则返回错误
     */
    @GetMapping("/notices/{id}")
    @RequireRole(value = {"manager"}, allowAnonymous = true)
    public ApiResult<Notice> getNoticeById(@PathVariable Long id) {
        Notice notice = noticeService.findById(id);
        if (notice == null) {
            return ApiResult.error("公告不存在");
        }
        return ApiResult.success(notice);
    }

    /**
     * 获取系统统计信息（用户数、餐厅数、订单数、评论数）
     *
     * @return ApiResult<Map<String, Long>> 统计键值对
     */
    @GetMapping("/stats")
    public ApiResult<Map<String, Long>> getStats() {
        Map<String, Long> stats = Map.of(
                "users", userService.count(),
                "restaurants", restaurantService.count(),
                "orders", orderService.count(),
                "reviews", reviewService.count()
        );
        return ApiResult.success(stats);
    }

    /**
     * 重置用户密码为默认密码 123456
     *
     * @param id 用户ID
     * @return ApiResult<String> 操作结果
     */
    @PutMapping("/users/{id}/reset-password")
    public ApiResult<String> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id, "123456");
        return ApiResult.success("密码已重置为 123456");
    }
}