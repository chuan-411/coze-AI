package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.service.FeedbackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    public void submitFeedback(Long userId, Long restaurantId, String content, Integer rating, String userName) {
        Feedback feedback = new Feedback();
        feedback.setUserId(userId);
        feedback.setUserName(userName);
        feedback.setRestaurantId(restaurantId);
        feedback.setContent(content);
        feedback.setRating(rating);
        feedbackMapper.insert(feedback);
    }

    @Override
    public Page<Feedback> getFeedbackByRestaurant(Long restaurantId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Feedback> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Feedback::getRestaurantId, restaurantId).orderByDesc(Feedback::getCreateTime);
        Page<Feedback> page = new Page<>(pageNum, pageSize);
        feedbackMapper.selectPage(page, wrapper);
        return page;
    }

    @Override
    public boolean replyFeedback(Long id, String reply) {
        Feedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            return false;
        }
        feedback.setReply(reply);
        feedback.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
        return true;
    }

    @Override
    public Map<String, Object> getUserFeedbacks(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Feedback> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Feedback::getUserId, userId).orderByDesc(Feedback::getCreateTime);
        Page<Feedback> page = new Page<>(pageNum, pageSize);
        feedbackMapper.selectPage(page, wrapper);

        List<Feedback> feedbacks = page.getRecords();

        Map<Long, String> restaurantNameMap = feedbacks.stream()
                .map(Feedback::getRestaurantId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toMap(rid -> rid, rid -> {
                    Restaurant r = restaurantMapper.selectById(rid);
                    return r != null ? r.getName() : "未知餐厅";
                }));

        List<Map<String, Object>> resultList = feedbacks.stream().map(f -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", f.getId());
            map.put("userId", f.getUserId());
            map.put("userName", f.getUserName());
            map.put("restaurantId", f.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.getOrDefault(f.getRestaurantId(), "未知餐厅"));
            map.put("content", f.getContent());
            map.put("rating", f.getRating());
            map.put("reply", f.getReply());
            map.put("createTime", f.getCreateTime());
            map.put("replyTime", f.getReplyTime());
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
}