package com.example.foodrecommend.config;

import com.example.foodrecommend.dao.RestaurantKeywordMapper;
import com.example.foodrecommend.entity.Restaurant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TableInitRunner implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private com.example.foodrecommend.dao.RestaurantMapper restaurantMapper;

    @Autowired
    private RestaurantKeywordMapper restaurantKeywordMapper;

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
        createRestaurantKeywordTable();
        createDishCuisineMapTable();
        createSeasonRecommendationTable();
        initRestaurantKeywordData();
        initDishCuisineMapData();
        initSeasonRecommendationData();
        updateRestaurantKeywords();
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
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',           -- 自增主键ID
                `reserve_no` VARCHAR(100) NOT NULL COMMENT '预约编号',          -- 预约编号，不允许为空
                `user_id` BIGINT NOT NULL COMMENT '用户ID',                    -- 用户ID，不允许为空
                `restaurant_id` BIGINT NOT NULL COMMENT '餐厅ID',              -- 餐厅ID，不允许为空
                `reserve_date` DATETIME NOT NULL COMMENT '预约日期',            -- 预约日期，不允许为空
                `reserve_time` VARCHAR(20) NOT NULL COMMENT '预约时间',          -- 预约时间，不允许为空
                `people_count` INT NOT NULL COMMENT '人数',                    -- 预约人数，不允许为空
                `contact_name` VARCHAR(100) NOT NULL COMMENT '联系人',          -- 联系人姓名，不允许为空
                `contact_phone` VARCHAR(20) NOT NULL COMMENT '联系电话',        -- 联系电话，不允许为空
                `remark` TEXT COMMENT '备注',                                 -- 备注信息，可为空
                `status` INT DEFAULT 0 COMMENT '预约状态：0-待确认，1-已确认，2-已完成，3-已取消',   -- 预约状态，默认为0
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间', -- 创建时间，默认为当前时间
                `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间', -- 更新时间，自动更新
                `is_deleted` INT DEFAULT 0 COMMENT '是否删除（0-正常，1-删除）'   -- 逻辑删除标记，默认为0
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='餐厅预约表'  -- 表引擎和字符集设置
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

    private void createRestaurantKeywordTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `restaurant_keyword` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `restaurant_id` BIGINT NOT NULL COMMENT '餐厅ID',
                `keyword` VARCHAR(50) NOT NULL COMMENT '关键词',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                UNIQUE KEY `uk_restaurant_keyword` (`restaurant_id`, `keyword`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='餐厅关键词表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("restaurant_keyword", "idx_restaurant_keyword_restaurant_id", "restaurant_id");
        createIndexIfNotExists("restaurant_keyword", "idx_restaurant_keyword_keyword", "keyword");
        System.out.println("===== restaurant_keyword表创建完成 =====");
    }

    private void createDishCuisineMapTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `dish_cuisine_map` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `dish_name` VARCHAR(100) NOT NULL COMMENT '菜品名称',
                `cuisine` VARCHAR(50) NOT NULL COMMENT '菜系名称',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                UNIQUE KEY `uk_dish_cuisine` (`dish_name`, `cuisine`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜品菜系映射表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("dish_cuisine_map", "idx_dish_cuisine_map_dish_name", "dish_name");
        createIndexIfNotExists("dish_cuisine_map", "idx_dish_cuisine_map_cuisine", "cuisine");
        System.out.println("===== dish_cuisine_map表创建完成 =====");
    }

    private void createSeasonRecommendationTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS `season_recommendation` (
                `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                `season_name` VARCHAR(20) NOT NULL COMMENT '季节名称(spring/summer/autumn/winter)',
                `month_start` INT NOT NULL COMMENT '开始月份',
                `month_end` INT NOT NULL COMMENT '结束月份',
                `title` VARCHAR(100) COMMENT '推荐标题',
                `description` VARCHAR(500) COMMENT '季节描述',
                `emoji` VARCHAR(10) COMMENT '季节表情',
                `dish_name` VARCHAR(100) COMMENT '推荐菜品名称',
                `dish_icon` VARCHAR(20) COMMENT '菜品图标',
                `dish_reason` VARCHAR(200) COMMENT '推荐理由',
                `sort_order` INT DEFAULT 0 COMMENT '排序序号',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                UNIQUE KEY `uk_season_dish` (`season_name`, `dish_name`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='季节推荐表'
        """;
        jdbcTemplate.execute(sql);
        createIndexIfNotExists("season_recommendation", "idx_season_recommendation_season_name", "season_name");
        cleanDuplicateSeasonData();
        System.out.println("===== season_recommendation表创建完成 =====");
    }
    
    private void cleanDuplicateSeasonData() {
        try {
            String sql = """
                DELETE s1 FROM season_recommendation s1
                JOIN season_recommendation s2 
                ON s1.season_name = s2.season_name AND s1.dish_name = s2.dish_name AND s1.id > s2.id
            """;
            int deleted = jdbcTemplate.update(sql);
            if (deleted > 0) {
                System.out.println("===== 清理了 " + deleted + " 条重复的季节推荐数据 =====");
            }
        } catch (Exception e) {
            System.out.println("清理重复季节推荐数据失败: " + e.getMessage());
        }
    }

    private void initRestaurantKeywordData() {
        String[][] keywords = {
            { "1", "粤菜", "早茶", "虾饺", "叉烧包", "肠粉", "凤爪", "烧鹅", "点心" },
            { "2", "北京菜", "烤鸭", "果木烤鸭", "鸭架汤", "薄饼", "葱丝", "甜面酱" },
            { "3", "西餐", "披萨", "意式披萨", "芝士", "拉丝", "意面", "炸鸡" },
            { "4", "北京菜", "烤鸭", "挂炉烤鸭", "薄饼", "葱丝", "甜面酱" },
            { "5", "火锅", "川味火锅", "番茄锅底", "牛油锅底", "毛肚", "鸭肠", "黄喉" },
            { "6", "北京菜", "烤鸭", "京味小菜", "创意鸭料理" },
            { "7", "火锅", "涮羊肉", "手切羊肉", "麻酱蘸料", "麻酱糖饼" },
            { "8", "川菜", "小龙虾", "麻辣小龙虾", "蒜蓉小龙虾", "辣子鸡", "烧烤" },
            { "9", "小吃", "北京小吃", "豌豆黄", "驴打滚", "艾窝窝", "豆汁", "焦圈" },
            { "10", "川菜", "水煮鱼", "麻婆豆腐", "回锅肉", "麻辣" },
            { "11", "日料", "刺身", "三文鱼", "寿司", "日式拉面", "海鲜" },
            { "12", "本帮菜", "红烧肉", "响油鳝糊", "油爆虾", "浓油赤酱" },
            { "13", "小吃", "小笼包", "蟹粉小笼", "鲜肉小笼" },
            { "14", "本帮菜", "蟹粉生煎", "桂花拉糕", "点心" },
            { "15", "本帮菜", "红烧肉", "响油鳝糊", "蟹粉豆腐" },
            { "16", "粤菜", "早茶", "虾饺皇", "凤爪", "叉烧包", "肠粉" },
            { "17", "粤菜", "早茶", "大虾饺", "烧鹅", "酥豆腐" },
            { "18", "粤菜", "早茶", "虾饺", "叉烧包", "红米肠" },
            { "19", "粤菜", "早茶", "乳鸽", "流沙包", "煲仔饭", "甜品" },
            { "20", "粤菜", "早茶", "文昌鸡", "乳鸽", "虾饺" },
            { "21", "甜品", "双皮奶", "奶糊", "糖水" },
            { "22", "川菜", "火锅", "牛油锅底", "毛肚", "鸭肠", "黄喉" },
            { "23", "火锅", "牛油红锅", "鲜牛肉" },
            { "24", "川菜", "麻婆豆腐", "夫妻肺片", "回锅肉" },
            { "25", "川菜", "甜皮鸭", "宫保鸡丁", "鱼香肉丝" },
            { "26", "川菜", "烤鱼", "麻辣烤鱼", "烤脑花", "烧烤" },
            { "27", "小吃", "水饺", "红油水饺" },
            { "28", "浙菜", "西湖醋鱼", "龙井虾仁", "东坡肉", "叫化鸡" },
            { "29", "浙菜", "西湖醋鱼", "宋嫂鱼羹", "龙井虾仁", "东坡肉" },
            { "30", "浙菜", "东坡肉", "西湖酥藕", "定胜糕", "小笼包" },
            { "31", "浙菜", "红烧肉", "脆皮大肠", "黄鱼烧年糕" },
            { "32", "浙菜", "杭帮菜", "家常" },
            { "33", "浙菜", "杭帮菜", "传统" },
            { "34", "西北菜", "拉面", "牛肉拉面", "油泼面", "臊子面" },
            { "35", "西北菜", "泡馍", "牛肉泡馍", "掰馍" },
            { "36", "小吃", "灌汤包", "八宝粥", "凉皮", "烤串" },
            { "37", "小吃", "小酥肉" },
            { "38", "西北菜", "小炒泡馍", "羊肉" },
            { "39", "西北菜", "牛羊肉泡馍" },
            { "40", "湘菜", "剁椒鱼头", "辣椒炒肉", "口味虾", "香辣" },
            { "41", "湘菜", "辣椒炒肉", "醋蒸鸡", "酸菜炒粉皮" },
            { "42", "湘菜", "辣椒炒肉", "香芋蒸排骨", "擂茄子" },
            { "43", "湘菜", "小炒黄牛肉", "剁椒鱼头", "口味虾" },
            { "44", "湘菜", "辣椒炒肉", "擂茄子", "农家一碗香" },
            { "45", "湘菜", "麻辣子鸡", "口味蛇", "剁椒鱼头" },
            { "46", "火锅", "潮汕牛肉", "吊龙", "匙仁", "五花趾", "沙茶" },
            { "47", "火锅", "潮汕牛肉", "匙仁", "吊龙", "沙茶" },
            { "48", "粤菜", "卤鹅", "鹅肝", "鹅肉饭" },
            { "49", "粤菜", "早茶", "虾饺", "红米肠", "榴莲酥" },
            { "50", "粤菜", "猪肚鸡", "腊味煲仔饭" },
            { "51", "茶餐厅", "烧鹅", "叉烧饭", "菠萝油", "冻奶茶", "汉堡" },
            { "52", "西北菜", "拉面", "牛肉拉面" },
            { "53", "天津菜", "包子", "三鲜包子" },
            { "54", "天津菜", "黑蒜子牛肉粒", "八珍豆腐", "爆三样" },
            { "55", "天津菜", "八珍豆腐", "九转大肠" },
            { "56", "天津菜", "老爆三", "罾蹦鲤鱼" },
            { "57", "小吃", "素包" },
            { "58", "东北菜", "饺子", "锅包肉", "地三鲜", "酸菜" },
            { "59", "东北菜", "锅包肉", "地三鲜", "杀猪菜" },
            { "60", "西餐", "俄式", "红菜汤", "罐焖牛肉", "牛排" },
            { "61", "西餐", "俄式", "红菜汤", "罐焖牛肉", "黑列巴", "牛排" },
            { "62", "东北菜", "铁锅炖", "排骨", "大鹅", "地锅鸡" },
            { "63", "东北菜", "牛肉蒸饺", "锅包肉" },
            { "64", "西北菜", "大盘鸡", "羊肉串", "手抓饭", "皮带面" },
            { "65", "西北菜", "大盘鸡", "皮带面" },
            { "66", "西北菜", "大盘鸡", "大盘肚", "大盘鱼" },
            { "67", "西北菜", "辣子鸡", "大盘鸡", "手抓饭", "烤串" },
            { "68", "西北菜", "架子肉", "烤包子", "手抓饭", "大盘鸡" },
            { "69", "西北菜", "烤肉", "红柳烤肉", "架子肉" }
        };

        int count = 0;
        for (String[] row : keywords) {
            String restaurantId = row[0];
            for (int i = 1; i < row.length; i++) {
                String keyword = row[i];
                try {
                    String sql = "INSERT IGNORE INTO restaurant_keyword (restaurant_id, keyword) VALUES (?, ?)";
                    jdbcTemplate.update(sql, restaurantId, keyword);
                    count++;
                } catch (Exception e) {
                    // ignore duplicate
                }
            }
        }
        System.out.println("===== restaurant_keyword数据初始化完成，共插入 " + count + " 条 =====");
    }

    private void initDishCuisineMapData() {
        String[][] mappings = {
            { "火锅", "火锅" },
            { "烧烤", "川菜" }, { "烧烤", "西北菜" }, { "烧烤", "东北菜" },
            { "日料", "日料" },
            { "粤菜", "粤菜" },
            { "川菜", "川菜" },
            { "北京菜", "北京菜" },
            { "浙菜", "浙菜" },
            { "湘菜", "湘菜" },
            { "西北菜", "西北菜" },
            { "东北菜", "东北菜" },
            { "烤鸭", "北京菜" },
            { "海鲜", "粤菜" }, { "海鲜", "浙菜" },
            { "甜品", "粤菜" }, { "甜品", "甜品" },
            { "咖啡", "西餐" },
            { "奶茶", "粤菜" }, { "奶茶", "茶餐厅" },
            { "汉堡", "西餐" },
            { "披萨", "西餐" },
            { "寿司", "日料" },
            { "拉面", "日料" }, { "拉面", "西北菜" },
            { "饺子", "东北菜" }, { "饺子", "北京菜" },
            { "炸鸡", "西餐" }, { "炸鸡", "川菜" },
            { "牛排", "西餐" },
            { "烤鱼", "川菜" },
            { "小龙虾", "川菜" }, { "小龙虾", "湘菜" },
            { "冒菜", "川菜" },
            { "串串", "川菜" },
            { "麻辣烫", "川菜" },
            { "酸菜鱼", "川菜" }, { "酸菜鱼", "湘菜" },
            { "红烧肉", "本帮菜" }, { "红烧肉", "浙菜" },
            { "佛跳墙", "粤菜" },
            { "水煮鱼", "川菜" },
            { "麻婆豆腐", "川菜" },
            { "叉烧包", "粤菜" },
            { "虾饺", "粤菜" },
            { "肠粉", "粤菜" },
            { "小笼包", "浙菜" }, { "小笼包", "小吃" },
            { "锅包肉", "东北菜" },
            { "大盘鸡", "西北菜" },
            { "泡馍", "西北菜" },
            { "烤串", "西北菜" }, { "烤串", "川菜" },
            { "炒饭", "粤菜" }, { "炒饭", "茶餐厅" },
            { "辣", "川菜" }, { "辣", "湘菜" },
            { "麻辣", "火锅" }, { "麻辣", "麻辣烫" },
            { "甜", "浙菜" }, { "甜", "本帮菜" }, { "甜", "甜品" },
            { "清淡", "粤菜" },
            { "咸鲜", "北京菜" }, { "咸鲜", "鲁菜" }, { "咸鲜", "天津菜" }, { "咸鲜", "东北菜" },
            { "酸", "东南亚菜" },
            { "西餐", "西餐" },
            { "日料", "日料" },
            { "西北", "西北菜" }, { "西北", "新疆菜" },
            { "小吃", "小吃" }, { "小吃", "茶餐厅" }
        };

        int count = 0;
        for (String[] mapping : mappings) {
            try {
                String sql = "INSERT IGNORE INTO dish_cuisine_map (dish_name, cuisine) VALUES (?, ?)";
                jdbcTemplate.update(sql, mapping[0], mapping[1]);
                count++;
            } catch (Exception e) {
                // ignore duplicate
            }
        }
        System.out.println("===== dish_cuisine_map数据初始化完成，共插入 " + count + " 条 =====");
    }

    private void initSeasonRecommendationData() {
        String[][] springData = {
            { "spring", "3", "5", "万物尝鲜 · 清淡开胃", "春回大地，食材鲜嫩上市，宜食清淡、养肝明目之味。", "🌱", "东北饺子", "🥟", "初春野菜入馅，鲜香解腻", "1" },
            { "spring", "3", "5", "万物尝鲜 · 清淡开胃", "春回大地，食材鲜嫩上市，宜食清淡、养肝明目之味。", "🌱", "浙菜腌笃鲜", "🍲", "春笋 + 鲜肉，慢炖出汤中极品", "2" },
            { "spring", "3", "5", "万物尝鲜 · 清淡开胃", "春回大地，食材鲜嫩上市，宜食清淡、养肝明目之味。", "🌱", "日料刺身", "🥗", "鱼类正肥，生食营养更完整", "3" },
            { "spring", "3", "5", "万物尝鲜 · 清淡开胃", "春回大地，食材鲜嫩上市，宜食清淡、养肝明目之味。", "🌱", "粤菜靓汤", "🍵", "温补清润，适合春夏过渡", "4" }
        };

        String[][] summerData = {
            { "summer", "6", "8", "清凉解暑 · 轻食低卡", "夏季炎热，宜食清淡爽口、低热量菜品，补水消暑两不误。", "☀️", "轻食沙拉", "🥗", "低卡路里高纤维，减脂首选", "1" },
            { "summer", "6", "8", "清凉解暑 · 轻食低卡", "夏季炎热，宜食清淡爽口、低热量菜品，补水消暑两不误。", "☀️", "西北凉面", "🍜", "清爽开胃，炎热天一口回魂", "2" },
            { "summer", "6", "8", "清凉解暑 · 轻食低卡", "夏季炎热，宜食清淡爽口、低热量菜品，补水消暑两不误。", "☀️", "日料寿司", "🍣", "冷食 + 清爽，夏天最爱的日料", "3" },
            { "summer", "6", "8", "清凉解暑 · 轻食低卡", "夏季炎热，宜食清淡爽口、低热量菜品，补水消暑两不误。", "☀️", "粤式糖水", "🍧", "清热润肺，饭后甜品不二之选", "4" }
        };

        String[][] autumnData = {
            { "autumn", "9", "11", "贴秋膘 · 温补肥美", "秋高气爽，膏蟹肥美，正是进补好时节，粤菜、湘菜、川菜正当季。", "🍂", "粤式大闸蟹", "🦀", "膏黄肥美，金秋第一美味", "1" },
            { "autumn", "9", "11", "贴秋膘 · 温补肥美", "秋高气爽，膏蟹肥美，正是进补好时节，粤菜、湘菜、川菜正当季。", "🍂", "湘味小炒", "🌶️", "微凉秋夜，辣得刚刚好", "2" },
            { "autumn", "9", "11", "贴秋膘 · 温补肥美", "秋高气爽，膏蟹肥美，正是进补好时节，粤菜、湘菜、川菜正当季。", "🍂", "川菜毛血旺", "🥘", "开胃暖身，秋冬人气菜品", "3" },
            { "autumn", "9", "11", "贴秋膘 · 温补肥美", "秋高气爽，膏蟹肥美，正是进补好时节，粤菜、湘菜、川菜正当季。", "🍂", "北京烤鸭", "🍛", "皮酥肉嫩，最适合团聚时节", "4" }
        };

        String[][] winterData = {
            { "winter", "12", "2", "暖胃暖心 · 火锅最盛", "寒风凛冽，火锅正当时，热汤、焖煮、炖煲齐上阵，驱寒进补首选。", "❄️", "海底捞火锅", "🍲", "热辣汤底，冬日聚餐人气王", "1" },
            { "winter", "12", "2", "暖胃暖心 · 火锅最盛", "寒风凛冽，火锅正当时，热汤、焖煮、炖煲齐上阵，驱寒进补首选。", "❄️", "老四川火锅", "🥘", "牛油麻辣，暖到胃里的正宗味", "2" },
            { "winter", "12", "2", "暖胃暖心 · 火锅最盛", "寒风凛冽，火锅正当时，热汤、焖煮、炖煲齐上阵，驱寒进补首选。", "❄️", "潮汕牛肉火锅", "🍜", "清汤鲜甜，冬日健康火锅首选", "3" },
            { "winter", "12", "2", "暖胃暖心 · 火锅最盛", "寒风凛冽，火锅正当时，热汤、焖煮、炖煲齐上阵，驱寒进补首选。", "❄️", "北京铜锅涮肉", "🍚", "传统炭锅，羊肉涮得刚刚好", "4" }
        };

        int count = 0;
        String[][][] allSeasons = {springData, summerData, autumnData, winterData};
        for (String[][] seasonData : allSeasons) {
            for (String[] row : seasonData) {
                try {
                    String sql = "INSERT IGNORE INTO season_recommendation (season_name, month_start, month_end, title, description, emoji, dish_name, dish_icon, dish_reason, sort_order) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    jdbcTemplate.update(sql, row[0], Integer.parseInt(row[1]), Integer.parseInt(row[2]), row[3], row[4], row[5], row[6], row[7], row[8], Integer.parseInt(row[9]));
                    count++;
                } catch (Exception e) {
                    // ignore duplicate
                }
            }
        }
        System.out.println("===== season_recommendation数据初始化完成，共插入 " + count + " 条 =====");
    }

    private void updateRestaurantKeywords() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        int count = 0;
        for (Restaurant r : all) {
            List<String> keywords = restaurantKeywordMapper.selectKeywordsByRestaurantId(r.getId());
            if (!keywords.isEmpty()) {
                String existingDesc = r.getDescription() != null ? r.getDescription() : "";
                String cleanDesc = existingDesc.split(" \\| 关键词：")[0];
                String newKeywords = String.join("、", keywords);
                String newDesc = cleanDesc + " | 关键词：" + newKeywords;
                r.setDescription(newDesc);
                restaurantMapper.updateById(r);
                count++;
            }
        }
        System.out.println("===== 餐厅关键词更新完成，成功更新 " + count + " 家餐厅 =====");
    }
}
