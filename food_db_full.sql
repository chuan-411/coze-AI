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
) ENGINE=InnoDB AUTO_INCREMENT=67 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `restaurant`
--

LOCK TABLES `restaurant` WRITE;
/*!40000 ALTER TABLE `restaurant` DISABLE KEYS */;

-- ===== 北京（6家） =====
INSERT INTO `restaurant` (id, name, address, city, avg_price, rating, category, image_url, description, create_time) VALUES
                                                                                                                         (1, '全聚德烤鸭', '北京市东城区前门大街30号', '北京', 198.00, 4.8, '北京菜', '/images/quanjude_duck.jpg', '创立于1864年的中华老字号，以挂炉烤鸭闻名遐迩，被誉为"中华第一吃"。皮酥肉嫩，搭配薄饼、葱丝和甜面酱，一口下去满嘴留香。', '2026-06-23 09:07:09'),
                                                                                                                         (2, '海底捞火锅', '北京市朝阳区三里屯路19号', '北京', 150.00, 4.7, '火锅', '/images/haidilao.jpg', '以服务著称的川味火锅连锁品牌，招牌番茄锅底、牛油麻辣锅底深受喜爱。提供美甲、擦鞋、免费小吃等贴心服务。', '2026-06-23 09:07:09'),
                                                                                                                         (3, '四季民福烤鸭店', '北京市东城区东四十条23号', '北京', 163.00, 4.9, '北京菜', '/images/shiji_duck.jpg','' '2025年上榜餐厅，口味、环境、服务评分近乎满分。招牌北京烤鸭皮酥肉嫩，搭配薄饼、葱丝和甜面酱满口香，还有京味小菜和创意鸭料理。', '2026-06-23 09:07:09'),
                                                                                                                         (4, '牛街清真满恒記', '北京市西城区牛街西里二区8号楼', '北京', 85.00, 4.8, '火锅', '/images/nujieqingzhen.jpg', '北京人心中的"涮羊肉天花板"！手切羊肉嫩得不像话，麻酱蘸料香浓丝滑不腻。麻酱糖饼是灵魂，外酥内流心，趁热吃惊艳度拉满。', '2026-06-23 09:07:09'),
                                                                                                                         (5, '胡大饭馆', '北京市东城区东直门内大街233号', '北京', 135.00, 4.6, '川菜', '/images/hudafanguan.jpg', '簋街人气王，招牌麻辣小龙虾、蒜蓉小龙虾个大饱满，虾肉Q弹。重庆辣子鸡、裹鸡蛋馒头片也是必点，搭配酸梅汤解辣，饭后逛簋街夜景。', '2026-06-23 09:07:09'),
                                                                                                                         (6, '护国寺小吃', '北京市西城区护国寺大街93号', '北京', 35.00, 4.4, '小吃', '/images/huguoshi_snake.jpg', '北京老字号小吃店，汇集豌豆黄、驴打滚、艾窝窝、豆汁儿、焦圈等数十种老北京传统小吃，是体验京味小吃的首选之地。', '2026-06-23 09:07:09'),

