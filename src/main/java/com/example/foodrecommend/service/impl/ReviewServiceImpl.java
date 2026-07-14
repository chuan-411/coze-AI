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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评论服务实现类
 *
 * 实现 ReviewService 接口中定义的所有评论管理功能，包括：
 * - 添加评论（用户端）
 * - 删除评论（用户端，需验证权限）
 * - 获取餐厅评论列表（按时间倒序）
 * - 计算餐厅平均评分
 * - 获取用户评论列表（支持分页和非分页）
 * - 管理员后台功能（查看所有评论、删除评论、统计评论数）
 */
@Service
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    @Transactional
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
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getRestaurantId, restaurantId)
                .orderByDesc(Review::getCreateTime);
        return reviewMapper.selectList(wrapper);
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
        fillRestaurantNames(reviews);
        return reviews;
    }

    @Override
    public Page<Review> getUserReviews(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime);
        Page<Review> page = new Page<>(pageNum, pageSize);
        reviewMapper.selectPage(page, wrapper);
        fillRestaurantNames(page.getRecords());
        return page;
    }

    /**
     * 为评论列表填充餐厅名称
     * 
     * 通过批量查询餐厅信息，避免 N+1 查询问题，提升性能。
     *
     * @param reviews 评论列表
     */
    private void fillRestaurantNames(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return;
        }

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
        return convertToDTO(reviews);
    }

    @Override
    public Page<ReviewDTO> listAllWithDetails(Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Review::getCreateTime);

        Page<Review> page = new Page<>(pageNum, pageSize);
        reviewMapper.selectPage(page, wrapper);

        Page<ReviewDTO> resultPage = new Page<>();
        resultPage.setRecords(convertToDTO(page.getRecords()));
        resultPage.setTotal(page.getTotal());
        resultPage.setCurrent(page.getCurrent());
        resultPage.setSize(page.getSize());
        resultPage.setPages(page.getPages());
        return resultPage;
    }

    private List<ReviewDTO> convertToDTO(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return List.of();
        }

        List<Long> userIds = reviews.stream().map(Review::getUserId).distinct().collect(Collectors.toList());
        List<Long> restaurantIds = reviews.stream().map(Review::getRestaurantId).distinct().collect(Collectors.toList());

        Map<Long, String> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
        Map<Long, String> restaurantMap = restaurantMapper.selectBatchIds(restaurantIds).stream()
                .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));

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