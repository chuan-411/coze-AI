package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;

import java.util.List;
/**
 * 用户服务接口
 *
 * 定义了用户相关的业务操作，包括注册、登录、信息查询与更新、密码修改、头像更新、
 * 用户评论查询、管理员后台的用户管理（角色变更、删除、审核等）。
 */
public interface UserService {
    // ======================== 用户基本操作 ========================
    //用户注册
    User register(String username, String password, String email, String role);
    //用户登录
    User login(String username, String password);
    //根据用户名查询用户
    User findByUsername(String username);
    //根据ID查询用户
    User findById(Long id);
    //更新用户基本信息
    User updateUser(Long userId, String username, String email, String preferCity, String preferCuisine);
    //修改密码
    boolean updatePassword(Long userId, String oldPassword, String newPassword);
    //获取用户发表的所有评论
    List<Review> getUserReviews(Long userId);
    //更新用户头像
    User updateAvatar(Long userId, String avatarUrl);

    // ======================== 管理员后台操作 ========================

    //查询所有用户列表（不分页）
    List<User> listAll();
    
    //查询所有用户列表（分页）
    List<User> listAll(int page, int size);
    
    //统计用户总数
    long countAll();

    void updateUserRole(Long userId, String role);   // 更新用户角色
    void deleteUser(Long userId);                    // 软删除用户
    long count();  // 统计用户总数（兼容旧方法）
    void updateAuditStatus(Long userId, String status);  //更新用户审核状态
    List<User> listUsersByAuditStatus(String auditStatus, int page, int size);  //按审核状态分页查询用户列表
    
    //按审核状态统计用户数量
    long countByAuditStatus(String auditStatus);

    //重置用户密码
    void resetPassword(Long userId, String newPassword);
}