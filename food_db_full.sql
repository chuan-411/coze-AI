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
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `favorite`
--

LOCK TABLES `favorite` WRITE;
/*!40000 ALTER TABLE `favorite` DISABLE KEYS */;
INSERT INTO `favorite` VALUES (11,1,15,'2026-06-26 09:27:13');
/*!40000 ALTER TABLE `favorite` ENABLE KEYS */;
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
  `image_url` varchar(255) DEFAULT NULL,
  `description` text,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `restaurant`
--

LOCK TABLES `restaurant` WRITE;
/*!40000 ALTER TABLE `restaurant` DISABLE KEYS */;
INSERT INTO `restaurant` (id, name, address, city, avg_price, rating, category, image_url, description, create_time) VALUES (1,'全聚德烤鸭','北京市东城区前门大街','北京',198.00,4.8,'北京菜','/images/quanjude_duck.jpg','中华老字号，北京烤鸭的代表','2026-06-23 09:07:09'),(2,'海底捞火锅','北京市朝阳区三里屯','北京',150.00,4.7,'火锅','/images/haidilao.jpg','以服务著称的川味火锅','2026-06-23 09:07:09'),(3,'川味观','上海市黄浦区南京路','上海',120.00,4.5,'川菜','/images/chuanwei.jpg','地道的四川风味餐厅','2026-06-23 09:07:09'),(4,'粤珍轩','广州市天河区体育西路','广州',180.00,4.6,'粤菜','/images/yuezhen.jpg','正宗广式早茶和粤菜','2026-06-23 09:07:09'),(5,'兰州拉面','天津市和平区滨江道','天津',35.00,4.3,'西北菜','/images/lanzhou_noodles.jpg','手工拉面，汤鲜味美','2026-06-23 09:07:09'),(6,'老四川火锅','成都市锦江区春熙路88号','成都',85.00,4.8,'川菜','/images/sichuan_hotpot.jpg','成都老字号火锅，麻辣鲜香','2026-06-24 10:28:42'),(7,'粤味轩','广州市天河区体育西路100号','广州',120.00,4.6,'粤菜','/images/yuewei.jpg','正宗广式茶餐厅','2026-06-24 10:28:42'),(8,'樱之味日料','上海市黄浦区南京东路200号','上海',180.00,4.7,'日料','/images/Japan_food.jpg','新鲜刺身，日式环境','2026-06-24 10:28:42'),(9,'西北面馆','西安市碑林区南大街50号','西安',45.00,4.5,'西北菜','/images/xibei_noodles.jpg','手工拉面，西北风味','2026-06-24 10:28:42'),(10,'京味烤鸭店','北京市东城区王府井大街150号','北京',160.00,4.9,'北京菜','/images/beijing_duck.jpg','果木烤鸭，百年传承','2026-06-24 10:28:42'),(11,'湘味人家','长沙市芙蓉区五一大道88号','长沙',95.00,4.4,'湘菜','/images/xiangwei_people.jpg','地道湘菜，香辣过瘾','2026-06-24 10:28:42'),(12,'杭帮菜馆','杭州市西湖区龙井路10号','杭州',130.00,4.5,'浙菜','/images/hangzhou_food.jpg','清淡雅致，江南风味','2026-06-24 10:28:42'),(13,'东北饺子王','哈尔滨市道里区中央大街66号','哈尔滨',65.00,4.3,'东北菜','/images/dumpling.jpg','手工水饺，东北特色','2026-06-24 10:28:42'),(14,'新疆大盘鸡','乌鲁木齐市天山区解放北路1号','乌鲁木齐',110.00,4.6,'西北菜','/images/xinjiang_chicken.jpg','大盘鸡、羊肉串，地道新疆味','2026-06-24 10:28:42'),(15,'潮汕牛肉火锅','深圳市福田区福华路88号','深圳',150.00,4.7,'火锅','/images/chaoshan_beef.jpg','现切牛肉，清汤鲜甜','2026-06-24 10:28:42');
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
  `comment` text COLLATE utf8mb4_unicode_ci COMMENT '评论内容',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (`id`),
  KEY `idx_restaurant_id` (`restaurant_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='餐厅评论表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `review`
--

LOCK TABLES `review` WRITE;
/*!40000 ALTER TABLE `review` DISABLE KEYS */;
INSERT INTO `review` VALUES (1,1,15,4,'这家牛肉货真价实，非常好吃！','2026-06-25 19:32:17');
/*!40000 ALTER TABLE `review` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像URL',
  `prefer_city` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '偏好城市',
  `prefer_cuisine` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '偏好菜系',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user`
--

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;
INSERT INTO `user` VALUES (1,'刘川川','c30a0471fe67684a3e0c762be272e39c','3154736023@qq.com','/uploads/avatars/1_1782435732831.webp','北京','川菜',0,'2026-06-25 15:28:51','2026-06-25 15:28:51'),(2,'testuser1','8c4a11d25ac690121846af69bab7c683','test1@example.com',NULL,NULL,NULL,0,'2026-06-26 15:24:40','2026-06-26 15:24:40');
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

-- Dump completed on 2026-06-26 15:36:31
