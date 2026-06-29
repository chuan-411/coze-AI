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
        createSuggestionTable();
        createFeedbackTable();
        System.out.println("===== 建议表和反馈表初始化完成 =====");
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

    private void createIndexIfNotExists(String tableName, String indexName, String columnName) {
        try {
            String sql = "CREATE INDEX IF NOT EXISTS `" + indexName + "` ON `" + tableName + "`(`" + columnName + "`)";
            jdbcTemplate.execute(sql);
        } catch (Exception e) {
            System.out.println("索引 " + indexName + " 已存在或创建失败: " + e.getMessage());
        }
    }
}