-- ===== 上海（6家） =====
                                                                                                                         (7, '川味观', '上海市黄浦区南京东路350号', '上海', 120.00, 4.5, '川菜', '/images/chuanwei.jpg', '地道的四川风味餐厅，招牌水煮鱼、麻婆豆腐、回锅肉口味正宗，麻辣鲜香，是上海吃川菜的热门选择。', '2026-06-23 09:07:09'),
                                                                                                                         (8, '樱之味日料', '上海市黄浦区南京东路200号', '上海', 180.00, 4.7, '日料',' /images/Japan_food.jpg', '新鲜刺身，日式环境优雅。招牌三文鱼刺身、寿司拼盘、日式拉面食材新鲜，口感细腻，是上海日料的人气之选。', '2026-06-23 09:07:09'),
                                                                                                                         (9, '老正兴', '上海市黄浦区福州路556号', '上海', 150.00, 4.6, '本帮菜', '/images/laozhenxin.jpg', '中华老字号，创立于同治年间，是上海历史最悠久的本帮菜馆之一。招牌红烧肉、响油鳝糊、油爆虾浓油赤酱，口味地道。', '2026-06-23 09:07:09'),
                                                                                                                         (10, '南翔小笼包', '上海市黄浦区豫园老街85号', '上海', 50.00, 4.5, '小吃', '/images/nanxiangbaozi.jpg', '百年老店名不虚传！皮薄得能看见汤汁在晃动，吸管先喝汤是必吃步骤。推荐经典鲜肉和蟹粉双拼，记得趁热吃。', '2026-06-23 09:07:09'),
                                                                                                                         (11, '绿波廊', '上海市黄浦区福佑路242号', '上海', 180.00, 4.7, '本帮菜', '/images/lubolang.jpg', '百年老字号，曾接待过众多国内外元首。点心制作是沪上top级，招牌九曲闸蟹粉生煎、桂花拉糕，蟹粉鲜香拉糕糯而不粘，口味精致不甜腻。', '2026-06-23 09:07:09'),
                                                                                                                         (12, '茂隆餐厅', '上海市黄浦区进贤路134号', '上海', 123.00, 4.5, '本帮菜', '/images/maolongcan.jpg', '藏在进贤路上的老牌本帮菜馆，1989年开业至今，深耕上海37年。招牌红烧肉、响油鳝糊、蟹粉豆腐浓油赤酱，是老上海人的心头好。', '2026-06-23 09:07:09'),

-- ===== 广州（6家） =====
                                                                                                                         (13, '粤珍轩', '广州市天河区体育西路100号', '广州', 180.00, 4.6, '粤菜', '/images/yuezhen.jpg', '正宗广式早茶和粤菜，招牌虾饺皇、凤爪、叉烧包、肠粉等点心精致美味，是广州喝早茶的好去处。', '2026-06-23 09:07:09'),
                                                                                                                         (14, '陶陶居', '广州市荔湾区第十甫路20号', '广州', 92.00, 4.7, '粤菜', '/images/taotaoju.jpg', '始于1880年的百年老字号茶楼，岭南园林式装修，一步一景。招牌陶陶居大虾饺、百年烧鹅、一口酥豆腐，想尝正宗粤菜来这里绝对不会错。', '2026-06-23 09:07:09'),
                                                                                                                         (15, '点都德', '广州市荔湾区第十甫路20号', '广州', 80.00, 4.6, '粤菜', '/images/diandodei.jpg', '广州早茶界的天花板！虾饺、叉烧包制作技艺获非物质文化遗产殊荣。招牌红米肠、虾饺皇、凤爪，人均80元吃到扶墙出。', '2026-06-23 09:07:09'),
                                                                                                                         (16, '莲香楼', '广州市荔湾区第十甫路67号', '广州', 95.00, 4.5, '粤菜', '/images/lianxianlo.jpg', '始于1889年的国家五钻级酒家，百年老字号。招牌玻璃脆皮乳鸽、凤凰流沙包、砂锅牛腩煲、老广腊味煲仔饭，口味正宗。', '2026-06-23 09:07:09'),
                                                                                                                         (17, '广州酒家', '广州市荔湾区文昌南路2号', '广州', 110.00, 4.7, '粤菜', '/images/guangzhojiujia.jpg', '岭南园林式装修，中庭百年榕树见证岁月变迁。文昌鸡、红烧乳鸽、虾饺皇是招牌，人均95-110元，想尝正宗粤菜来这里。', '2026-06-23 09:07:09'),
                                                                                                                         (18, '百花甜品', '广州市越秀区文明路210号', '广州', 19.00, 4.4, '甜品', '/images/baihuatianpin.jpg', '文明路开了好多年的老店，街坊们都熟门熟路。必点凤凰奶糊双皮奶，鸡蛋和牛奶搅打得又香又细滑，秋冬来一碗热乎乎的暖到心窝里。', '2026-06-23 09:07:09'),

