package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Override
    @Transactional
    public boolean addReview(Long userId, Long restaurantId, Integer rating, String comment) {
        Review review = new Review();
        review.setUserId(userId);
        review.setRestaurantId(restaurantId);
        review.setRating(rating);
        review.setComment(comment);
        // ✅ 关键：手动设置创建时间
        review.setCreateTime(LocalDateTime.now());
        return reviewMapper.insert(review) > 0;
    }

    @Override
    @Transactional
    public boolean deleteReview(Long userId, Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null || !review.getUserId().equals(userId)) {
            return false;
        }
        return reviewMapper.deleteById(reviewId) > 0;
    }

    @Override
    public List<Review> getReviewsByRestaurant(Long restaurantId) {
        return reviewMapper.selectByRestaurantId(restaurantId);
    }

    @Override
    public Double getAvgRating(Long restaurantId) {
        return reviewMapper.selectAvgRating(restaurantId);
    }

    @Override
    public List<Review> getUserReviews(Long userId) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return reviewMapper.selectList(wrapper);
    }
}