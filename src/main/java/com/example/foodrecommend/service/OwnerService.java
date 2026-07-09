package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface OwnerService {

    List<Restaurant> getMyRestaurants(Long userId);

    List<Restaurant> getUnboundRestaurants();

    void bindRestaurant(Long restaurantId, Long userId);

    void unbindRestaurant(Long restaurantId);

    void toggleBusinessStatus(Long restaurantId);

    void updateBusinessHours(Long restaurantId, String openTime, String closeTime);

    List<Map<String, Object>> getMyFeedbacks(Long userId);

    void replyFeedback(Long feedbackId, Long userId, String reply);

    List<Map<String, Object>> getMyReservations(Long userId);

    void updateReservationStatus(Long reservationId, Long userId, Integer status);

    Map<String, Object> getStatsOverview(Long userId);

    Map<String, Object> getRevenueTrend(Long userId, String period);

    List<Map<String, Object>> getTopDishes(Long userId);

    Map<String, Object> getOrderTrend(Long userId);

    Map<String, Object> getCustomerStats(Long userId);
}