CREATE TABLE IF NOT EXISTS `suggestion` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `user_id` BIGINT COMMENT '用户ID',
    `user_name` VARCHAR(100) COMMENT '用户名',
    `user_email` VARCHAR(200) COMMENT '用户邮箱',
    `type` VARCHAR(50) NOT NULL COMMENT '建议类型：功能建议、Bug反馈、服务建议、其他',
    `title` VARCHAR(200) NOT NULL COMMENT '建议标题',
    `content` TEXT NOT NULL COMMENT '建议内容',
    `status` VARCHAR(20) DEFAULT 'pending' COMMENT '处理状态：pending-待处理、processing-处理中、resolved-已解决、rejected-已拒绝',
    `reply` TEXT COMMENT '管理员回复',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户建议表';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户对餐厅反馈表';

CREATE INDEX IF NOT EXISTS `idx_suggestion_user_id` ON `suggestion`(`user_id`);
CREATE INDEX IF NOT EXISTS `idx_suggestion_status` ON `suggestion`(`status`);
CREATE INDEX IF NOT EXISTS `idx_feedback_restaurant_id` ON `feedback`(`restaurant_id`);
CREATE INDEX IF NOT EXISTS `idx_feedback_user_id` ON `feedback`(`user_id`);