-- ===== 成都（6家） =====
                                                                                                                         (19, '老四川火锅', '成都市锦江区春熙路88号', '成都', 85.00, 4.8, '川菜', '/images/sichuan_hotpot.jpg', '成都老字号火锅，麻辣鲜香，牛油锅底醇厚，菜品丰富。招牌毛肚、鸭肠、黄喉新鲜爽脆，是体验正宗川味火锅的必去之地。', '2026-06-24 10:28:42'),
                                                                                                                         (20, '巴蜀大将火锅', '成都市锦江区东大街下东大街段166号', '成都', 90.00, 4.8, '火锅', '/images/bashudajiang_hotpot.jpg', '非遗老字号火锅，牛油红锅稳如泰山，辣而不燥超上头！菜品新鲜度直接封神，尤其是鲜牛肉系列，来成都只吃一顿火锅选它准没错。', '2026-06-24 10:28:42'),
                                                                                                                         (21, '陈麻婆豆腐', '成都市青羊区青华路10号', '成都', 60.00, 4.6, '川菜', '/images/chenmapodofu.jpg', '百年老字号，麻婆豆腐的发源地。招牌麻婆豆腐麻辣鲜香烫，豆腐嫩滑入味，配米饭绝了。还有夫妻肺片、回锅肉等经典川菜。', '2026-06-24 10:28:42'),
                                                                                                                         (22, '马旺子', '成都市锦江区春熙路', '成都', 120.00, 4.7, '川菜', '/images/mawangzi.jpg', '川菜顶流，从眉山开到成都的老字号。招牌甜皮鸭、宫保鸡丁、鱼香肉丝口味正宗，是体验地道川菜的好去处。', '2026-06-24 10:28:42'),
                                                                                                                         (23, '烤匠麻辣烤鱼', '成都市锦江区春熙路', '成都', 85.00, 4.6, '川菜', '/images/kaojiangyu.jpg', '成都烤鱼界的扛把子，招牌麻辣烤鱼外焦里嫩，配菜丰富。还有烤脑花、烤茄子等特色烧烤，是年轻人聚餐的热门选择。', '2026-06-24 10:28:42'),
                                                                                                                         (24, '钟水饺', '成都市锦江区春熙路', '成都', 15.00, 4.3, '小吃', '/images/zhong_dumpligs.jpg', '成都老字号小吃，甜辣口红油水饺，经典老成都味道。皮薄馅大，红油辣子香而不辣，是体验成都小吃的必尝之选。', '2026-06-24 10:28:42'),

-- ===== 杭州（6家） =====
                                                                                                                         (25, '杭帮菜馆', '杭州市西湖区龙井路10号', '杭州', 130.00, 4.5, '浙菜', '/images/hangzhou_food.jpg', '清淡雅致，江南风味。招牌西湖醋鱼、龙井虾仁、东坡肉、叫化鸡等经典杭帮菜，口味清淡鲜美，是体验杭帮菜的好去处。', '2026-06-24 10:28:42'),
                                                                                                                         (26, '楼外楼', '杭州市西湖区孤山路30号', '杭州', 200.00, 4.6, '浙菜', '/images/louwailou.jpg', '始于1848年的百年老店，闻名中外的杭帮菜代表。招牌西湖醋鱼、宋嫂鱼羹、龙井虾仁、东坡肉，地处西湖孤山景区，边吃边赏西湖美景。', '2026-06-24 10:28:42'),
                                                                                                                         (27, '知味观', '杭州市上城区仁和路83号', '杭州', 60.00, 4.5, '浙菜', '/images/zhiweiguan.jpg', '始于1913年的传统杭帮菜和江南点心老字号。招牌东坡肉、西湖酥藕、定胜糕、猫耳朵、鲜肉小笼，小吃区人均几十元就能吃遍杭味。', '2026-06-24 10:28:42'),
                                                                                                                         (28, '四灶儿', '杭州市拱墅区湖墅南路210号', '杭州', 90.00, 4.6, '浙菜', '/images/sizhaoer.jpg', '开了20多年的老牌杭帮菜，本地人从小吃到大。必点酒酿馒头红烧肉、脆皮大肠头、黄鱼烧年糕、桂花糖年糕，烟火气十足。', '2026-06-24 10:28:42'),
                                                                                                                         (29, '新周记', '杭州市上城区平海路36号', '杭州', 80.00, 4.5, '浙菜', '/images/xinzhoji.jpg', '杭州本土深耕二十年的家常杭帮菜老店，精准贴合本地人日常用餐口味。位于西湖湖滨商圈，步行30米即可到达西湖边。', '2026-06-24 10:28:42'),
                                                                                                                         (30, '皇饭儿', '杭州市上城区高银街', '杭州', 100.00, 4.4, '浙菜', '/images/huangfaner.jpg', '金庸等诸多文化名家曾到此打卡用餐，门店有浓厚的饮食文化底蕴。坚持无过度商业化改良，完整保留传统江南饮食风味。', '2026-06-24 10:28:42'),

