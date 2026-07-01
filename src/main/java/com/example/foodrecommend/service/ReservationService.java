package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Reservation;
import java.util.List;

public interface ReservationService {
    Reservation create(Long userId, Long restaurantId, String reserveDate, String reserveTime, 
                       Integer peopleCount, String contactName, String contactPhone, String remark);
    List<Reservation> findByUserId(Long userId);
    List<Reservation> findByRestaurantId(Long restaurantId);
    void updateStatus(Long id, Integer status);
    Reservation findById(Long id);
}