package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.UserService;
import com.example.foodrecommend.utils.EncryptUtil;
import com.example.foodrecommend.utils.PasswordValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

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

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    /**
     * BCrypt 密码编码器
     * 
     * <p>根据项目约束，密码必须使用 BCrypt 加密，禁止使用 MD5 + 固定盐值。
     * BCrypt 会自动生成随机盐值，比 MD5 更安全。
     */
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Override
    public User register(String username, String password, String email, String role) {
        // 密码复杂度验证
        List<String> passwordErrors = PasswordValidator.validate(password);
        if (!passwordErrors.isEmpty()) {
            throw new RuntimeException(String.join("；", passwordErrors));
        }

        // 检查用户名是否已被使用（包括未删除的用户）
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        if (userMapper.selectOne(wrapper) != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 确定用户角色，若未指定则使用默认角色 "user"
        String userRole = StringUtils.hasText(role) ? role : "user";
        
        // 尝试恢复已删除的账号
        User deletedUser = userMapper.findDeletedByUsername(username);
        if (deletedUser != null) {
            return restoreUser(deletedUser, password, email, userRole);
        }

        // 创建新用户
        return createNewUser(username, password, email, userRole);
    }

    /**
     * 恢复已删除的用户账号
     *
     * @param deletedUser 已删除的用户对象
     * @param password    明文密码
     * @param email       电子邮箱
     * @param role        用户角色
     * @return 恢复后的用户对象
     */
    private User restoreUser(User deletedUser, String password, String email, String role) {
        String encryptedPassword = passwordEncoder.encode(password);
        String auditStatus = "manager".equals(role) || "boss".equals(role) ? "approved" : "pending";
        
        userMapper.restoreUser(deletedUser.getId(), encryptedPassword, email, role, auditStatus, LocalDateTime.now());
        
        // 更新内存对象
        deletedUser.setPassword(encryptedPassword);
        deletedUser.setEmail(email);
        deletedUser.setRole(role);
        deletedUser.setIsDeleted(0);
        deletedUser.setAuditStatus(auditStatus);
        deletedUser.setUpdateTime(LocalDateTime.now());
        return deletedUser;
    }

    /**
     * 创建新用户
     *
     * @param username 用户名
     * @param password 明文密码
     * @param email    电子邮箱
     * @param role     用户角色
     * @return 创建成功的用户对象
     */
    private User createNewUser(String username, String password, String email, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setRole(role);
        user.setAuditStatus("manager".equals(role) || "boss".equals(role) ? "approved" : "pending");
        user.setIsDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }

    @Override
    public User login(String username, String password) {
        // 查询用户（仅未删除的用户）
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username)
                .eq("is_deleted", 0);
        User user = userMapper.selectOne(wrapper);
        
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 密码校验：先尝试 BCrypt，失败则尝试 MD5（兼容旧密码）
        validatePassword(user, password);

        // 检查审核状态
        if (!"approved".equals(user.getAuditStatus())) {
            throw new RuntimeException("账号尚未通过审核，请联系管理员");
        }

        return user;
    }

    /**
     * 验证密码，支持 BCrypt 和 MD5 两种加密方式
     * 
     * <p>新密码使用 BCrypt 加密，旧密码可能使用 MD5 + 固定盐值。
     * 当 MD5 验证成功时，自动将密码升级为 BCrypt 存储。
     *
     * @param user     用户对象
     * @param password 明文密码
     * @throws RuntimeException 密码错误时抛出异常
     */
    private void validatePassword(User user, String password) {
        if (!passwordEncoder.matches(password, user.getPassword())) {
            String md5Encrypted = EncryptUtil.md5WithSalt(password);
            String md5Plain = EncryptUtil.md5(password);
            if (!md5Encrypted.equals(user.getPassword()) && !md5Plain.equals(user.getPassword())) {
                throw new RuntimeException("密码错误");
            }
            // MD5 验证成功，升级为 BCrypt 存储
            String bcryptPassword = passwordEncoder.encode(password);
            user.setPassword(bcryptPassword);
            userMapper.updateById(user);
        }
    }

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
        
        if (StringUtils.hasText(username)) {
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
        
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            return false;
        }
        
        // 新密码复杂度验证
        List<String> passwordErrors = PasswordValidator.validate(newPassword);
        if (!passwordErrors.isEmpty()) {
            throw new RuntimeException(String.join("；", passwordErrors));
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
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
    public List<User> listAll(int page, int size) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        wrapper.orderByDesc("create_time");
        Page<User> pageObj = new Page<>(page, size);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        return result.getRecords();
    }

    @Override
    public long countAll() {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        return userMapper.selectCount(wrapper);
    }

    @Override
    public void updateUserRole(Long userId, String role) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 如果当前用户是管理员，且目标角色不是管理员，检查是否是最后一个管理员
        if ("manager".equals(user.getRole()) && !"manager".equals(role)) {
            ensureNotLastAdmin();
        }

        user.setRole(role);
        userMapper.updateById(user);
    }

    /**
     * 确保当前操作不会导致系统中没有管理员
     *
     * @throws RuntimeException 当系统中只剩下一个管理员时抛出异常
     */
    private void ensureNotLastAdmin() {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("role", "manager")
                .eq("is_deleted", 0);
        long adminCount = userMapper.selectCount(wrapper);
        if (adminCount <= 1) {
            throw new RuntimeException("无法移除最后一个管理员的角色");
        }
    }

    @Override
    public void deleteUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if ("manager".equals(user.getRole())) {
            ensureNotLastAdmin();
        }

        userMapper.deleteById(userId);
    }

    @Override
    public long count() {
        return userMapper.selectCount(null);
    }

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
        wrapper.orderByDesc("create_time");
        
        Page<User> pageObj = new Page<>(page, size);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        return result.getRecords();
    }

    @Override
    public long countByAuditStatus(String auditStatus) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("is_deleted", 0);
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq("audit_status", auditStatus);
        }
        return userMapper.selectCount(wrapper);
    }

    @Override
    public void resetPassword(Long userId, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }
}