-- ===== 西安（6家） =====
                                                                                                                         (31, '西北面馆', '西安市碑林区南大街50号', '西安', 45.00, 4.5, '西北菜', '/images/xibei_noodles.jpg', '手工拉面，西北风味。招牌牛肉拉面、油泼面、臊子面面条劲道，汤鲜味美，是体验西北面食的好去处。', '2026-06-24 10:28:42'),
                                                                                                                         (32, '老米家大雨泡馍', '西安市莲湖区西羊市121号', '西安', 45.00, 4.6, '西北菜', '/images/laomipaomo.jpg', '上过《天天向上》的老字号泡馍店，汤头熬足8-12小时，肉烂汤浓。普通牛肉泡馍25元，自己掰馍才正宗，掰成指甲盖大小最入味。', '2026-06-24 10:28:42'),
                                                                                                                         (33, '贾三灌汤包', '西安市莲湖区北院门93号', '西安', 36.00, 4.5, '小吃', '/images/jiasan.jpg', '老字号灌汤包店，灌汤皮薄馅嫩，汤汁鲜美。牛肉和羊肉馅为主打，可配八宝粥解腻，还有麻酱凉皮、烤羊肉串等小吃。', '2026-06-24 10:28:42'),
                                                                                                                         (34, '定家小酥肉', '西安市莲湖区大皮院223号', '西安', 30.00, 4.5, '小吃', '/images/dingjiashurou.jpg', '回民街必吃的老字号，搪瓷盆盛装的小酥肉，外酥里嫩，配米饭绝佳。24元一份，分量十足，是本地人私藏的美味。', '2026-06-24 10:28:42'),
                                                                                                                         (35, '马洪小炒泡馍', '西安市莲湖区红埠街46号', '西安', 28.00, 4.6, '西北菜', '/images/mahongpaomo.jpg', '本地人凌晨5点排队的神店！点"生肉小炒"28元，师傅现场掰馍，羊肉嫩到爆汁，酸辣味直冲天灵盖。隐藏吃法：加份糖蒜+辣酱。', '2026-06-24 10:28:42'),
                                                                                                                         (36, '老刘家牛羊肉泡馍', '西安市莲湖区洒金桥', '西安', 40.00, 4.7, '西北菜', '/images/laoliujiapaomo.jpg', '米其林推荐的泡馍店，优质羊肉泡馍40元。汤鲜肉烂，馍筋道，是西安本地人最爱的泡馍店之一，比回民街主街的更地道。', '2026-06-24 10:28:42'),

