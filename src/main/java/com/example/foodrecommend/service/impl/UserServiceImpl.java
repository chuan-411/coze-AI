package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.model.dto.ReviewDTO;
import com.example.foodrecommend.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    private static final String SALT = "food_recommend_salt";

    // ================== 注册（添加默认审核状态） ==================
    @Override
    public User register(String username, String password, String email, String role) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已存在");
        }
        String userRole = (role != null && !role.isEmpty()) ? role : "user";
        User deletedUser = userMapper.findDeletedByUsername(username);
        if (deletedUser != null) {
            String encryptedPassword = DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8));
            // 恢复账号时，重置审核状态为 pending（需新注册审核）
            userMapper.restoreUser(deletedUser.getId(), encryptedPassword, email, userRole, LocalDateTime.now());
            deletedUser.setPassword(encryptedPassword);
            deletedUser.setEmail(email);
            deletedUser.setRole(userRole);
            deletedUser.setIsDeleted(0);
            deletedUser.setAuditStatus("pending");   // 新增
            deletedUser.setUpdateTime(LocalDateTime.now());
            return deletedUser;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8)));
        user.setEmail(email);
        user.setRole(userRole);
        user.setAuditStatus("pending");   // 默认待审核
        user.setIsDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }

    // ================== 登录增加审核状态检查 ==================
    @Override
    public User login(String username, String password) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username)
                .eq("is_deleted", 0);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        String encrypted = DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8));
        if (!encrypted.equals(user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        // 检查审核状态
        if (!"approved".equals(user.getAuditStatus())) {
            throw new RuntimeException("账号尚未通过审核，请联系管理员");
        }
        return user;
    }

    // ================== 原有方法（保持不变） ==================
    @Override
    public User findByUsername(String username) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username)
                .eq("is_deleted", 0);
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

    @Override
    public List<User> listAll() {
        return userMapper.selectList(null);
    }

    @Override
    public void updateUserRole(Long userId, String role) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if ("manager".equals(user.getRole()) && !"manager".equals(role)) {
            QueryWrapper<User> wrapper = new QueryWrapper<>();
            wrapper.eq("role", "manager")
                    .eq("is_deleted", 0);
            long adminCount = userMapper.selectCount(wrapper);
            if (adminCount <= 1) {
                throw new RuntimeException("无法移除最后一个管理员的角色");
            }
        }
        user.setRole(role);
        userMapper.updateById(user);
    }

    @Override
    public void deleteUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if ("manager".equals(user.getRole())) {
            QueryWrapper<User> wrapper = new QueryWrapper<>();
            wrapper.eq("role", "manager")
                    .eq("is_deleted", 0);
            long adminCount = userMapper.selectCount(wrapper);
            if (adminCount <= 1) {
                throw new RuntimeException("无法删除最后一个管理员");
            }
        }
        userMapper.deleteById(userId);
    }

    @Override
    public long count() {
        return userMapper.selectCount(null);
    }

    // ================== 新增审核相关方法实现 ==================
    @Override
    public void updateAuditStatus(Long userId, String status) {
        if (!"approved".equals(status) && !"rejected".equals(status)) {
            throw new RuntimeException("审核状态值必须为 approved 或 rejected");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setAuditStatus(status);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public List<User> listUsersByAuditStatus(String auditStatus, int page, int size) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq("audit_status", auditStatus);
        }
        // 按创建时间降序
        wrapper.orderByDesc("create_time");
        // 分页
        Page<User> pageObj = new Page<>(page, size);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        return result.getRecords();
    }
}