package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Reservation;

import java.util.List;
import java.util.Map;

public interface ReservationService {

    Reservation create(Long userId, Long restaurantId, String reserveDate, String reserveTime,
                       Integer peopleCount, String contactName, String contactPhone, String remark);

    Map<String, Object> getMyReservations(Long userId, Integer pageNum, Integer pageSize);

    List<Map<String, Object>> getRestaurantReservations(Long restaurantId);

    boolean updateReservationStatus(Long id, Integer status, Long userId, String userRole);
}