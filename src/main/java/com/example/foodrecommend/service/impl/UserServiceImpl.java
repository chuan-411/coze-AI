package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    private static final String SALT = "food_recommend_salt";

    @Override
    public User register(String username, String password, String email) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8)));
        user.setEmail(email);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }

    @Override
    public User login(String username, String password) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        String encrypted = DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8));
        if (!encrypted.equals(user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        return user;
    }

    @Override
    public User findByUsername(String username) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        return userMapper.selectOne(wrapper);
    }

    @Override
    public User findById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public User updateUser(Long userId, String username, String email, String preferCity, String preferCuisine) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (username != null && !username.isEmpty()) {
            user.setUsername(username);
        }
        if (email != null) {
            user.setEmail(email);
        }
        if (preferCity != null) {
            user.setPreferCity(preferCity);
        }
        if (preferCuisine != null) {
            user.setPreferCuisine(preferCuisine);
        }
        userMapper.updateById(user);
        return user;
    }

    @Override
    public boolean updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        String encryptedOld = DigestUtils.md5DigestAsHex((oldPassword + SALT).getBytes(StandardCharsets.UTF_8));
        if (!encryptedOld.equals(user.getPassword())) {
            return false;
        }
        String encryptedNew = DigestUtils.md5DigestAsHex((newPassword + SALT).getBytes(StandardCharsets.UTF_8));
        user.setPassword(encryptedNew);
        userMapper.updateById(user);
        return true;
    }

    @Override
    public List<Review> getUserReviews(Long userId) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return reviewMapper.selectList(wrapper);
    }
    @Override
    public User updateAvatar(Long userId, String avatarUrl) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setAvatar(avatarUrl);
        userMapper.updateById(user);
        return user;
    }
}