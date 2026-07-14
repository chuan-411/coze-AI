package com.example.foodrecommend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.model.dto.ReviewDTO;

import java.util.List;

public interface ReviewService {

    boolean addReview(Long userId, Long restaurantId, Integer rating, String comment);

    boolean deleteReview(Long userId, Long reviewId);

    List<Review> getReviewsByRestaurant(Long restaurantId);

    Double getAvgRating(Long restaurantId);

    List<Review> getUserReviews(Long userId);

    Page<Review> getUserReviews(Long userId, Integer pageNum, Integer pageSize);

    List<Review> listAll();

    List<ReviewDTO> listAllWithDetails();

    Page<ReviewDTO> listAllWithDetails(Integer pageNum, Integer pageSize);

    void delete(Long id);

    long count();
}