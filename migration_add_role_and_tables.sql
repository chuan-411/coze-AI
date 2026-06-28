-- 数据库迁移脚本：添加分角色登录相关的表结构
-- 执行前请确保已备份数据库

-- 1. 给 user 表添加 role 字段
ALTER TABLE `user` ADD COLUMN `role` VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT '用户角色：user普通用户 manager管理员 boss商家' AFTER `prefer_cuisine`;

-- 2. 给 restaurant 表添加 user_id 字段
ALTER TABLE `restaurant` ADD COLUMN `user_id` BIGINT DEFAULT NULL COMMENT '店主用户ID' AFTER `description`;

-- 3. 新建 notice 表
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` VARCHAR(200) NOT NULL COMMENT '公告标题',
  `content` TEXT COMMENT '公告内容',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-发布 0-草稿',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- 插入一些示例公告数据
INSERT INTO `notice` (`title`, `content`, `status`) VALUES
('欢迎使用美食推荐系统', '欢迎大家使用美食推荐系统！本系统为您提供全国各地的美食推荐，帮助您发现身边的美味。', 1),
('系统功能更新通知', '本次更新新增了分角色登录功能，支持管理员、商家和普通用户三种角色，不同角色拥有不同的功能权限。', 1);

-- 4. 新建 orders 表
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` VARCHAR(50) NOT NULL COMMENT '订单编号',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `restaurant_id` BIGINT NOT NULL COMMENT '餐厅ID',
  `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '订单总金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态：0-待付款 1-已付款 2-已完成 3-已取消',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_restaurant_id` (`restaurant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- 5. 更新现有用户的角色（默认都是 user）
-- 如果你需要设置管理员账号，可以手动执行：
-- UPDATE `user` SET `role` = 'manager' WHERE `username` = '你的用户名';
-- UPDATE `user` SET `role` = 'boss' WHERE `username` = '你的用户名';
