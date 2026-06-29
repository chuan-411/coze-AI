package com.example.foodrecommend.service;

import java.util.List;
import java.util.Map;

public interface UserStatsService {

    List<Map<String, Object>> getTastePreferences(Long userId);

    // 原方法保留（可废弃），新增带天数参数的方法
    Map<String, Object> getCuisinePreferences(Long userId, Integer days);

    Map<String, Object> getConsumeTrend(Long userId);

    List<Map<String, Object>> getExpenseDistribution(Long userId);

    Map<String, Object> getSummary(Long userId);
    Map<String, Object> getCuisinePreferences(Long userId);
}