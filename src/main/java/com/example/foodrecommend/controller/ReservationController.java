package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.utils.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private static final Logger logger = LoggerFactory.getLogger(ReservationController.class);

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtils jwtUtils;

    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return jwtUtils.getUserIdFromToken(token);
    }

    @PostMapping("/create")
    public ApiResult<Reservation> createReservation(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        logger.info("收到预约请求，body: {}", body);
        
        try {
            Long userId = getUserIdFromToken(request);
            logger.info("解析到用户ID: {}", userId);
            
            if (userId == null) {
                logger.warn("用户未登录");
                return ApiResult.error("请先登录");
            }

            Object restaurantIdObj = body.get("restaurantId");
            Object reserveDateObj = body.get("reserveDate");
            Object reserveTimeObj = body.get("reserveTime");
            Object peopleCountObj = body.get("peopleCount");
            Object contactNameObj = body.get("contactName");
            Object contactPhoneObj = body.get("contactPhone");
            Object remarkObj = body.get("remark");

            logger.info("解析参数: restaurantId={}, reserveDate={}, reserveTime={}, peopleCount={}, contactName={}, contactPhone={}", 
                    restaurantIdObj, reserveDateObj, reserveTimeObj, peopleCountObj, contactNameObj, contactPhoneObj);

            if (restaurantIdObj == null) {
                return ApiResult.error("餐厅ID不能为空");
            }
            Long restaurantId = ((Number) restaurantIdObj).longValue();

            if (reserveDateObj == null) {
                return ApiResult.error("预约日期不能为空");
            }
            String reserveDate = String.valueOf(reserveDateObj);

            if (reserveTimeObj == null) {
                return ApiResult.error("预约时间不能为空");
            }
            String reserveTime = String.valueOf(reserveTimeObj);

            if (peopleCountObj == null) {
                return ApiResult.error("人数不能为空");
            }
            Integer peopleCount = ((Number) peopleCountObj).intValue();

            String contactName = contactNameObj != null ? String.valueOf(contactNameObj) : "";
            String contactPhone = contactPhoneObj != null ? String.valueOf(contactPhoneObj) : "";
            String remark = remarkObj != null ? String.valueOf(remarkObj) : "";

            Restaurant restaurant = restaurantMapper.selectById(restaurantId);
            if (restaurant == null) {
                logger.warn("餐厅不存在，ID: {}", restaurantId);
                return ApiResult.error("餐厅不存在");
            }

            if (peopleCount == null || peopleCount < 1) {
                return ApiResult.error("人数必须大于0");
            }

            if (contactName == null || contactName.isEmpty()) {
                return ApiResult.error("请输入联系人姓名");
            }

            if (contactPhone == null || contactPhone.isEmpty()) {
                return ApiResult.error("请输入联系电话");
            }

            Reservation reservation = new Reservation();
            reservation.setReserveNo("RES" + System.currentTimeMillis() + (int)(Math.random() * 1000));
            reservation.setUserId(userId);
            reservation.setRestaurantId(restaurantId);
            
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                reservation.setReserveDate(LocalDate.parse(reserveDate, formatter).atStartOfDay());
            } catch (DateTimeParseException e) {
                logger.error("日期解析失败: {}, 错误: {}", reserveDate, e.getMessage());
                return ApiResult.error("预约日期格式不正确，应为yyyy-MM-dd");
            }
            
            reservation.setReserveTime(reserveTime);
            reservation.setPeopleCount(peopleCount);
            reservation.setContactName(contactName);
            reservation.setContactPhone(contactPhone);
            reservation.setRemark(remark);
            reservation.setStatus(1);
            reservation.setCreateTime(LocalDateTime.now());
            reservation.setUpdateTime(LocalDateTime.now());

            int result = reservationMapper.insert(reservation);
            logger.info("预约插入结果: {}, 预约ID: {}", result, reservation.getId());
            
            return ApiResult.success(reservation);
            
        } catch (Exception e) {
            logger.error("预约创建失败，异常: ", e);
            return ApiResult.error("预约失败：" + e.getMessage());
        }
    }

    @GetMapping("/my")
    public ApiResult<List<Map<String, Object>>> getMyReservations(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        List<Reservation> reservations = reservationMapper.selectList(wrapper);

        List<Long> restaurantIds = reservations.stream()
                .map(Reservation::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> restaurantNameMap = new HashMap<>();
        if (!restaurantIds.isEmpty()) {
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            restaurants.forEach(r -> restaurantNameMap.put(r.getId(), r.getName()));
        }

        List<Map<String, Object>> result = reservations.stream().map(reservation -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", reservation.getId());
            map.put("reserveNo", reservation.getReserveNo());
            map.put("restaurantId", reservation.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(reservation.getRestaurantId()));
            map.put("reserveDate", reservation.getReserveDate());
            map.put("reserveTime", reservation.getReserveTime());
            map.put("peopleCount", reservation.getPeopleCount());
            map.put("contactName", reservation.getContactName());
            map.put("contactPhone", reservation.getContactPhone());
            map.put("remark", reservation.getRemark());
            map.put("status", reservation.getStatus());
            map.put("statusText", getStatusText(reservation.getStatus()));
            map.put("createTime", reservation.getCreateTime());
            return map;
        }).collect(Collectors.toList());

        return ApiResult.success(result);
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ApiResult<List<Map<String, Object>>> getRestaurantReservations(
            @PathVariable Long restaurantId,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }

        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        List<Reservation> reservations = reservationMapper.selectList(wrapper);

        List<Long> userIds = reservations.stream()
                .map(Reservation::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> userNameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            users.forEach(u -> userNameMap.put(u.getId(), u.getUsername()));
        }

        List<Map<String, Object>> result = reservations.stream().map(reservation -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", reservation.getId());
            map.put("reserveNo", reservation.getReserveNo());
            map.put("userId", reservation.getUserId());
            map.put("username", userNameMap.get(reservation.getUserId()));
            map.put("reserveDate", reservation.getReserveDate());
            map.put("reserveTime", reservation.getReserveTime());
            map.put("peopleCount", reservation.getPeopleCount());
            map.put("contactName", reservation.getContactName());
            map.put("contactPhone", reservation.getContactPhone());
            map.put("remark", reservation.getRemark());
            map.put("status", reservation.getStatus());
            map.put("statusText", getStatusText(reservation.getStatus()));
            map.put("createTime", reservation.getCreateTime());
            return map;
        }).collect(Collectors.toList());

        return ApiResult.success(result);
    }

    @PutMapping("/{id}/status")
    public ApiResult<String> updateReservationStatus(
            @PathVariable Long id,
            @RequestParam Integer status,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            return ApiResult.error("预约不存在");
        }

        if (status < 0 || status > 3) {
            return ApiResult.error("无效的预约状态");
        }

        reservation.setStatus(status);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);

        return ApiResult.success("预约状态更新成功");
    }

    private String getStatusText(Integer status) {
        switch (status) {
            case 0: return "待确认";
            case 1: return "已确认";
            case 2: return "已完成";
            case 3: return "已取消";
            default: return "未知";
        }
    }
}