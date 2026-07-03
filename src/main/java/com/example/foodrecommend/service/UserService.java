package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;

import java.util.List;

public interface UserService {

    User register(String username, String password, String email, String role);

    User login(String username, String password);

    User findByUsername(String username);

    User findById(Long id);

    User updateUser(Long userId, String username, String email, String preferCity, String preferCuisine);

    boolean updatePassword(Long userId, String oldPassword, String newPassword);

    List<Review> getUserReviews(Long userId);

    User updateAvatar(Long userId, String avatarUrl);

    List<User> listAll();

    // ----- 管理员功能 -----
    void updateUserRole(Long userId, String role);   // 更新用户角色

    void deleteUser(Long userId);                    // 软删除用户
    long count();  // 统计用户总数
    void updateAuditStatus(Long userId, String status);
    List<User> listUsersByAuditStatus(String auditStatus, int page, int size);

}