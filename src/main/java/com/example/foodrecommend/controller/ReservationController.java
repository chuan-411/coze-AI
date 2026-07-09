package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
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
public class ReservationController {
    /**
     * SLF4J 日志记录器
     * 用于记录关键操作和异常信息，便于开发调试和线上问题排查
     */
    private static final Logger logger = LoggerFactory.getLogger(ReservationController.class);
    //预约数据访问对象
    @Autowired
    private ReservationMapper reservationMapper;
    //餐厅数据访问对象
    @Autowired
    private RestaurantMapper restaurantMapper;
    //用户数据访问对象
    @Autowired
    private UserMapper userMapper;
    //从 HttpServletRequest 中提取当前登录用户的 ID
    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }
    //根据状态码获取预约状态的中文描述
    private String getStatusText(Integer status) {
        return switch (status) {
            case 0 -> "待确认";
            case 1 -> "已确认";
            case 2 -> "已完成";
            case 3 -> "已取消";
            default -> "未知";
        };
    }
    //接口1：创建预约

    /**
     *
     * @param body 请求体 Map（包含 restaurantId, reserveDate, reserveTime, peopleCount, contactName, contactPhone, remark 等字段）
     * @param request HTTP请求
     * @return ApiResult<Reservation> 创建成功的预约对象或错误信息
     */
    @PostMapping("/create")
    public ApiResult<Reservation> createReservation(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        logger.info("收到预约请求，body: {}", body);
        //1.验证登录
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }

        try {
            //2.从 Map 中提取各个字段，处理可能的 null 或类型转换
            Object restaurantIdObj = body.get("restaurantId");
            Object reserveDateObj = body.get("reserveDate");
            Object reserveTimeObj = body.get("reserveTime");
            Object peopleCountObj = body.get("peopleCount");
            Object contactNameObj = body.get("contactName");
            Object contactPhoneObj = body.get("contactPhone");
            Object remarkObj = body.get("remark");
            //3.校验必填字段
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
            //可选字段处理，若为 null 则设为空字符串
            String contactName = contactNameObj != null ? String.valueOf(contactNameObj) : "";
            String contactPhone = contactPhoneObj != null ? String.valueOf(contactPhoneObj) : "";
            String remark = remarkObj != null ? String.valueOf(remarkObj) : "";
            //4.验证餐厅是否存在
            Restaurant restaurant = restaurantMapper.selectById(restaurantId);
            if (restaurant == null) {
                return ApiResult.error("餐厅不存在");
            }
            //5.业务规则校验
            if (peopleCount < 1) {
                return ApiResult.error("人数必须大于0");
            }

            if (contactName.isEmpty()) {
                return ApiResult.error("请输入联系人姓名");
            }

            if (contactPhone.isEmpty()) {
                return ApiResult.error("请输入联系电话");
            }
            //6.构建预约实体
            Reservation reservation = new Reservation();
            reservation.setReserveNo("RES" + System.currentTimeMillis() + (int)(Math.random() * 1000));
            reservation.setUserId(userId);
            reservation.setRestaurantId(restaurantId);
            //7.解析日期
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                reservation.setReserveDate(LocalDate.parse(reserveDate, formatter).atStartOfDay());
            } catch (DateTimeParseException e) {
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
            //8.插入数据库
            reservationMapper.insert(reservation);
            return ApiResult.success(reservation);

        } catch (Exception e) {
            // 9：捕获所有异常，记录错误日志并返回友好提示
            logger.error("预约创建失败，异常: ", e);
            return ApiResult.error("预约失败：" + e.getMessage());
        }
    }
    //接口2:获取当前用户的所有预约列表（分页）

    /**
     * 获取当前用户的所有预约列表（支持分页）
     * 
     * @param request HTTP请求
     * @param pageNum 页码（默认1）
     * @param pageSize 每页数量（默认10）
     * @return ApiResult<Map<String, Object>> 包含分页数据和餐厅名称的结果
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
        //2.分页查询当前用户预约，按创建时间倒序
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        Page<Reservation> page = new Page<>(pageNum, pageSize);
        reservationMapper.selectPage(page, wrapper);
        
        List<Reservation> reservations = page.getRecords();
        //3：提取所有餐厅ID，批量查询名称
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
        // 4：转换为前端需要的 Map 结构，增加餐厅名称和状态文本
        List<Map<String, Object>> resultList = reservations.stream().map(reservation -> {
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

        //5.组装分页结果
        Map<String, Object> result = new HashMap<>();
        result.put("records", resultList);
        result.put("total", page.getTotal());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        result.put("pages", page.getPages());

        return ApiResult.success(result);
    }
    //接口3：获取指定餐厅的所有预约列表（供商家查看）

    /**
     *
     * @param restaurantId 餐厅ID
     * @param request HTTP请求
     * @return ApiResult<List<Map<String, Object>>> 包含预约信息及用户名的列表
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
        //2.验证餐厅是否存在
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("餐厅不存在");
        }
        //3.查询该餐厅的所有预约
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        wrapper.eq("restaurant_id", restaurantId);
        wrapper.orderByDesc("create_time");
        List<Reservation> reservations = reservationMapper.selectList(wrapper);
        //4.提取所有用户的ID，批量查询用户名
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
        //5.组装结果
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
    //接口4：更新预约状态

    /**
     *
     * @param id 预约ID
     * @param status 新状态
     * @param request HTTP请求
     * @return ApiResult<String> 操作结果消息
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
        //2.查询预约
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            return ApiResult.error("预约不存在");
        }
        //3.校验状态码范围
        if (status < 0 || status > 3) {
            return ApiResult.error("无效的预约状态");
        }
        //4.用户权限校验：普通用户只能取消自己的预约，管理员可以管理所有预约
        String userRole = (String) request.getAttribute("userRole");
        if (!"manager".equals(userRole) && !"boss".equals(userRole)) {
            //非管理员，必须是预约的创建者
            if (!userId.equals(reservation.getUserId())) {
                return ApiResult.error("无权取消他人的预约");
            }
            //普通用户只能取消预约（状态设为3），不能修改为其他状态
            if (status != 3) {
                return ApiResult.error("普通用户只能取消预约");
            }
        }
        //5.更新状态
        reservation.setStatus(status);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);

        return ApiResult.success("预约状态更新成功");
    }
}