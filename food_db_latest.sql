-- MySQL dump 10.13  Distrib 8.0.31, for Win64 (x86_64)
--
-- Host: localhost    Database: food_db
-- ------------------------------------------------------
-- Server version	8.0.31

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `favorite`
--

DROP TABLE IF EXISTS `favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `restaurant_id` bigint NOT NULL COMMENT '餐厅ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_restaurant` (`user_id`,`restaurant_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_restaurant_id` (`restaurant_id`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `favorite`
--

LOCK TABLES `favorite` WRITE;
/*!40000 ALTER TABLE `favorite` DISABLE KEYS */;
INSERT INTO `favorite` VALUES (11,1,61,'2026-06-26 09:27:13'),(13,1,2,'2026-06-10 08:00:00'),(14,1,3,'2026-06-12 10:00:00'),(15,1,4,'2026-06-15 14:30:00'),(16,1,8,'2026-06-18 09:20:00'),(17,1,10,'2026-06-20 16:45:00'),(18,1,11,'2026-06-22 11:00:00'),(19,1,13,'2026-06-24 13:30:00'),(20,1,16,'2026-06-26 19:00:00'),(21,1,1,'2026-06-28 12:00:00'),(22,1,21,'2026-06-29 15:02:02'),(23,1,37,'2026-06-29 15:02:06'),(24,1,78,'2026-06-29 15:02:12');
/*!40000 ALTER TABLE `favorite` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feedback`
--

DROP TABLE IF EXISTS `feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `feedback` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `user_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户名',
  `restaurant_id` bigint NOT NULL COMMENT '餐厅ID',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '反馈内容',
  `rating` int DEFAULT NULL COMMENT '评分(1-5)',
  `reply` text COLLATE utf8mb4_unicode_ci COMMENT '商家回复',
  `reply_time` datetime DEFAULT NULL COMMENT '回复时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户对餐厅反馈表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feedback`
--

LOCK TABLES `feedback` WRITE;
/*!40000 ALTER TABLE `feedback` DISABLE KEYS */;
/*!40000 ALTER TABLE `feedback` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notice`
--

DROP TABLE IF EXISTS `notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notice` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(200) NOT NULL COMMENT '公告标题',
  `content` text COMMENT '公告内容',
  `status` tinyint DEFAULT '1' COMMENT '状态: 1-发布 0-草稿',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2070809620697751555 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统公告表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notice`
--

LOCK TABLES `notice` WRITE;
/*!40000 ALTER TABLE `notice` DISABLE KEYS */;
INSERT INTO `notice` VALUES (2070801824237387777,'美食推荐上新通用AI啦','智能通用小助手，任何问题都能回答！',1,'2026-06-27 17:30:03','2026-06-27 17:30:03'),(2070809620697751554,'新餐厅加入','恭喜又有新店铺加入，更多美食等你来',1,'2026-06-27 18:01:02','2026-06-27 18:01:02');
/*!40000 ALTER TABLE `notice` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(32) NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `restaurant_id` bigint NOT NULL COMMENT '餐厅ID',
  `total_amount` decimal(10,2) DEFAULT '0.00' COMMENT '总金额',
  `status` tinyint DEFAULT '0' COMMENT '状态：0-待支付 1-已支付 2-已完成 3-已取消',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_restaurant_id` (`restaurant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `restaurant`
--

DROP TABLE IF EXISTS `restaurant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `restaurant` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `city` varchar(50) NOT NULL,
  `avg_price` decimal(10,2) DEFAULT NULL,
  `rating` decimal(2,1) DEFAULT NULL,
  `category` varchar(50) DEFAULT NULL,
  `image_url` varchar(2000) DEFAULT NULL,
  `description` text,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `user_id` bigint DEFAULT NULL COMMENT '关联企业用户ID（boss）',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=85 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `restaurant`
--

LOCK TABLES `restaurant` WRITE;
/*!40000 ALTER TABLE `restaurant` DISABLE KEYS */;
INSERT INTO `restaurant` VALUES (7,'粤味轩','广州市天河区体育西路100号','广州',120.00,4.6,'粤菜','/images/yuewei.jpg,/images/yuewei_1.jpg,/images/yuewei_2.jpg','正宗广式茶餐厅 | 关键词：粤菜、早茶、虾饺、叉烧包、肠粉、凤爪、烧鹅、点心','2026-06-24 10:28:42',6),(10,'京味烤鸭店','北京市东城区王府井大街150号','北京',160.00,4.9,'北京菜','/images/beijing_duck.jpg,/images/beijing_duck_1.jpg,/images/beijing_duck_2.jpg','果木烤鸭，百年传承 | 关键词：北京菜、烤鸭、果木烤鸭、鸭架汤、薄饼、葱丝、甜面酱','2026-06-24 10:28:42',NULL),(16,'达美乐披萨（天津西青大学城慧学道店）','天津市西青区慧学道19号1层','天津',50.00,4.0,'西餐','/uploads/restaurants/8fa0854a-dfad-411d-a1cf-09bc47873c84_dameile.jpg,/uploads/restaurants/b5ab02b2-954b-4abb-86d7-03f50fdccdb1_dameile_1.jpg,/uploads/restaurants/8d4388c7-ad83-4e57-bb0c-9f8646ae6fce_dameile_2.jpg','西餐 | 关键词：西餐、披萨、意式披萨、芝士、拉丝、意面、炸鸡','2026-06-27 16:36:42',6),(19,'全聚德烤鸭','北京市东城区前门大街30号','北京',198.00,4.8,'北京菜','/images/quanjude_duck.jpg,/images/quanjude_duck_1.jpg,/images/quanjude_duck_2.jpg','创立于1864年的中华老字号，以挂炉烤鸭闻名遐迩，被誉为\"中华第一吃\"。皮酥肉嫩，搭配薄饼、葱丝和甜面酱，一口下去满嘴留香。 | 关键词：北京菜、烤鸭、挂炉烤鸭、薄饼、葱丝、甜面酱','2026-06-23 09:07:09',NULL),(20,'海底捞火锅','北京市朝阳区三里屯路19号','北京',150.00,4.7,'火锅','/images/haidilao.jpg,/images/haidilao_1.jpg,/images/haidilao_2.jpg','以服务著称的川味火锅连锁品牌，招牌番茄锅底、牛油麻辣锅底深受喜爱。提供美甲、擦鞋、免费小吃等贴心服务。 | 关键词：火锅、川味火锅、番茄锅底、牛油锅底、毛肚、鸭肠、黄喉','2026-06-23 09:07:09',NULL),(21,'四季民福烤鸭店','北京市东城区东四十条23号','北京',163.00,4.9,'北京菜','/images/shiji_duck.jpg,/images/shiji_duck_1.jpg,/images/shiji_duck_2.jpg','2025年上榜餐厅，口味、环境、服务评分近乎满分。招牌北京烤鸭皮酥肉嫩，搭配薄饼、葱丝和甜面酱满口香，还有京味小菜和创意鸭料理。 | 关键词：北京菜、烤鸭、京味小菜、创意鸭料理','2026-06-23 09:07:09',NULL),(22,'牛街清真满恒記','北京市西城区牛街西里二区8号楼','北京',85.00,4.8,'火锅','/images/nujieqingzhen.jpg,/images/nujieqingzhen_1.jpg,/images/nujieqingzhen_2.jpg','北京人心中的\"涮羊肉天花板\"！手切羊肉嫩得不像话，麻酱蘸料香浓丝滑不腻。麻酱糖饼是灵魂，外酥内流心，趁热吃惊艳度拉满。 | 关键词：火锅、涮羊肉、手切羊肉、麻酱蘸料、麻酱糖饼','2026-06-23 09:07:09',NULL),(23,'胡大饭馆','北京市东城区东直门内大街233号','北京',135.00,4.6,'川菜','/images/hudafanguan.jpg,/images/hudafanguan_1.jpg,/images/hudafanguan_2.jpg','簋街人气王，招牌麻辣小龙虾、蒜蓉小龙虾个大饱满，虾肉Q弹。重庆辣子鸡、裹鸡蛋馒头片也是必点，搭配酸梅汤解辣，饭后逛簋街夜景。 | 关键词：川菜、小龙虾、麻辣小龙虾、蒜蓉小龙虾、辣子鸡、烧烤','2026-06-23 09:07:09',NULL),(24,'护国寺小吃','北京市西城区护国寺大街93号','北京',35.00,4.4,'小吃','/images/huguoshi_snake.jpg,/images/huguoshi_snake_1.jpg,/images/huguoshi_snake_2.jpg','北京老字号小吃店，汇集豌豆黄、驴打滚、艾窝窝、豆汁儿、焦圈等数十种老北京传统小吃，是体验京味小吃的首选之地。 | 关键词：小吃、北京小吃、豌豆黄、驴打滚、艾窝窝、豆汁、焦圈','2026-06-23 09:07:09',NULL),(25,'川味观','上海市黄浦区南京东路350号','上海',120.00,4.5,'川菜','/images/chuanwei.jpg,/images/chuanwei_1.jpg,/images/chuanwei_2.jpg','地道的四川风味餐厅，招牌水煮鱼、麻婆豆腐、回锅肉口味正宗，麻辣鲜香，是上海吃川菜的热门选择。 | 关键词：川菜、水煮鱼、麻婆豆腐、回锅肉、麻辣','2026-06-23 09:07:09',NULL),(26,'樱之味日料','上海市黄浦区南京东路200号','上海',180.00,4.7,'日料','/images/Japan_food.jpg,/images/Japan_food_1.jpg,/images/Japan_food_2.jpg','新鲜刺身，日式环境优雅。招牌三文鱼刺身、寿司拼盘、日式拉面食材新鲜，口感细腻，是上海日料的人气之选。 | 关键词：日料、刺身、三文鱼、寿司、日式拉面、海鲜','2026-06-23 09:07:09',NULL),(27,'老正兴','上海市黄浦区福州路556号','上海',150.00,4.6,'本帮菜','/images/laozhenxin.jpg,/images/laozhenxin_1.jpg,/images/laozhenxin_2.jpg','中华老字号，创立于同治年间，是上海历史最悠久的本帮菜馆之一。招牌红烧肉、响油鳝糊、油爆虾浓油赤酱，口味地道。 | 关键词：本帮菜、红烧肉、响油鳝糊、油爆虾、浓油赤酱','2026-06-23 09:07:09',NULL),(28,'南翔小笼包','上海市黄浦区豫园老街85号','上海',50.00,4.5,'小吃','/images/nanxiangbaozi.jpg,/images/nanxiangbaozi_1.jpg,/images/nanxiangbaozi_2.jpg','百年老店名不虚传！皮薄得能看见汤汁在晃动，吸管先喝汤是必吃步骤。推荐经典鲜肉和蟹粉双拼，记得趁热吃。 | 关键词：小吃、小笼包、蟹粉小笼、鲜肉小笼','2026-06-23 09:07:09',NULL),(29,'绿波廊','上海市黄浦区福佑路242号','上海',180.00,4.7,'本帮菜','/images/lubolang.jpg,/images/lubolang_1.jpg,/images/lubolang_2.jpg','百年老字号，曾接待过众多国内外元首。点心制作是沪上top级，招牌九曲闸蟹粉生煎、桂花拉糕，蟹粉鲜香拉糕糯而不粘，口味精致不甜腻。 | 关键词：本帮菜、蟹粉生煎、桂花拉糕、点心','2026-06-23 09:07:09',NULL),(30,'茂隆餐厅','上海市黄浦区进贤路134号','上海',123.00,4.5,'本帮菜','/images/maolongcan.jpg,/images/maolongcan_1.jpg,/images/maolongcan_2.jpg','藏在进贤路上的老牌本帮菜馆，1989年开业至今，深耕上海37年。招牌红烧肉、响油鳝糊、蟹粉豆腐浓油赤酱，是老上海人的心头好。 | 关键词：本帮菜、红烧肉、响油鳝糊、蟹粉豆腐','2026-06-23 09:07:09',NULL),(31,'粤珍轩','广州市天河区体育西路100号','广州',180.00,4.6,'粤菜','/images/yuezhen.jpg,/images/yuezhen_1.jpg,/images/yuezhen_2.jpg','正宗广式早茶和粤菜，招牌虾饺皇、凤爪、叉烧包、肠粉等点心精致美味，是广州喝早茶的好去处。 | 关键词：粤菜、早茶、虾饺皇、凤爪、叉烧包、肠粉','2026-06-23 09:07:09',NULL),(32,'陶陶居','广州市荔湾区第十甫路20号','广州',92.00,4.7,'粤菜','/images/taotaoju.jpg,/images/taotaoju_1.jpg,/images/taotaoju_2.jpg','始于1880年的百年老字号茶楼，岭南园林式装修，一步一景。招牌陶陶居大虾饺、百年烧鹅、一口酥豆腐，想尝正宗粤菜来这里绝对不会错。 | 关键词：粤菜、早茶、大虾饺、烧鹅、酥豆腐','2026-06-23 09:07:09',NULL),(33,'点都德','广州市荔湾区第十甫路20号','广州',80.00,4.6,'粤菜','/images/diandodei.jpg,/images/diandodei_1.jpg,/images/diandodei_2.jpg','广州早茶界的天花板！虾饺、叉烧包制作技艺获非物质文化遗产殊荣。招牌红米肠、虾饺皇、凤爪，人均80元吃到扶墙出。 | 关键词：粤菜、早茶、虾饺、叉烧包、红米肠','2026-06-23 09:07:09',NULL),(34,'莲香楼','广州市荔湾区第十甫路67号','广州',95.00,4.5,'粤菜','/images/lianxianlo.jpg,/images/lianxianlo_1.jpg,/images/lianxianlo_2.jpg','始于1889年的国家五钻级酒家，百年老字号。招牌玻璃脆皮乳鸽、凤凰流沙包、砂锅牛腩煲、老广腊味煲仔饭，口味正宗。 | 关键词：粤菜、早茶、乳鸽、流沙包、煲仔饭、甜品','2026-06-23 09:07:09',NULL),(35,'广州酒家','广州市荔湾区文昌南路2号','广州',110.00,4.7,'粤菜','/images/guangzhojiujia.jpg,/images/guangzhojiujia_1.jpg,/images/guangzhojiujia_2.jpg','岭南园林式装修，中庭百年榕树见证岁月变迁。文昌鸡、红烧乳鸽、虾饺皇是招牌，人均95-110元，想尝正宗粤菜来这里。 | 关键词：粤菜、早茶、文昌鸡、乳鸽、虾饺','2026-06-23 09:07:09',NULL),(36,'百花甜品','广州市越秀区文明路210号','广州',19.00,4.4,'甜品','/images/baihuatianpin.jpg,/images/baihuatianpin_1.jpg,/images/baihuatianpin_2.jpg','文明路开了好多年的老店，街坊们都熟门熟路。必点凤凰奶糊双皮奶，鸡蛋和牛奶搅打得又香又细滑，秋冬来一碗热乎乎的暖到心窝里。 | 关键词：甜品、双皮奶、奶糊、糖水','2026-06-23 09:07:09',NULL),(37,'老四川火锅','成都市锦江区春熙路88号','成都',85.00,4.8,'川菜','/images/sichuan_hotpot.jpg,/images/sichuan_hotpot_1.jpg,/images/sichuan_hotpot_2.jpg','成都老字号火锅，麻辣鲜香，牛油锅底醇厚，菜品丰富。招牌毛肚、鸭肠、黄喉新鲜爽脆，是体验正宗川味火锅的必去之地。 | 关键词：川菜、火锅、牛油锅底、毛肚、鸭肠、黄喉','2026-06-24 10:28:42',NULL),(38,'巴蜀大将火锅','成都市锦江区东大街下东大街段166号','成都',90.00,4.8,'火锅','/images/bashudajiang_hotpot.jpg,/images/bashudajiang_hotpot_1.jpg,/images/bashudajiang_hotpot_2.jpg','非遗老字号火锅，牛油红锅稳如泰山，辣而不燥超上头！菜品新鲜度直接封神，尤其是鲜牛肉系列，来成都只吃一顿火锅选它准没错。 | 关键词：火锅、牛油红锅、鲜牛肉','2026-06-24 10:28:42',NULL),(39,'陈麻婆豆腐','成都市青羊区青华路10号','成都',60.00,4.6,'川菜','/images/chenmapodofu.jpg,/images/chenmapodofu_1.jpg,/images/chenmapodofu_2.jpg','百年老字号，麻婆豆腐的发源地。招牌麻婆豆腐麻辣鲜香烫，豆腐嫩滑入味，配米饭绝了。还有夫妻肺片、回锅肉等经典川菜。 | 关键词：川菜、麻婆豆腐、夫妻肺片、回锅肉','2026-06-24 10:28:42',NULL),(40,'马旺子','成都市锦江区春熙路','成都',120.00,4.7,'川菜','/images/mawangzi.jpg,/images/mawangzi_1.jpg,/images/mawangzi_2.jpg','川菜顶流，从眉山开到成都的老字号。招牌甜皮鸭、宫保鸡丁、鱼香肉丝口味正宗，是体验地道川菜的好去处。 | 关键词：川菜、甜皮鸭、宫保鸡丁、鱼香肉丝','2026-06-24 10:28:42',NULL),(41,'烤匠麻辣烤鱼','成都市锦江区春熙路','成都',85.00,4.6,'川菜','/images/kaojiangyu.jpg,/images/kaojiangyu_1.jpg,/images/kaojiangyu_2.jpg','成都烤鱼界的扛把子，招牌麻辣烤鱼外焦里嫩，配菜丰富。还有烤脑花、烤茄子等特色烧烤，是年轻人聚餐的热门选择。 | 关键词：川菜、烤鱼、麻辣烤鱼、烤脑花、烧烤','2026-06-24 10:28:42',NULL),(42,'钟水饺','成都市锦江区春熙路','成都',15.00,4.3,'小吃','/images/zhong_dumpligs.jpg,/images/zhong_dumpligs_1.jpg,/images/zhong_dumpligs_2.jpg','成都老字号小吃，甜辣口红油水饺，经典老成都味道。皮薄馅大，红油辣子香而不辣，是体验成都小吃的必尝之选。 | 关键词：小吃、水饺、红油水饺','2026-06-24 10:28:42',NULL),(43,'杭帮菜馆','杭州市西湖区龙井路10号','杭州',130.00,4.5,'浙菜','/images/hangzhou_food.jpg,/images/hangzhou_food_1.jpg,/images/hangzhou_food_2.jpg','清淡雅致，江南风味。招牌西湖醋鱼、龙井虾仁、东坡肉、叫化鸡等经典杭帮菜，口味清淡鲜美，是体验杭帮菜的好去处。 | 关键词：浙菜、西湖醋鱼、龙井虾仁、东坡肉、叫化鸡','2026-06-24 10:28:42',NULL),(44,'楼外楼','杭州市西湖区孤山路30号','杭州',200.00,4.6,'浙菜','/images/louwailou.jpg,/images/louwailou_1.jpg,/images/louwailou_2.jpg','始于1848年的百年老店，闻名中外的杭帮菜代表。招牌西湖醋鱼、宋嫂鱼羹、龙井虾仁、东坡肉，地处西湖孤山景区，边吃边赏西湖美景。 | 关键词：浙菜、西湖醋鱼、宋嫂鱼羹、龙井虾仁、东坡肉','2026-06-24 10:28:42',NULL),(45,'知味观','杭州市上城区仁和路83号','杭州',60.00,4.5,'浙菜','/images/zhiweiguan.jpg,/images/zhiweiguan_1.jpg,/images/zhiweiguan_2.jpg','始于1913年的传统杭帮菜和江南点心老字号。招牌东坡肉、西湖酥藕、定胜糕、猫耳朵、鲜肉小笼，小吃区人均几十元就能吃遍杭味。 | 关键词：浙菜、东坡肉、西湖酥藕、定胜糕、小笼包','2026-06-24 10:28:42',NULL),(46,'四灶儿','杭州市拱墅区湖墅南路210号','杭州',90.00,4.6,'浙菜','/images/sizhaoer.jpg,/images/sizhaoer_1.jpg,/images/sizhaoer_2.jpg','开了20多年的老牌杭帮菜，本地人从小吃到大。必点酒酿馒头红烧肉、脆皮大肠头、黄鱼烧年糕、桂花糖年糕，烟火气十足。 | 关键词：浙菜、红烧肉、脆皮大肠、黄鱼烧年糕','2026-06-24 10:28:42',NULL),(47,'新周记','杭州市上城区平海路36号','杭州',80.00,4.5,'浙菜','/images/xinzhoji.jpg,/images/xinzhoji_1.jpg,/images/xinzhoji_2.jpg','杭州本土深耕二十年的家常杭帮菜老店，精准贴合本地人日常用餐口味。位于西湖湖滨商圈，步行30米即可到达西湖边。 | 关键词：浙菜、杭帮菜、家常','2026-06-24 10:28:42',NULL),(48,'皇饭儿','杭州市上城区高银街','杭州',100.00,4.4,'浙菜','/images/huangfaner.jpg,/images/huangfaner_1.jpg,/images/huangfaner_2.jpg','金庸等诸多文化名家曾到此打卡用餐，门店有浓厚的饮食文化底蕴。坚持无过度商业化改良，完整保留传统江南饮食风味。 | 关键词：浙菜、杭帮菜、传统','2026-06-24 10:28:42',NULL),(49,'西北面馆','西安市碑林区南大街50号','西安',45.00,4.5,'西北菜','/images/xibei_noodles.jpg,/images/xibei_noodles_1.jpg,/images/xibei_noodles_2.jpg','手工拉面，西北风味。招牌牛肉拉面、油泼面、臊子面面条劲道，汤鲜味美，是体验西北面食的好去处。 | 关键词：西北菜、拉面、牛肉拉面、油泼面、臊子面','2026-06-24 10:28:42',NULL),(50,'老米家大雨泡馍','西安市莲湖区西羊市121号','西安',45.00,4.6,'西北菜','/images/laomipaomo.jpg,/images/laomipaomo_1.jpg,/images/laomipaomo_2.jpg','上过《天天向上》的老字号泡馍店，汤头熬足8-12小时，肉烂汤浓。普通牛肉泡馍25元，自己掰馍才正宗，掰成指甲盖大小最入味。 | 关键词：西北菜、泡馍、牛肉泡馍、掰馍','2026-06-24 10:28:42',NULL),(51,'贾三灌汤包','西安市莲湖区北院门93号','西安',36.00,4.5,'小吃','/images/jiasan.jpg,/images/jiasan_1.jpg,/images/jiasan_2.jpg','老字号灌汤包店，灌汤皮薄馅嫩，汤汁鲜美。牛肉和羊肉馅为主打，可配八宝粥解腻，还有麻酱凉皮、烤羊肉串等小吃。 | 关键词：小吃、灌汤包、八宝粥、凉皮、烤串','2026-06-24 10:28:42',NULL),(52,'定家小酥肉','西安市莲湖区大皮院223号','西安',30.00,4.5,'小吃','/images/dingjiashurou.jpg,/images/dingjiashurou_1.jpg,/images/dingjiashurou_2.jpg','回民街必吃的老字号，搪瓷盆盛装的小酥肉，外酥里嫩，配米饭绝佳。24元一份，分量十足，是本地人私藏的美味。 | 关键词：小吃、小酥肉','2026-06-24 10:28:42',NULL),(53,'马洪小炒泡馍','西安市莲湖区红埠街46号','西安',28.00,4.6,'西北菜','/images/mahongpaomo.jpg,/images/mahongpaomo_1.jpg,/images/mahongpaomo_2.jpg','本地人凌晨5点排队的神店！点\"生肉小炒\"28元，师傅现场掰馍，羊肉嫩到爆汁，酸辣味直冲天灵盖。隐藏吃法：加份糖蒜+辣酱。 | 关键词：西北菜、小炒泡馍、羊肉','2026-06-24 10:28:42',NULL),(54,'老刘家牛羊肉泡馍','西安市莲湖区洒金桥','西安',40.00,4.7,'西北菜','/images/laoliujiapaomo.jpg,/images/laoliujiapaomo_1.jpg,/images/laoliujiapaomo_2.jpg','米其林推荐的泡馍店，优质羊肉泡馍40元。汤鲜肉烂，馍筋道，是西安本地人最爱的泡馍店之一，比回民街主街的更地道。 | 关键词：西北菜、牛羊肉泡馍','2026-06-24 10:28:42',NULL),(55,'湘味人家','长沙市芙蓉区五一大道88号','长沙',95.00,4.4,'湘菜','/images/xiangwei_people.jpg,/images/xiangwei_people_1.jpg,/images/xiangwei_people_2.jpg','地道湘菜，香辣过瘾。招牌剁椒鱼头、辣椒炒肉、口味虾麻辣鲜香，是体验正宗湘菜的好去处。 | 关键词：湘菜、剁椒鱼头、辣椒炒肉、口味虾、香辣','2026-06-24 10:28:42',NULL),(56,'笨罗卜浏阳菜馆','长沙市天心区黄兴南路步行商业街','长沙',55.00,4.6,'湘菜','/images/beiluobu.jpg,/images/beiluobu_1.jpg,/images/beiluobu_2.jpg','长沙性价比天花板，便宜量大。必点辣椒炒肉、醋蒸鸡、酸菜炒粉皮，都是地道的浏阳风味，人均50-60元吃到撑。 | 关键词：湘菜、辣椒炒肉、醋蒸鸡、酸菜炒粉皮','2026-06-24 10:28:42',NULL),(57,'费大厨辣椒炒肉','长沙市天心区坡子街','长沙',65.00,4.5,'湘菜','/images/feidachu.jpg,/images/feidachu_1.jpg,/images/feidachu_2.jpg','辣椒炒肉发源地，带炉子上桌保温。招牌辣椒炒肉香辣下饭，还有香芋蒸排骨、皮蛋辣椒擂茄子等经典湘菜，全国连锁品牌。 | 关键词：湘菜、辣椒炒肉、香芋蒸排骨、擂茄子','2026-06-24 10:28:42',NULL),(58,'炊烟小炒黄牛肉','长沙市天心区解放西路','长沙',70.00,4.6,'湘菜','/images/chuiyanneo.jpg,/images/chuiyanneo_1.jpg,/images/chuiyanneo_2.jpg','上过《向往的生活》的湘菜品牌，招牌小炒黄牛肉鲜嫩入味，猛火快炒锅气十足。还有剁椒鱼头、口味虾等特色湘菜。 | 关键词：湘菜、小炒黄牛肉、剁椒鱼头、口味虾','2026-06-24 10:28:42',NULL),(59,'大碗先生','长沙市岳麓区','长沙',36.00,4.4,'湘菜','/images/big_bowl.jpg,/images/big_bowl_1.jpg,/images/big_bowl_2.jpg','每次去都觉得很划算，分量也不小，每次都能吃撑。推荐农家一碗香、擂辣椒茄子皮蛋、辣椒炒肉、粉丝跳舞虾、脆笋牛百叶。 | 关键词：湘菜、辣椒炒肉、擂茄子、农家一碗香','2026-06-24 10:28:42',NULL),(60,'玉楼东','长沙市芙蓉区','长沙',70.00,4.5,'湘菜','/images/yuloudong.jpg,/images/yuloudong_1.jpg,/images/yuloudong_2.jpg','长沙老牌湘菜酒楼，人均约65-73元，属于中端定位，传统老字号的品牌溢价明显。招牌麻辣子鸡、口味蛇、剁椒鱼头是经典。 | 关键词：湘菜、麻辣子鸡、口味蛇、剁椒鱼头','2026-06-24 10:28:42',NULL),(61,'潮汕牛肉火锅','深圳市福田区福华路88号','深圳',150.00,4.7,'火锅','/images/chaoshan_hotpot.jpg,/images/chaoshan_hotpot_1.jpg,/images/chaoshan_hotpot_2.jpg','现切牛肉，清汤鲜甜。招牌吊龙、匙仁、五花趾新鲜嫩滑，沙茶蘸料是灵魂，是深圳吃潮汕牛肉火锅的热门选择。 | 关键词：火锅、潮汕牛肉、吊龙、匙仁、五花趾、沙茶','2026-06-24 10:28:42',NULL),(62,'八合里牛肉火锅','深圳市福田区福华三路269号','深圳',80.00,4.8,'火锅','/images/balihe_hotpot.jpg,/images/balihe_hotpot_1.jpg,/images/balihe_hotpot_2.jpg','深圳牛肉火锅天花板！每天现切的黄牛肉超鲜嫩，匙仁、吊龙必点。沙茶酱是他们家灵魂，环境大排档风但干净，人均80就能吃得很满足。 | 关键词：火锅、潮汕牛肉、匙仁、吊龙、沙茶','2026-06-24 10:28:42',NULL),(63,'陈鹏鹏潮汕卤鹅','深圳市罗湖区人民南路2028号','深圳',65.00,4.6,'粤菜','/images/chenpenger.jpg,/images/chenpenger_1.jpg,/images/chenpenger_2.jpg','排队王潮汕卤鹅饭店，招牌鹅肝拼盘、卤鹅饭、鹅肉饭。卤鹅皮脆肉嫩，卤香四溢，是深圳吃潮汕卤味的首选。 | 关键词：粤菜、卤鹅、鹅肝、鹅肉饭','2026-06-24 10:28:42',NULL),(64,'蘩楼','深圳市罗湖区','深圳',120.00,4.7,'粤菜','/images/wenlou.jpg,/images/wenlou_1.jpg,/images/wenlou_2.jpg','备受欢迎的老字号茶楼，本地人都觉得性价比高的广州风味茶楼。饮茶必点蘩楼露笋虾皇饺、香脆明虾红米肠、金针飘香榴莲酥。 | 关键词：粤菜、早茶、虾饺、红米肠、榴莲酥','2026-06-24 10:28:42',NULL),(65,'顺德公猪肚鸡','深圳市南山区','深圳',100.00,4.6,'粤菜','/images/shuende.jpg,/images/shuende_1.jpg,/images/shuende_2.jpg','深圳18年老字号，全直营模式，入选2025大众点评必吃榜。汤底慢熬8小时无添加，猪肚弹牙、鸡肉紧实，搭配非遗腊味煲仔饭。 | 关键词：粤菜、猪肚鸡、腊味煲仔饭','2026-06-24 10:28:42',NULL),(66,'新发烧腊茶餐厅','深圳市罗湖区书城路1号','深圳',50.00,4.5,'茶餐厅','/images/xinfacha.jpg,/images/xinfacha_1.jpg,/images/xinfacha_2.jpg','深圳老牌茶餐厅，烧鹅皮脆肉嫩会爆汁！黯然销魂饭和菠萝油都是经典，装修是怀旧港风，饭点要排队建议错峰，冻奶茶一定要点。 | 关键词：茶餐厅、烧鹅、叉烧饭、菠萝油、冻奶茶、汉堡','2026-06-24 10:28:42',NULL),(67,'兰州拉面','天津市和平区滨江道','天津',35.00,4.3,'西北菜','/images/lanzhou_noodles.jpg,/images/lanzhou_noodles_1.jpg,/images/lanzhou_noodles_2.jpg','手工拉面，汤鲜味美。招牌牛肉拉面、毛细、二细等多种面条可选，是天津吃西北面食的常见选择。 | 关键词：西北菜、拉面、牛肉拉面','2026-06-24 10:28:42',NULL),(68,'狗不理包子','天津市和平区山东路77号','天津',100.00,4.4,'天津菜','/images/dogignore.jpg,/images/dogignore_1.jpg,/images/dogignore_2.jpg','天津美食的必打卡地，创立于1858年的中华老字号。推荐三鲜包子+老醋六样的组合，每个褶子里都藏着满满的汤汁，一口下去幸福感爆棚。 | 关键词：天津菜、包子、三鲜包子','2026-06-24 10:28:42',NULL),(69,'桂园餐厅','天津市和平区成都道62号','天津',90.00,4.6,'天津菜','/images/guilintin.jpg,/images/guilintin_1.jpg,/images/guilintin_2.jpg','小洋楼里的老味道，必点黑蒜子牛肉粒、八珍豆腐、爆三样。菜品分量十足，口味地道，是天津本地人常去的津菜馆。 | 关键词：天津菜、黑蒜子牛肉粒、八珍豆腐、爆三样','2026-06-24 10:28:42',NULL),(70,'红旗饭庄','天津市红桥区','天津',75.00,4.5,'天津菜','/images/hongqicai.jpg,/images/hongqicai_1.jpg,/images/hongqicai_2.jpg','大众心中津菜标杆，几代天津人的回忆。八珍豆腐用料饱满，九转大肠酸甜适中，口味接地气，价格亲民，日常家庭聚餐首选。 | 关键词：天津菜、八珍豆腐、九转大肠','2026-06-24 10:28:42',NULL),(71,'天泰楼','天津市和平区','天津',100.00,4.5,'天津菜','/images/tiantailou.jpg,/images/tiantailou_1.jpg,/images/tiantailou_2.jpg','老牌家常津菜馆，老一辈日常聚餐经常来。招牌老爆三、罾蹦鲤鱼口味醇厚，菜品朴实没有花哨摆盘，用料实在。 | 关键词：天津菜、老爆三、罾蹦鲤鱼','2026-06-24 10:28:42',NULL),(72,'石头门坎','天津市和平区','天津',65.00,4.4,'小吃','/images/stonegate.jpg,/images/stonegate_1.jpg,/images/stonegate_2.jpg','天津老字号素包店，创立于清代。招牌素包馅料丰富，有豆芽菜、韭菜、白菜等多种口味，皮薄馅大，是天津特色小吃代表。 | 关键词：小吃、素包','2026-06-24 10:28:42',NULL),(73,'东北饺子王','哈尔滨市道里区中央大街66号','哈尔滨',65.00,4.3,'东北菜','/images/dumpling.jpg,/images/dumpling_1.jpg,/images/dumpling_2.jpg','手工水饺，东北特色。招牌猪肉白菜馅、三鲜馅、酸菜馅饺子皮薄馅大，还有锅包肉、地三鲜等经典东北菜。 | 关键词：东北菜、饺子、锅包肉、地三鲜、酸菜','2026-06-24 10:28:42',NULL),(74,'老厨家','哈尔滨市道里区','哈尔滨',80.00,4.7,'东北菜','/images/laochujia.jpg,/images/laochujia_1.jpg,/images/laochujia_2.jpg','锅包肉的创始店，非遗老式口味堪称一绝。招牌锅包肉外酥里嫩，酸甜可口，还有地三鲜、杀猪菜等经典东北菜。 | 关键词：东北菜、锅包肉、地三鲜、杀猪菜','2026-06-24 10:28:42',NULL),(75,'华梅西餐厅','哈尔滨市道里区中央大街112号','哈尔滨',110.00,4.4,'西餐','/images/huamei_east.jpg,/images/huamei_east_1.jpg,/images/huamei_east_2.jpg','百年老字号俄式西餐厅，创立于1925年。招牌红菜汤、罐焖牛肉、软煎马哈鱼、俄罗斯田园沙拉，体验地道俄式风味。 | 关键词：西餐、俄式、红菜汤、罐焖牛肉、牛排','2026-06-24 10:28:42',NULL),(76,'波特曼西餐厅','哈尔滨市道里区中央大街西七道街53号','哈尔滨',150.00,4.6,'西餐','/images/btm_east.jpg,/images/btm_east_1.jpg,/images/btm_east_2.jpg','老牌俄式餐厅扛把子，红菜汤酸香开胃！罐焖牛肉酥烂入味，配黑列巴绝了。店内复古俄式装潢超有feel，晚上还有手风琴表演。 | 关键词：西餐、俄式、红菜汤、罐焖牛肉、黑列巴、牛排','2026-06-24 10:28:42',NULL),(77,'山河屯铁锅炖','哈尔滨市道里区','哈尔滨',70.00,4.5,'东北菜','/images/shanhedun.jpg,/images/shanhedun_1.jpg,/images/shanhedun_2.jpg','氛围感十足的铁锅炖，排骨鸡爪锅软烂入味。铁锅炖大鹅、地锅鸡、灶台鱼都是经典，锅边还能贴玉米饼子，地道东北味。 | 关键词：东北菜、铁锅炖、排骨、大鹅、地锅鸡','2026-06-24 10:28:42',NULL),(78,'老仁义酒楼','哈尔滨市道外区南十四道街182号','哈尔滨',50.00,4.6,'东北菜','/images/laorenyi.jpg,/images/laorenyi_1.jpg,/images/laorenyi_2.jpg','本哈土著超爱的百年老店，牛肉蒸饺会爆汁、锅包肉是传统老味儿。人均50吃到撑，是哈尔滨本地人私藏的宝藏店。 | 关键词：东北菜、牛肉蒸饺、锅包肉','2026-06-24 10:28:42',NULL),(79,'新疆大盘鸡','乌鲁木齐市天山区解放北路1号','乌鲁木齐',110.00,4.6,'西北菜','/images/xinjiang_chicken.jpg,/images/xinjiang_chicken_1.jpg,/images/xinjiang_chicken_2.jpg','大盘鸡、羊肉串，地道新疆味。招牌沙湾大盘鸡配皮带面，鸡肉鲜嫩，土豆软糯，还有烤羊肉串、手抓饭等新疆特色美食。 | 关键词：西北菜、大盘鸡、羊肉串、手抓饭、皮带面','2026-06-24 10:28:42',NULL),(80,'马风花大盘鸡','乌鲁木齐市新市区迎宾路393号','乌鲁木齐',70.00,4.8,'西北菜','/images/mafenghua.jpg,/images/mafenghua_1.jpg,/images/mafenghua_2.jpg','本地人从小吃到大的\"灵魂味道\"，正宗沙湾风味大盘鸡。鸡肉鲜嫩不柴，土豆炖得软糯，再浇上一勺面汤，配皮带面绝了。 | 关键词：西北菜、大盘鸡、皮带面','2026-06-24 10:28:42',NULL),(81,'血站大盘鸡','乌鲁木齐市沙依巴克区西北路','乌鲁木齐',65.00,4.6,'西北菜','/images/xiezhan.jpg,/images/xiezhan_1.jpg,/images/xiezhan_2.jpg','乌鲁木齐大盘鸡的老字号，招牌大盘鸡分量十足，鸡肉鲜嫩，土豆软糯。还有大盘肚、大盘鱼等特色菜，是新疆菜的代表。 | 关键词：西北菜、大盘鸡、大盘肚、大盘鱼','2026-06-24 10:28:42',NULL),(82,'柴窝堡22号辣子鸡','乌鲁木齐市达坂城区柴窝堡','乌鲁木齐',80.00,4.7,'西北菜','/images/caiwobaolaiji.jpg,/images/caiwobaolaiji_1.jpg,/images/caiwobaolaiji_2.jpg','传承新疆菜的老字号，招牌辣子鸡麻辣鲜香，鸡肉干香有嚼劲。还有大盘鸡、手抓饭、烤羊肉串等新疆特色美食。 | 关键词：西北菜、辣子鸡、大盘鸡、手抓饭、烤串','2026-06-24 10:28:42',NULL),(83,'丝路北牧油画新疆菜','乌鲁木齐市新市区北京南路','乌鲁木齐',120.00,4.6,'西北菜','/images/silubeimu.jpg,/images/silubeimu_1.jpg,/images/silubeimu_2.jpg','新派新疆菜体验空间，装修采用西域油画风+现代简约设计。招牌架子肉、烤包子、手抓饭、大盘鸡，食材新鲜，口味正宗。 | 关键词：西北菜、架子肉、烤包子、手抓饭、大盘鸡','2026-06-24 10:28:42',NULL),(84,'楼兰小烤肉','乌鲁木齐市天山区','乌鲁木齐',60.00,4.5,'西北菜','/images/lolan_kaorou.jpg,/images/lolan_kaorou_1.jpg,/images/lolan_kaorou_2.jpg','乌鲁木齐本地人最爱的烤肉店之一，招牌红柳烤肉、架子肉、楼兰油包肝。羊肉串肉质鲜嫩，孜然味浓郁，是新疆烧烤的代表。 | 关键词：西北菜、烤肉、红柳烤肉、架子肉','2026-06-24 10:28:42',NULL);
/*!40000 ALTER TABLE `restaurant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `review`
--

DROP TABLE IF EXISTS `review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `restaurant_id` bigint NOT NULL COMMENT '餐厅ID',
  `rating` tinyint NOT NULL COMMENT '评分（1-5）',
  `comment` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '评论内容',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (`id`),
  KEY `idx_restaurant_id` (`restaurant_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='餐厅评论表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `review`
--

LOCK TABLES `review` WRITE;
/*!40000 ALTER TABLE `review` DISABLE KEYS */;
INSERT INTO `review` VALUES (1,1,61,4,'这家牛肉货真价实，非常好吃！','2026-06-25 19:32:17'),(2,1,3,5,'川味观的水煮鱼太棒了！麻辣过瘾，分量也很足。','2026-06-05 12:30:00'),(3,1,3,4,'第二次来，毛血旺还是一如既往的好吃。','2026-06-12 18:20:00'),(4,1,4,5,'粤珍轩的早茶非常正宗，虾饺皇每次必点！','2026-06-08 09:15:00'),(5,1,7,4,'粤味轩的烧鹅不错，皮脆肉嫩。','2026-06-14 20:00:00'),(6,1,2,5,'海底捞的服务真是没话说，番茄锅底yyds！','2026-06-18 19:30:00'),(7,1,6,4,'老四川火锅的牛油锅底很正宗，辣度刚刚好。','2026-06-22 20:00:00'),(8,1,8,5,'樱之味的刺身很新鲜，三文鱼入口即化。','2026-06-25 12:00:00'),(9,1,16,4,'达美乐披萨的榴莲披萨意外的好吃！','2026-06-28 18:30:00'),(10,1,1,5,'全聚德的烤鸭还是一如既往的好，皮酥肉嫩。','2026-06-02 12:00:00'),(11,1,5,4,'兰州拉面的毛细面很劲道，汤也很好喝。','2026-06-03 08:30:00'),(12,1,9,5,'西北面馆的油泼面太香了，每次来西安必吃。','2026-06-06 12:00:00'),(13,1,11,4,'湘味人家的剁椒鱼头很入味，辣得刚刚好。','2026-06-09 19:00:00'),(14,1,13,5,'东北饺子王的猪肉白菜馅饺子太正宗了！','2026-06-11 18:30:00'),(15,1,10,4,'京味烤鸭店的烤鸭性价比很高，值得一试。','2026-06-15 12:00:00'),(16,1,12,5,'杭帮菜馆的东坡肉肥而不腻，入口即化。','2026-06-21 12:30:00');
/*!40000 ALTER TABLE `review` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `suggestion`
--

DROP TABLE IF EXISTS `suggestion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `suggestion` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `user_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户名',
  `user_email` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户邮箱',
  `type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '建议类型',
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '建议标题',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '建议内容',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'pending' COMMENT '处理状态',
  `reply` text COLLATE utf8mb4_unicode_ci COMMENT '管理员回复',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户建议表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `suggestion`
--

LOCK TABLES `suggestion` WRITE;
/*!40000 ALTER TABLE `suggestion` DISABLE KEYS */;
INSERT INTO `suggestion` VALUES (1,1,'','','服务建议','公告通知在哪里','没有公告通知。','resolved','问题已解决',NULL,NULL);
/*!40000 ALTER TABLE `suggestion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像URL',
  `prefer_city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '偏好城市',
  `prefer_cuisine` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '偏好菜系',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'user' COMMENT '角色: user/boss/manager',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,'刘川川','c30a0471fe67684a3e0c762be272e39c','3154736023@qq.com','/uploads/avatars/1_1782695393037.webp','北京','川菜',0,'2026-06-25 15:28:51','2026-06-25 15:28:51','user'),(2,'testuser1','8c4a11d25ac690121846af69bab7c683','test1@example.com',NULL,NULL,NULL,0,'2026-06-26 15:24:40','2026-06-26 15:24:40','user'),(5,'admin','c30a0471fe67684a3e0c762be272e39c','admin@example.com',NULL,NULL,NULL,0,'2026-06-27 15:48:55','2026-06-27 15:50:14','manager'),(6,'boss','c30a0471fe67684a3e0c762be272e39c','boss@example.com',NULL,NULL,NULL,0,'2026-06-27 15:49:37','2026-06-27 15:49:37','boss');
/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-06-30 14:02:01
