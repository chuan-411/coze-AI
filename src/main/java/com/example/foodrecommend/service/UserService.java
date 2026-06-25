package com.example.foodrecommend.service;

import com.example.foodrecommend.entity.User;

public interface UserService {

    /**
     * 用户注册
     */
    User register(String username, String password, String email);

    /**
     * 用户登录
     */
    User login(String username, String password);

    /**
     * 根据用户名查询用户
     */
    User findByUsername(String username);
}