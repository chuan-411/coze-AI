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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.example.foodrecommend.utils.PasswordValidator;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户服务实现类
 *
 * 实现 UserService 接口中定义的所有用户管理功能，包括：
 * - 用户注册（含审核状态管理、账号恢复）
 * - 用户登录（含密码校验、审核状态检查）
 * - 用户信息查询与更新
 * - 密码修改（含旧密码验证）
 * - 头像更新
 * - 用户评论查询
 * - 管理员后台功能（用户列表、角色变更、删除、审核）
 *
 */
@Service
public class UserServiceImpl implements UserService {
    /**
     * 日志记录器
     */
    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    // ======================== 依赖注入 ========================

    /**
     * 用户数据访问对象
     */
    @Autowired
    private UserMapper userMapper;
    /**
     * 评论数据访问对象
     */
    @Autowired
    private ReviewMapper reviewMapper;
    /**
     * BCrypt 密码编码器
     * 用于密码的安全加密和验证，自动生成随机盐值
     */
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    /**
     * MD5 加密盐值（用于兼容旧密码）
     */
    private static final String SALT = "food_recommend_salt";

    // ======================== 用户基本操作 ========================

    /**
     * 用户注册（含账号恢复和审核状态管理）
     *
     * @param username 用户名（唯一）
     * @param password 明文密码
     * @param email    电子邮箱
     * @param role     角色（若为空则默认 "user"）
     * @return 注册成功的用户对象（密码加密，未脱敏）
     * @throws RuntimeException 若用户名已存在（未被删除）
     */
    @Override
    public User register(String username, String password, String email, String role) {
        //密码强度校验
        List<String> passwordErrors = PasswordValidator.validate(password);
        if (!passwordErrors.isEmpty()) {
            throw new RuntimeException("密码不符合要求：" + String.join("；", passwordErrors));
        }
        //检查用户名是否已被占用（包括未删除的用户）
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已存在");
        }
        //确定用户角色，若未指定则使用默认角色 "user"
        String userRole = (role != null && !role.isEmpty()) ? role : "user";
        //2.尝试恢复已删除的账号
        User deletedUser = userMapper.findDeletedByUsername(username);
        if (deletedUser != null) {
            //加密新密码（BCrypt自动生成随机盐值）
            String encryptedPassword = passwordEncoder.encode(password);
            // 恢复账号时，只有管理员自动通过审核，商家和普通用户需要审核
            String auditStatus = "manager".equals(userRole) ? "approved" : "pending";
            userMapper.restoreUser(deletedUser.getId(), encryptedPassword, email, userRole, auditStatus, LocalDateTime.now());
            //更新内存对象
            deletedUser.setPassword(encryptedPassword);
            deletedUser.setEmail(email);
            deletedUser.setRole(userRole);
            deletedUser.setIsDeleted(0);
            deletedUser.setAuditStatus(auditStatus);
            deletedUser.setUpdateTime(LocalDateTime.now());
            return deletedUser;
        }
        //3.创建新用户
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setRole(userRole);
        // 只有管理员自动通过审核，商家和普通用户需要审核
        user.setAuditStatus("manager".equals(userRole) ? "approved" : "pending");
        user.setIsDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        log.info("用户注册成功，用户名: {}, 角色: {}, 审核状态: {}", username, userRole, user.getAuditStatus());
        return user;
    }

    /**
     * 用户登录（含密码校验和审核状态检查）
     * 支持 BCrypt 和 MD5 双验证，并在 MD5 验证通过后自动迁移到 BCrypt
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 登录成功的用户对象
     * @throws RuntimeException 若用户不存在、密码错误、审核未通过或账号被锁定
     */
    @Override
    public User login(String username, String password) {
        //1.查询用户
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username)
                .eq("is_deleted", 0);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        //2.先尝试 BCrypt 验证（适用于已迁移用户）
        if (passwordEncoder.matches(password, user.getPassword())) {
            // 验证通过，直接返回
            // 3.检查审核状态
            if (!"approved".equals(user.getAuditStatus())) {
                log.warn("用户登录失败，用户名: {}, 原因: 账号尚未通过审核", username);
                throw new RuntimeException("账号尚未通过审核，请联系管理员");
            }
            log.info("用户登录成功，用户名: {}, 用户ID: {}", username, user.getId());
            return user;
        }

        //3.如果 BCrypt 不匹配，尝试 MD5 + 固定盐值（兼容旧用户）
        String md5Encrypted = org.springframework.util.DigestUtils.md5DigestAsHex((password + SALT).getBytes(StandardCharsets.UTF_8));
        if (md5Encrypted.equals(user.getPassword())) {
            // MD5 验证通过 → 自动迁移到 BCrypt
            user.setPassword(passwordEncoder.encode(password));
            userMapper.updateById(user);
            log.info("用户密码自动迁移成功，用户名: {}，从 MD5 迁移到 BCrypt", username);
            // 检查审核状态
            if (!"approved".equals(user.getAuditStatus())) {
                log.warn("用户登录失败，用户名: {}, 原因: 账号尚未通过审核", username);
                throw new RuntimeException("账号尚未通过审核，请联系管理员");
            }
            log.info("用户登录成功（MD5兼容模式），用户名: {}, 用户ID: {}", username, user.getId());
            return user;
        }

        //4.密码均不匹配
        log.warn("用户登录失败，用户名: {}, 原因: 密码错误", username);
        throw new RuntimeException("密码错误");
    }

    /**
     * 处理登录失败
     * 更新失败次数，超过最大次数则锁定账号
     *
     * @param user 用户对象
     */
    private void handleLoginFail(User user) {
        int currentFailCount = user.getFailCount() != null ? user.getFailCount() : 0;
        currentFailCount++;
        
        if (currentFailCount >= 5) {
            // 超过最大失败次数，锁定账号
            user.setFailCount(currentFailCount);
            user.setLockTime(LocalDateTime.now().plusMinutes(30));
        } else {
            // 更新失败次数
            user.setFailCount(currentFailCount);
        }
        
        userMapper.updateById(user);
    }

    /**
     * 根据用户名查询用户（仅未删除用户）
     *
     * @param username 用户名
     * @return 用户对象，若不存在则返回 null
     */
    @Override
    public User findByUsername(String username) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username)
                .eq("is_deleted", 0);
        return userMapper.selectOne(wrapper);
    }
    /**
     * 根据 ID 查询用户（未做删除状态过滤，调用方需自行处理）
     *
     * @param id 用户 ID
     * @return 用户对象，若不存在则返回 null
     */
    @Override
    public User findById(Long id) {
        return userMapper.selectById(id);
    }
    /**
     * 更新用户基本信息（用户名、邮箱、偏好城市、偏好菜系）
     *
     * @param userId        用户 ID
     * @param username      新用户名（可为 null）
     * @param email         新邮箱（可为 null）
     * @param preferCity    偏好城市（可为 null）
     * @param preferCuisine 偏好菜系（可为 null）
     * @return 更新后的用户对象
     * @throws RuntimeException 若用户不存在
     */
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
    /**
     * 修改密码
     *
     * @param userId      用户 ID
     * @param oldPassword 旧明文密码
     * @param newPassword 新明文密码
     * @return true 表示修改成功，false 表示旧密码错误或用户不存在
     */
    @Override
    public boolean updatePassword(Long userId, String oldPassword, String newPassword) {
        //查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }
        //校验新密码强度
        List<String> passwordErrors = PasswordValidator.validate(newPassword);
        if (!passwordErrors.isEmpty()) {
            throw new RuntimeException("新密码不符合要求：" + String.join("；", passwordErrors));
        }

        //验证旧密码：先尝试 BCrypt，再尝试 MD5（兼容旧用户）
        if (passwordEncoder.matches(oldPassword, user.getPassword())) {
            // BCrypt 匹配成功
        } else {
            // 尝试 MD5
            String md5Old = org.springframework.util.DigestUtils.md5DigestAsHex((oldPassword + SALT).getBytes(StandardCharsets.UTF_8));
            if (!md5Old.equals(user.getPassword())) {
                // 都不匹配
                return false;
            }
            // 如果旧密码是 MD5，也允许修改，但新密码会用 BCrypt
        }

        //加密新密码并更新（BCrypt）
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
        return true;
    }
    /**
     * 获取用户发表的评论列表（按创建时间倒序）
     *
     * @param userId 用户 ID
     * @return 评论列表，若无则返回空列表
     */
    @Override
    public List<Review> getUserReviews(Long userId) {
        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return reviewMapper.selectList(wrapper);
    }
    /**
     * 更新用户头像
     *
     * @param userId    用户 ID
     * @param avatarUrl 头像图片的访问 URL
     * @return 更新后的用户对象
     * @throws RuntimeException 若用户不存在
     */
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
    // ======================== 管理员功能 ========================

    /**
     * 获取所有用户列表（未做删除状态筛选，返回所有用户）
     *
     * @return 所有用户列表
     */
    @Override
    public List<User> listAll() {
        return userMapper.selectList(null);
    }
    /**
     * 更新用户角色（管理员功能）
     *
     * @param userId 用户 ID
     * @param role   新角色（如 "user"、"manager"、"boss"）
     * @throws RuntimeException 若用户不存在或违反业务规则
     */
    @Override
    public void updateUserRole(Long userId, String role) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        // 如果当前用户是管理员，且目标角色不是管理员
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
        log.info("用户角色变更成功，用户ID: {}, 旧角色: {}, 新角色: {}", userId, user.getRole(), role);
    }
    /**
     * 删除用户（管理员功能，物理删除）
     *
     * @param userId 用户 ID
     * @throws RuntimeException 若用户不存在或试图删除最后一个管理员
     */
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
        log.info("用户删除成功，用户ID: {}, 用户名: {}", userId, user.getUsername());
    }
    /**
     * 统计用户总数
     *
     * @return 用户总数
     */
    @Override
    public long count() {
        return userMapper.selectCount(null);
    }

    // ======================== 审核管理（管理员功能） ========================

    /**
     * 更新用户审核状态（管理员功能）
     *
     * @param userId 用户 ID
     * @param status 审核状态（"approved" 或 "rejected"）
     * @throws RuntimeException 若用户不存在或状态值非法
     */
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
    /**
     * 按审核状态分页查询用户列表（管理员功能）
     *
     * @param auditStatus 审核状态（"pending"、"approved"、"rejected"），可为 null
     * @param page        页码（从 1 开始）
     * @param size        每页记录数
     * @return 当前页的用户列表（不含已删除用户）
     */
    @Override
    public List<User> listUsersByAuditStatus(String auditStatus, int page, int size) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq("audit_status", auditStatus);
        }
        // 按创建时间降序
        wrapper.orderByDesc("create_time");
        // 分页查询
        Page<User> pageObj = new Page<>(page, size);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        return result.getRecords();
    }
    
    /**
     * 查询所有用户列表（分页）
     *
     * @param page 页码（从 1 开始）
     * @param size 每页记录数
     * @return 当前页的用户列表（不含已删除用户）
     */
    @Override
    public List<User> listAll(int page, int size) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        wrapper.orderByDesc("create_time");
        Page<User> pageObj = new Page<>(page, size);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        return result.getRecords();
    }
    
    /**
     * 统计用户总数（不含已删除用户）
     *
     * @return 用户总数
     */
    @Override
    public long countAll() {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        return userMapper.selectCount(wrapper);
    }
    
    /**
     * 按审核状态统计用户数量（不含已删除用户）
     *
     * @param auditStatus 审核状态
     * @return 符合条件的用户数量
     */
    @Override
    public long countByAuditStatus(String auditStatus) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq("audit_status", auditStatus);
        }
        return userMapper.selectCount(wrapper);
    }
}