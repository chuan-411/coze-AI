package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.model.dto.ReviewDTO;

import java.util.List;

public interface ReviewService {

    // 添加评论
    boolean addReview(Long userId, Long restaurantId, Integer rating, String comment);

    // 删除评论（根据用户ID和评论ID，验证权限）
    boolean deleteReview(Long userId, Long reviewId);

    // 获取某个餐厅的所有评论
    List<Review> getReviewsByRestaurant(Long restaurantId);

    // 获取某个餐厅的所有评论（分页，带用户信息）
    Page<Review> getReviewsByRestaurant(Long restaurantId, Integer pageNum, Integer pageSize);

    // 获取某个餐厅的平均评分
    Double getAvgRating(Long restaurantId);

    // 获取某个用户的所有评论
    List<Review> getUserReviews(Long userId);
    
    // 获取某个用户的所有评论（分页）
    Page<Review> getUserReviews(Long userId, Integer pageNum, Integer pageSize);

    // 获取所有评论（管理员用）
    List<Review> listAll();

    // 删除评论（管理员用，仅根据ID）
    void delete(Long id);

    // 统计评论总数
    long count();

    // 获取所有评论（带用户名和餐厅名，管理员用）
    List<ReviewDTO> listAllWithDetails();
}