-- ===== 长沙（6家） =====
                                                                                                                         (37, '湘味人家', '长沙市芙蓉区五一大道88号', '长沙', 95.00, 4.4, '湘菜', '/images/xiangwei_people.jpg', '地道湘菜，香辣过瘾。招牌剁椒鱼头、辣椒炒肉、口味虾麻辣鲜香，是体验正宗湘菜的好去处。', '2026-06-24 10:28:42'),
                                                                                                                         (38, '笨罗卜浏阳菜馆', '长沙市天心区黄兴南路步行商业街', '长沙', 55.00, 4.6, '湘菜', '/images/beiluobu.jpg', '长沙性价比天花板，便宜量大。必点辣椒炒肉、醋蒸鸡、酸菜炒粉皮，都是地道的浏阳风味，人均50-60元吃到撑。', '2026-06-24 10:28:42'),
                                                                                                                         (39, '费大厨辣椒炒肉', '长沙市天心区坡子街', '长沙', 65.00, 4.5, '湘菜', '/images/feidachu.jpg', '辣椒炒肉发源地，带炉子上桌保温。招牌辣椒炒肉香辣下饭，还有香芋蒸排骨、皮蛋辣椒擂茄子等经典湘菜，全国连锁品牌。', '2026-06-24 10:28:42'),
                                                                                                                         (40, '炊烟小炒黄牛肉', '长沙市天心区解放西路', '长沙', 70.00, 4.6, '湘菜', '/images/chuiyanneo.jpg', '上过《向往的生活》的湘菜品牌，招牌小炒黄牛肉鲜嫩入味，猛火快炒锅气十足。还有剁椒鱼头、口味虾等特色湘菜。', '2026-06-24 10:28:42'),
                                                                                                                         (41, '大碗先生', '长沙市岳麓区', '长沙', 36.00, 4.4, '湘菜', '/images/big_bowl.jpg', '每次去都觉得很划算，分量也不小，每次都能吃撑。推荐农家一碗香、擂辣椒茄子皮蛋、辣椒炒肉、粉丝跳舞虾、脆笋牛百叶。', '2026-06-24 10:28:42'),
                                                                                                                         (42, '玉楼东', '长沙市芙蓉区', '长沙', 70.00, 4.5, '湘菜', '/images/yuloudong.jpg', '长沙老牌湘菜酒楼，人均约65-73元，属于中端定位，传统老字号的品牌溢价明显。招牌麻辣子鸡、口味蛇、剁椒鱼头是经典。', '2026-06-24 10:28:42'),

-- ===== 深圳（6家） =====
                                                                                                                         (43, '潮汕牛肉火锅', '深圳市福田区福华路88号', '深圳', 150.00, 4.7, '火锅', '/images/chaoshan_hotpot.jpg', '现切牛肉，清汤鲜甜。招牌吊龙、匙仁、五花趾新鲜嫩滑，沙茶蘸料是灵魂，是深圳吃潮汕牛肉火锅的热门选择。', '2026-06-24 10:28:42'),
                                                                                                                         (44, '八合里牛肉火锅', '深圳市福田区福华三路269号', '深圳', 80.00, 4.8, '火锅', '/images/balihe_hotpot.jpg', '深圳牛肉火锅天花板！每天现切的黄牛肉超鲜嫩，匙仁、吊龙必点。沙茶酱是他们家灵魂，环境大排档风但干净，人均80就能吃得很满足。', '2026-06-24 10:28:42'),
                                                                                                                         (45, '陈鹏鹏潮汕卤鹅', '深圳市罗湖区人民南路2028号', '深圳', 65.00, 4.6, '粤菜', '/images/chenpenger.jpg', '排队王潮汕卤鹅饭店，招牌鹅肝拼盘、卤鹅饭、鹅肉饭。卤鹅皮脆肉嫩，卤香四溢，是深圳吃潮汕卤味的首选。', '2026-06-24 10:28:42'),
                                                                                                                         (46, '蘩楼', '深圳市罗湖区', '深圳', 120.00, 4.7, '粤菜', '/images/wenlou.jpg', '备受欢迎的老字号茶楼，本地人都觉得性价比高的广州风味茶楼。饮茶必点蘩楼露笋虾皇饺、香脆明虾红米肠、金针飘香榴莲酥。', '2026-06-24 10:28:42'),
                                                                                                                         (47, '顺德公猪肚鸡', '深圳市南山区', '深圳', 100.00, 4.6, '粤菜', '/images/shuende.jpg', '深圳18年老字号，全直营模式，入选2025大众点评必吃榜。汤底慢熬8小时无添加，猪肚弹牙、鸡肉紧实，搭配非遗腊味煲仔饭。', '2026-06-24 10:28:42'),
                                                                                                                         (48, '新发烧腊茶餐厅', '深圳市罗湖区书城路1号', '深圳', 50.00, 4.5, '茶餐厅', '/images/xinfacha.jpg', '深圳老牌茶餐厅，烧鹅皮脆肉嫩会爆汁！黯然销魂饭和菠萝油都是经典，装修是怀旧港风，饭点要排队建议错峰，冻奶茶一定要点。', '2026-06-24 10:28:42'),

