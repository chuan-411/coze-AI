package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.dto.ReviewDTO;
import com.example.foodrecommend.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    // ----- 用户端方法 -----

    @Override
    public boolean addReview(Long userId, Long restaurantId, Integer rating, String comment) {
        Review review = new Review();
        review.setUserId(userId);
        review.setRestaurantId(restaurantId);
        review.setRating(rating);
        review.setComment(comment);
        review.setCreateTime(LocalDateTime.now());
        return reviewMapper.insert(review) > 0;
    }

    @Override
    public boolean deleteReview(Long userId, Long reviewId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null || !review.getUserId().equals(userId)) {
            return false;
        }
        return reviewMapper.deleteById(reviewId) > 0;
    }

    @Override
    public List<Review> getReviewsByRestaurant(Long restaurantId) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getRestaurantId, restaurantId)
                .orderByDesc(Review::getCreateTime);
        List<Review> reviews = reviewMapper.selectList(wrapper);
        fillUserInfo(reviews);
        return reviews;
    }

    @Override
    public Page<Review> getReviewsByRestaurant(Long restaurantId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getRestaurantId, restaurantId)
                .orderByDesc(Review::getCreateTime);
        Page<Review> page = new Page<>(pageNum, pageSize);
        reviewMapper.selectPage(page, wrapper);
        
        fillUserInfo(page.getRecords());
        return page;
    }

    private void fillUserInfo(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return;
        }
        List<Long> userIds = reviews.stream()
                .map(Review::getUserId)
                .distinct()
                .collect(Collectors.toList());
        List<User> users = userMapper.selectBatchIds(userIds);
        Map<Long, String> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
        Map<Long, String> avatarMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u.getAvatar() != null ? u.getAvatar() : ""));
        
        reviews.forEach(review -> {
            review.setUsername(userMap.getOrDefault(review.getUserId(), "匿名用户"));
            review.setUserAvatar(avatarMap.getOrDefault(review.getUserId(), ""));
        });
    }

    @Override
    public Double getAvgRating(Long restaurantId) {
        List<Review> reviews = getReviewsByRestaurant(restaurantId);
        if (reviews.isEmpty()) {
            return 0.0;
        }
        double sum = reviews.stream().mapToInt(Review::getRating).sum();
        return sum / reviews.size();
    }

    @Override
    public List<Review> getUserReviews(Long userId) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime);
        List<Review> reviews = reviewMapper.selectList(wrapper);
        
        if (!reviews.isEmpty()) {
            List<Long> restaurantIds = reviews.stream()
                    .map(Review::getRestaurantId)
                    .distinct()
                    .collect(Collectors.toList());
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            Map<Long, String> restaurantMap = restaurants.stream()
                    .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));
            
            reviews.forEach(review -> {
                review.setRestaurantName(restaurantMap.getOrDefault(review.getRestaurantId(), "未知餐厅"));
            });
        }
        
        return reviews;
    }

    @Override
    public Page<Review> getUserReviews(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime);
        Page<Review> page = new Page<>(pageNum, pageSize);
        reviewMapper.selectPage(page, wrapper);
        
        List<Review> reviews = page.getRecords();
        if (!reviews.isEmpty()) {
            List<Long> restaurantIds = reviews.stream()
                    .map(Review::getRestaurantId)
                    .distinct()
                    .collect(Collectors.toList());
            List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);
            Map<Long, String> restaurantMap = restaurants.stream()
                    .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));
            
            reviews.forEach(review -> {
                review.setRestaurantName(restaurantMap.getOrDefault(review.getRestaurantId(), "未知餐厅"));
            });
        }
        
        return page;
    }

    // ----- 管理员端方法 -----

    @Override
    public List<Review> listAll() {
        return reviewMapper.selectList(null);
    }

    @Override
    public void delete(Long id) {
        reviewMapper.deleteById(id);
    }

    @Override
    public long count() {
        return reviewMapper.selectCount(null);
    }

    @Override
    public List<ReviewDTO> listAllWithDetails() {
        List<Review> reviews = reviewMapper.selectList(null);
        if (reviews.isEmpty()) {
            return new ArrayList<>();
        }

        // 收集所有用户ID和餐厅ID
        List<Long> userIds = reviews.stream().map(Review::getUserId).distinct().collect(Collectors.toList());
        List<Long> restaurantIds = reviews.stream().map(Review::getRestaurantId).distinct().collect(Collectors.toList());

        // 批量查询用户和餐厅
        List<User> users = userMapper.selectBatchIds(userIds);
        List<Restaurant> restaurants = restaurantMapper.selectBatchIds(restaurantIds);

        Map<Long, String> userMap = users.stream().collect(Collectors.toMap(User::getId, User::getUsername));
        Map<Long, String> restaurantMap = restaurants.stream().collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));

        // 组装DTO
        return reviews.stream().map(review -> {
            ReviewDTO dto = new ReviewDTO();
            dto.setId(review.getId());
            dto.setUsername(userMap.getOrDefault(review.getUserId(), "未知用户"));
            dto.setRestaurantName(restaurantMap.getOrDefault(review.getRestaurantId(), "未知餐厅"));
            dto.setRating(review.getRating());
            dto.setComment(review.getComment());
            dto.setCreateTime(review.getCreateTime());
            return dto;
        }).collect(Collectors.toList());
    }
}