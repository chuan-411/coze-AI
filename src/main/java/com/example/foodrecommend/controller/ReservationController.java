package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.ReservationService;
import com.example.foodrecommend.service.RestaurantService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 餐厅预约控制器
 * 提供预约的创建、查询（个人预约、餐厅预约列表）、状态更新等 RESTful API。
 * 所有操作均需用户登录，通过 HttpServletRequest 中的 userId 属性识别当前用户。
 * 
 * ==================== 权限要求 ====================
 * - 创建预约、查询个人预约：user、manager、boss 均可访问
 * - 查询餐厅预约、更新预约状态：manager、boss 可访问（商家管理自己餐厅的预约）
 */
@RestController
@RequestMapping("/api/reservations")
@RequireRole({"user", "manager", "boss"})
public class ReservationController extends BaseController {

    private static final Logger logger = LoggerFactory.getLogger(ReservationController.class);

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private RestaurantService restaurantService;

    /**
     * 创建预约
     */
    @PostMapping("/create")
    public ApiResult<Reservation> createReservation(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        logger.info("收到预约请求，body: {}", body);
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        try {
            Long restaurantId = ((Number) body.get("restaurantId")).longValue();
            String reserveDate = String.valueOf(body.get("reserveDate"));
            String reserveTime = String.valueOf(body.get("reserveTime"));
            Integer peopleCount = ((Number) body.get("peopleCount")).intValue();
            String contactName = body.get("contactName") != null ? String.valueOf(body.get("contactName")) : "";
            String contactPhone = body.get("contactPhone") != null ? String.valueOf(body.get("contactPhone")) : "";
            String remark = body.get("remark") != null ? String.valueOf(body.get("remark")) : "";

            Reservation reservation = reservationService.create(
                    userId, restaurantId, reserveDate, reserveTime,
                    peopleCount, contactName, contactPhone, remark);
            return ApiResult.success(reservation);
        } catch (RuntimeException e) {
            logger.error("预约创建失败: {}", e.getMessage());
            return ApiResult.error("预约失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前用户的所有预约列表（支持分页）
     */
    @GetMapping("/my")
    public ApiResult<Map<String, Object>> getMyReservations(
            HttpServletRequest request,
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        return ApiResult.success(reservationService.getMyReservations(userId, pageNum, pageSize));
    }

    /**
     * 获取指定餐厅的所有预约列表（供商家查看）
     */
    @GetMapping("/restaurant/{restaurantId}")
    @RequireRole({"manager", "boss"})
    public ApiResult<List<Map<String, Object>>> getRestaurantReservations(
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

        return ApiResult.success(reservationService.getRestaurantReservations(restaurantId));
    }

    /**
     * 更新预约状态
     */
    @PutMapping("/{id}/status")
    public ApiResult<String> updateReservationStatus(
            @PathVariable Long id,
            @RequestParam Integer status,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        String userRole = getUserRole(request);
        try {
            boolean result = reservationService.updateReservationStatus(id, status, userId, userRole);
            return result ? ApiResult.success("预约状态更新成功") : ApiResult.error("预约不存在");
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        }
    }
}