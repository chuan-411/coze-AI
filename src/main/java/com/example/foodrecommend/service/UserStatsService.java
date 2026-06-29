package com.example.foodrecommend.service;

import java.util.List;
import java.util.Map;

public interface UserStatsService {

    List<Map<String, Object>> getTastePreferences(Long userId);

    Map<String, Object> getCuisinePreferences(Long userId);

    Map<String, Object> getConsumeTrend(Long userId);

    List<Map<String, Object>> getExpenseDistribution(Long userId);

    Map<String, Object> getSummary(Long userId);
}