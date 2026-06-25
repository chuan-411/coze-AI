package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Review;
import java.util.List;

public interface ReviewService {

    boolean addReview(Long userId, Long restaurantId, Integer rating, String comment);

    boolean deleteReview(Long userId, Long reviewId);

    List<Review> getReviewsByRestaurant(Long restaurantId);

    Double getAvgRating(Long restaurantId);

    List<Review> getUserReviews(Long userId);
}