-- ===== 天津（6家） =====
                                                                                                                         (49, '兰州拉面', '天津市和平区滨江道', '天津', 35.00, 4.3, '西北菜', '/images/lanzhou_noodles.jpg', '手工拉面，汤鲜味美。招牌牛肉拉面、毛细、二细等多种面条可选，是天津吃西北面食的常见选择。', '2026-06-24 10:28:42'),
                                                                                                                         (50, '狗不理包子', '天津市和平区山东路77号', '天津', 100.00, 4.4, '天津菜', '/images/dogignore.jpg', '天津美食的必打卡地，创立于1858年的中华老字号。推荐三鲜包子+老醋六样的组合，每个褶子里都藏着满满的汤汁，一口下去幸福感爆棚。', '2026-06-24 10:28:42'),
                                                                                                                         (51, '桂园餐厅', '天津市和平区成都道62号', '天津', 90.00, 4.6, '天津菜', '/images/guilintin.jpg', '小洋楼里的老味道，必点黑蒜子牛肉粒、八珍豆腐、爆三样。菜品分量十足，口味地道，是天津本地人常去的津菜馆。', '2026-06-24 10:28:42'),
                                                                                                                         (52, '红旗饭庄', '天津市红桥区', '天津', 75.00, 4.5, '天津菜', '/images/hongqicai.jpg', '大众心中津菜标杆，几代天津人的回忆。八珍豆腐用料饱满，九转大肠酸甜适中，口味接地气，价格亲民，日常家庭聚餐首选。', '2026-06-24 10:28:42'),
                                                                                                                         (53, '天泰楼', '天津市和平区', '天津', 100.00, 4.5, '天津菜', '/images/tiantailou.jpg', '老牌家常津菜馆，老一辈日常聚餐经常来。招牌老爆三、罾蹦鲤鱼口味醇厚，菜品朴实没有花哨摆盘，用料实在。', '2026-06-24 10:28:42'),
                                                                                                                         (54, '石头门坎', '天津市和平区', '天津', 65.00, 4.4, '小吃', '/images/stonegate.jpg', '天津老字号素包店，创立于清代。招牌素包馅料丰富，有豆芽菜、韭菜、白菜等多种口味，皮薄馅大，是天津特色小吃代表。', '2026-06-24 10:28:42'),

-- ===== 哈尔滨（6家） =====
                                                                                                                         (55, '东北饺子王', '哈尔滨市道里区中央大街66号', '哈尔滨', 65.00, 4.3, '东北菜', '/images/dumpling.jpg', '手工水饺，东北特色。招牌猪肉白菜馅、三鲜馅、酸菜馅饺子皮薄馅大，还有锅包肉、地三鲜等经典东北菜。', '2026-06-24 10:28:42'),
                                                                                                                         (56, '老厨家', '哈尔滨市道里区', '哈尔滨', 80.00, 4.7, '东北菜', '/images/laochujia.jpg', '锅包肉的创始店，非遗老式口味堪称一绝。招牌锅包肉外酥里嫩，酸甜可口，还有地三鲜、杀猪菜等经典东北菜。', '2026-06-24 10:28:42'),
                                                                                                                         (57, '华梅西餐厅', '哈尔滨市道里区中央大街112号', '哈尔滨', 110.00, 4.4, '西餐', '/images/huamei_east.jpg', '百年老字号俄式西餐厅，创立于1925年。招牌红菜汤、罐焖牛肉、软煎马哈鱼、俄罗斯田园沙拉，体验地道俄式风味。', '2026-06-24 10:28:42'),
                                                                                                                         (58, '波特曼西餐厅', '哈尔滨市道里区中央大街西七道街53号', '哈尔滨', 150.00, 4.6, '西餐', '/images/btm_east.jpg', '老牌俄式餐厅扛把子，红菜汤酸香开胃！罐焖牛肉酥烂入味，配黑列巴绝了。店内复古俄式装潢超有feel，晚上还有手风琴表演。', '2026-06-24 10:28:42'),
                                                                                                                         (59, '山河屯铁锅炖', '哈尔滨市道里区', '哈尔滨', 70.00, 4.5, '东北菜', '/images/shanhedun.jpg', '氛围感十足的铁锅炖，排骨鸡爪锅软烂入味。铁锅炖大鹅、地锅鸡、灶台鱼都是经典，锅边还能贴玉米饼子，地道东北味。', '2026-06-24 10:28:42'),
                                                                                                                         (60, '老仁义酒楼', '哈尔滨市道外区南十四道街182号', '哈尔滨', 50.00, 4.6, '东北菜', '/images/laorenyi.jpg', '本哈土著超爱的百年老店，牛肉蒸饺会爆汁、锅包肉是传统老味儿。人均50吃到撑，是哈尔滨本地人私藏的宝藏店。', '2026-06-24 10:28:42'),

