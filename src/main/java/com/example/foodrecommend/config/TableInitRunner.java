package com.example.foodrecommend.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class TableInitRunner implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        createNoticeTable();
        createSuggestionTable();
        createFeedbackTable();
        createReservationTable();
        addRestaurantBusinessStatusColumns();
        addIsDeletedColumnToFavorite();
        addAuditStatusColumnToUser();
        fixAdminAndBossAuditStatus();
        addIsDeletedColumnToAllTables();
        addLoginFailColumnsToUser();
        System.out.println("===== 数据库初始化完成 =====");
    }

    private void createNoticeTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `notice` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `title` VARCHAR(200) NOT NULL COMMENT '公告标题',
                `content` TEXT COMMENT '公告内容',
                `status` INT DEFAULT 0 COMMENT '状态：1-发布，0-草稿',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                `is_deleted` INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表'
        """;
        jdbcTemplate.execute(sql);
        System.out.println("===== notice表创建完成 =====");
    }

    private void createSuggestionTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `suggestion` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `user_id` BIGINT COMMENT '用户ID',
                `user_name` VARCHAR(100) COMMENT '用户名',
                `user_email` VARCHAR(200) COMMENT '用户邮箱',
                `type` VARCHAR(50) NOT NULL COMMENT '建议类型',
                `title` VARCHAR(200) NOT NULL COMMENT '建议标题',
                `content` TEXT NOT NULL COMMENT '建议内容',
                `status` VARCHAR(20) DEFAULT 'pending' COMMENT '处理状态',
                `reply` TEXT COMMENT '管理员回复',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户建议表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("suggestion", "idx_suggestion_user_id", "user_id");
        createIndexIfNotExists("suggestion", "idx_suggestion_status", "status");
    }

    private void createFeedbackTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `feedback` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `user_id` BIGINT COMMENT '用户ID',
                `user_name` VARCHAR(100) COMMENT '用户名',
                `restaurant_id` BIGINT NOT NULL COMMENT '餐厅ID',
                `content` TEXT NOT NULL COMMENT '反馈内容',
                `rating` INT COMMENT '评分(1-5)',
                `reply` TEXT COMMENT '商家回复',
                `reply_time` DATETIME COMMENT '回复时间',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户对餐厅反馈表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("feedback", "idx_feedback_restaurant_id", "restaurant_id");
        createIndexIfNotExists("feedback", "idx_feedback_user_id", "user_id");
    }

    private void createReservationTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `reservation` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `reserve_no` VARCHAR(100) NOT NULL COMMENT '预约编号',
                `user_id` BIGINT NOT NULL COMMENT '用户ID',
                `restaurant_id` BIGINT NOT NULL COMMENT '餐厅ID',
                `reserve_date` DATETIME NOT NULL COMMENT '预约日期',
                `reserve_time` VARCHAR(20) NOT NULL COMMENT '预约时间',
                `people_count` INT NOT NULL COMMENT '人数',
                `contact_name` VARCHAR(100) NOT NULL COMMENT '联系人',
                `contact_phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
                `remark` TEXT COMMENT '备注',
                `status` INT DEFAULT 0 COMMENT '预约状态：0-待确认，1-已确认，2-已完成，3-已取消',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                `is_deleted` INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='餐厅预约表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("reservation", "idx_reservation_user_id", "user_id");
        createIndexIfNotExists("reservation", "idx_reservation_restaurant_id", "restaurant_id");
        createIndexIfNotExists("reservation", "idx_reservation_status", "status");
        System.out.println("===== reservation表创建完成 =====");
    }

    private void createIndexIfNotExists(String tableName, String indexName, String columnName) {
        try {
            String sql = "CREATE INDEX IF NOT EXISTS `" + indexName + "` ON `" + tableName + "`(`" + columnName + "`)";
            jdbcTemplate.execute(sql);
        } catch (Exception e) {
            System.out.println("索引 " + indexName + " 已存在或创建失败: " + e.getMessage());
        }
    }

    private void addRestaurantBusinessStatusColumns() {
        try {
            addColumnIfNotExists("restaurant", "business_status", "INT DEFAULT 1 COMMENT '营业状态：0-休息中，1-营业中'");
            addColumnIfNotExists("restaurant", "open_time", "VARCHAR(20) DEFAULT '10:00:00' COMMENT '开始营业时间'");
            addColumnIfNotExists("restaurant", "close_time", "VARCHAR(20) DEFAULT '22:00:00' COMMENT '结束营业时间'");
            System.out.println("===== restaurant表营业状态字段添加完成 =====");
        } catch (Exception e) {
            System.out.println("restaurant表字段添加失败或已存在: " + e.getMessage());
        }
    }

    private void addColumnIfNotExists(String tableName, String columnName, String columnDefinition) {
        try {
            String checkSql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
            Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, tableName, columnName);
            if (count == null || count == 0) {
                String addSql = "ALTER TABLE `" + tableName + "` ADD COLUMN `" + columnName + "` " + columnDefinition;
                jdbcTemplate.execute(addSql);
                System.out.println("字段 " + columnName + " 添加成功");
            } else {
                System.out.println("字段 " + columnName + " 已存在");
            }
        } catch (Exception e) {
            System.out.println("添加字段 " + columnName + " 失败: " + e.getMessage());
        }
    }

    private void addIsDeletedColumnToFavorite() {
        try {
            addColumnIfNotExists("favorite", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            createIndexIfNotExists("favorite", "idx_favorite_user_id", "user_id");
            createUniqueIndexIfNotExists("favorite", "uk_favorite_user_restaurant", "user_id, restaurant_id, is_deleted");
            System.out.println("===== favorite表逻辑删除字段和索引添加完成 =====");
        } catch (Exception e) {
            System.out.println("favorite表逻辑删除字段添加失败或已存在: " + e.getMessage());
        }
    }

    private void createUniqueIndexIfNotExists(String tableName, String indexName, String columnName) {
        try {
            String sql = "CREATE UNIQUE INDEX IF NOT EXISTS `" + indexName + "` ON `" + tableName + "`(`" + columnName + "`)";
            jdbcTemplate.execute(sql);
            System.out.println("唯一索引 " + indexName + " 创建成功");
        } catch (Exception e) {
            System.out.println("唯一索引 " + indexName + " 已存在或创建失败: " + e.getMessage());
        }
    }

    private void addAuditStatusColumnToUser() {
        try {
            addColumnIfNotExists("user", "audit_status", "VARCHAR(20) DEFAULT 'pending' COMMENT '审核状态: pending-待审核, approved-已通过, rejected-已拒绝'");
            addColumnIfNotExists("user", "role", "VARCHAR(20) DEFAULT 'user' COMMENT '角色: user/boss/manager'");
            addColumnIfNotExists("user", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            System.out.println("===== user表字段添加完成 =====");
        } catch (Exception e) {
            System.out.println("user表字段添加失败或已存在: " + e.getMessage());
        }
    }

    private void fixAdminAndBossAuditStatus() {
        try {
            String sql = "UPDATE user SET audit_status = 'approved' WHERE role IN ('manager', 'boss') AND audit_status = 'pending'";
            int updated = jdbcTemplate.update(sql);
            System.out.println("===== 修复了 " + updated + " 个管理员/商家账号的审核状态 =====");
        } catch (Exception e) {
            System.out.println("修复管理员/商家审核状态失败: " + e.getMessage());
        }
    }

    private void addIsDeletedColumnToAllTables() {
        try {
            addColumnIfNotExists("notice", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("suggestion", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("feedback", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("reservation", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("orders", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("review", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            addColumnIfNotExists("restaurant", "is_deleted", "INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'");
            System.out.println("===== 所有表逻辑删除字段添加完成 =====");
        } catch (Exception e) {
            System.out.println("逻辑删除字段添加失败或已存在: " + e.getMessage());
        }
    }

    private void addLoginFailColumnsToUser() {
        try {
            addColumnIfNotExists("user", "fail_count", "INT DEFAULT 0 COMMENT '登录失败次数'");
            addColumnIfNotExists("user", "lock_time", "DATETIME COMMENT '账号锁定时间（为空表示未锁定）'");
            System.out.println("===== user表登录失败限制字段添加完成 =====");
        } catch (Exception e) {
            System.out.println("user表登录失败限制字段添加失败或已存在: " + e.getMessage());
        }
    }
}
