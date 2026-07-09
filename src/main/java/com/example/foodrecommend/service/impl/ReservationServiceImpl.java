package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationServiceImpl implements ReservationService {

    private static final Logger logger = LoggerFactory.getLogger(ReservationServiceImpl.class);

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Reservation create(Long userId, Long restaurantId, String reserveDate, String reserveTime,
                             Integer peopleCount, String contactName, String contactPhone, String remark) {
        try {
            Restaurant restaurant = restaurantMapper.selectById(restaurantId);
            if (restaurant == null) {
                throw new RuntimeException("餐厅不存在");
            }

            if (peopleCount < 1) {
                throw new RuntimeException("人数必须大于0");
            }
            if (contactName == null || contactName.trim().isEmpty()) {
                throw new RuntimeException("请输入联系人姓名");
            }
            if (contactPhone == null || contactPhone.trim().isEmpty()) {
                throw new RuntimeException("请输入联系电话");
            }

            Reservation reservation = new Reservation();
            reservation.setReserveNo("RES" + System.currentTimeMillis() + (int) (Math.random() * 1000));
            reservation.setUserId(userId);
            reservation.setRestaurantId(restaurantId);

            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                reservation.setReserveDate(LocalDate.parse(reserveDate, formatter).atStartOfDay());
            } catch (DateTimeParseException e) {
                throw new RuntimeException("预约日期格式不正确，应为yyyy-MM-dd");
            }

            reservation.setReserveTime(reserveTime);
            reservation.setPeopleCount(peopleCount);
            reservation.setContactName(contactName);
            reservation.setContactPhone(contactPhone);
            reservation.setRemark(remark != null ? remark : "");
            reservation.setStatus(1);
            reservation.setCreateTime(LocalDateTime.now());
            reservation.setUpdateTime(LocalDateTime.now());
            reservationMapper.insert(reservation);
            return reservation;
        } catch (RuntimeException e) {
            logger.error("预约创建失败: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public Map<String, Object> getMyReservations(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getUserId, userId).orderByDesc(Reservation::getCreateTime);
        Page<Reservation> page = new Page<>(pageNum, pageSize);
        reservationMapper.selectPage(page, wrapper);

        List<Reservation> reservations = page.getRecords();

        Map<Long, String> restaurantNameMap = reservations.stream()
                .map(Reservation::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toMap(rid -> rid, rid -> {
                    Restaurant r = restaurantMapper.selectById(rid);
                    return r != null ? r.getName() : null;
                }));

        List<Map<String, Object>> resultList = reservations.stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", r.getId());
            map.put("reserveNo", r.getReserveNo());
            map.put("restaurantId", r.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(r.getRestaurantId()));
            map.put("reserveDate", r.getReserveDate());
            map.put("reserveTime", r.getReserveTime());
            map.put("peopleCount", r.getPeopleCount());
            map.put("contactName", r.getContactName());
            map.put("contactPhone", r.getContactPhone());
            map.put("remark", r.getRemark());
            map.put("status", r.getStatus());
            map.put("statusText", getStatusText(r.getStatus()));
            map.put("createTime", r.getCreateTime());
            return map;
        }).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", resultList);
        result.put("total", page.getTotal());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        result.put("pages", page.getPages());
        return result;
    }

    @Override
    public List<Map<String, Object>> getRestaurantReservations(Long restaurantId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getRestaurantId, restaurantId).orderByDesc(Reservation::getCreateTime);
        List<Reservation> reservations = reservationMapper.selectList(wrapper);

        Map<Long, String> userNameMap = reservations.stream()
                .map(Reservation::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toMap(uid -> uid, uid -> {
                    User u = userMapper.selectById(uid);
                    return u != null ? u.getUsername() : null;
                }));

        return reservations.stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", r.getId());
            map.put("reserveNo", r.getReserveNo());
            map.put("userId", r.getUserId());
            map.put("username", userNameMap.get(r.getUserId()));
            map.put("reserveDate", r.getReserveDate());
            map.put("reserveTime", r.getReserveTime());
            map.put("peopleCount", r.getPeopleCount());
            map.put("contactName", r.getContactName());
            map.put("contactPhone", r.getContactPhone());
            map.put("remark", r.getRemark());
            map.put("status", r.getStatus());
            map.put("statusText", getStatusText(r.getStatus()));
            map.put("createTime", r.getCreateTime());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public boolean updateReservationStatus(Long id, Integer status, Long userId, String userRole) {
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            return false;
        }

        if (status < 0 || status > 3) {
            throw new RuntimeException("无效的预约状态");
        }

        if (!"manager".equals(userRole) && !"boss".equals(userRole)) {
            if (!userId.equals(reservation.getUserId())) {
                throw new RuntimeException("无权取消他人的预约");
            }
            if (status != 3) {
                throw new RuntimeException("普通用户只能取消预约");
            }
        }

        reservation.setStatus(status);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
        return true;
    }

    private String getStatusText(Integer status) {
        return switch (status) {
            case 0 -> "待确认";
            case 1 -> "已确认";
            case 2 -> "已完成";
            case 3 -> "已取消";
            default -> "未知";
        };
    }
}