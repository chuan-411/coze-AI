package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;

import java.util.List;

public interface UserService {

    User register(String username, String password, String email);

    User login(String username, String password);

    User findByUsername(String username);

    User findById(Long id);

    User updateUser(Long userId, String username, String email, String preferCity, String preferCuisine);

    boolean updatePassword(Long userId, String oldPassword, String newPassword);

    List<Review> getUserReviews(Long userId);
    User updateAvatar(Long userId, String avatarUrl);
}