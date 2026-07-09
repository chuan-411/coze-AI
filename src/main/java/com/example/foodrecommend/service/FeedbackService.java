package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Feedback;

import java.util.Map;

public interface FeedbackService {

    void submitFeedback(Long userId, Long restaurantId, String content, Integer rating, String userName);

    Page<Feedback> getFeedbackByRestaurant(Long restaurantId, Integer pageNum, Integer pageSize);

    boolean replyFeedback(Long id, String reply);

    Map<String, Object> getUserFeedbacks(Long userId, Integer pageNum, Integer pageSize);
}