-- ===== 乌鲁木齐（6家） =====
                                                                                                                         (61, '新疆大盘鸡', '乌鲁木齐市天山区解放北路1号', '乌鲁木齐', 110.00, 4.6, '西北菜', '/images/xinjiang_chicken.jpg', '大盘鸡、羊肉串，地道新疆味。招牌沙湾大盘鸡配皮带面，鸡肉鲜嫩，土豆软糯，还有烤羊肉串、手抓饭等新疆特色美食。', '2026-06-24 10:28:42'),
                                                                                                                         (62, '马风花大盘鸡', '乌鲁木齐市新市区迎宾路393号', '乌鲁木齐', 70.00, 4.8, '西北菜', '/images/mafenghua.jpg', '本地人从小吃到大的"灵魂味道"，正宗沙湾风味大盘鸡。鸡肉鲜嫩不柴，土豆炖得软糯，再浇上一勺面汤，配皮带面绝了。', '2026-06-24 10:28:42'),
                                                                                                                         (63, '血站大盘鸡', '乌鲁木齐市沙依巴克区西北路', '乌鲁木齐', 65.00, 4.6, '西北菜', '/images/xiezhan.jpg', '乌鲁木齐大盘鸡的老字号，招牌大盘鸡分量十足，鸡肉鲜嫩，土豆软糯。还有大盘肚、大盘鱼等特色菜，是新疆菜的代表。', '2026-06-24 10:28:42'),
                                                                                                                         (64, '柴窝堡22号辣子鸡', '乌鲁木齐市达坂城区柴窝堡', '乌鲁木齐', 80.00, 4.7, '西北菜', '/images/caiwobaolaiji.jpg', '传承新疆菜的老字号，招牌辣子鸡麻辣鲜香，鸡肉干香有嚼劲。还有大盘鸡、手抓饭、烤羊肉串等新疆特色美食。', '2026-06-24 10:28:42'),
                                                                                                                         (65, '丝路北牧油画新疆菜', '乌鲁木齐市新市区北京南路', '乌鲁木齐', 120.00, 4.6, '西北菜', '/images/silubeimu.jpg', '新派新疆菜体验空间，装修采用西域油画风+现代简约设计。招牌架子肉、烤包子、手抓饭、大盘鸡，食材新鲜，口味正宗。', '2026-06-24 10:28:42'),
                                                                                                                         (66, '楼兰小烤肉', '乌鲁木齐市天山区', '乌鲁木齐', 60.00, 4.5, '西北菜', '/images/lolan_kaorou.jpg', '乌鲁木齐本地人最爱的烤肉店之一，招牌红柳烤肉、架子肉、楼兰油包肝。羊肉串肉质鲜嫩，孜然味浓郁，是新疆烧烤的代表。', '2026-06-24 10:28:42');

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

-- Dump completed on 2026-06-27 11:30:00
