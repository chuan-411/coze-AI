package com.example.foodrecommend.config;

import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class RestaurantKeywordInitRunner implements CommandLineRunner {

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    public void run(String... args) throws Exception {
        Map<Integer, String> keywordsMap = new HashMap<>();
        
        keywordsMap.put(7, "粤菜、早茶、虾饺、叉烧包、肠粉、凤爪、烧鹅、点心");
        keywordsMap.put(10, "北京菜、烤鸭、果木烤鸭、鸭架汤、薄饼、葱丝、甜面酱");
        keywordsMap.put(16, "西餐、披萨、意式披萨、芝士、拉丝、意面、炸鸡");
        keywordsMap.put(19, "北京菜、烤鸭、挂炉烤鸭、薄饼、葱丝、甜面酱");
        keywordsMap.put(20, "火锅、川味火锅、番茄锅底、牛油锅底、毛肚、鸭肠、黄喉");
        keywordsMap.put(21, "北京菜、烤鸭、京味小菜、创意鸭料理");
        keywordsMap.put(22, "火锅、涮羊肉、手切羊肉、麻酱蘸料、麻酱糖饼");
        keywordsMap.put(23, "川菜、小龙虾、麻辣小龙虾、蒜蓉小龙虾、辣子鸡、烧烤");
        keywordsMap.put(24, "小吃、北京小吃、豌豆黄、驴打滚、艾窝窝、豆汁、焦圈");
        keywordsMap.put(25, "川菜、水煮鱼、麻婆豆腐、回锅肉、麻辣");
        keywordsMap.put(26, "日料、刺身、三文鱼、寿司、日式拉面、海鲜");
        keywordsMap.put(27, "本帮菜、红烧肉、响油鳝糊、油爆虾、浓油赤酱");
        keywordsMap.put(28, "小吃、小笼包、蟹粉小笼、鲜肉小笼");
        keywordsMap.put(29, "本帮菜、蟹粉生煎、桂花拉糕、点心");
        keywordsMap.put(30, "本帮菜、红烧肉、响油鳝糊、蟹粉豆腐");
        keywordsMap.put(31, "粤菜、早茶、虾饺皇、凤爪、叉烧包、肠粉");
        keywordsMap.put(32, "粤菜、早茶、大虾饺、烧鹅、酥豆腐");
        keywordsMap.put(33, "粤菜、早茶、虾饺、叉烧包、红米肠");
        keywordsMap.put(34, "粤菜、早茶、乳鸽、流沙包、煲仔饭、甜品");
        keywordsMap.put(35, "粤菜、早茶、文昌鸡、乳鸽、虾饺");
        keywordsMap.put(36, "甜品、双皮奶、奶糊、糖水");
        keywordsMap.put(37, "川菜、火锅、牛油锅底、毛肚、鸭肠、黄喉");
        keywordsMap.put(38, "火锅、牛油红锅、鲜牛肉");
        keywordsMap.put(39, "川菜、麻婆豆腐、夫妻肺片、回锅肉");
        keywordsMap.put(40, "川菜、甜皮鸭、宫保鸡丁、鱼香肉丝");
        keywordsMap.put(41, "川菜、烤鱼、麻辣烤鱼、烤脑花、烧烤");
        keywordsMap.put(42, "小吃、水饺、红油水饺");
        keywordsMap.put(43, "浙菜、西湖醋鱼、龙井虾仁、东坡肉、叫化鸡");
        keywordsMap.put(44, "浙菜、西湖醋鱼、宋嫂鱼羹、龙井虾仁、东坡肉");
        keywordsMap.put(45, "浙菜、东坡肉、西湖酥藕、定胜糕、小笼包");
        keywordsMap.put(46, "浙菜、红烧肉、脆皮大肠、黄鱼烧年糕");
        keywordsMap.put(47, "浙菜、杭帮菜、家常");
        keywordsMap.put(48, "浙菜、杭帮菜、传统");
        keywordsMap.put(49, "西北菜、拉面、牛肉拉面、油泼面、臊子面");
        keywordsMap.put(50, "西北菜、泡馍、牛肉泡馍、掰馍");
        keywordsMap.put(51, "小吃、灌汤包、八宝粥、凉皮、烤串");
        keywordsMap.put(52, "小吃、小酥肉");
        keywordsMap.put(53, "西北菜、小炒泡馍、羊肉");
        keywordsMap.put(54, "西北菜、牛羊肉泡馍");
        keywordsMap.put(55, "湘菜、剁椒鱼头、辣椒炒肉、口味虾、香辣");
        keywordsMap.put(56, "湘菜、辣椒炒肉、醋蒸鸡、酸菜炒粉皮");
        keywordsMap.put(57, "湘菜、辣椒炒肉、香芋蒸排骨、擂茄子");
        keywordsMap.put(58, "湘菜、小炒黄牛肉、剁椒鱼头、口味虾");
        keywordsMap.put(59, "湘菜、辣椒炒肉、擂茄子、农家一碗香");
        keywordsMap.put(60, "湘菜、麻辣子鸡、口味蛇、剁椒鱼头");
        keywordsMap.put(61, "火锅、潮汕牛肉、吊龙、匙仁、五花趾、沙茶");
        keywordsMap.put(62, "火锅、潮汕牛肉、匙仁、吊龙、沙茶");
        keywordsMap.put(63, "粤菜、卤鹅、鹅肝、鹅肉饭");
        keywordsMap.put(64, "粤菜、早茶、虾饺、红米肠、榴莲酥");
        keywordsMap.put(65, "粤菜、猪肚鸡、腊味煲仔饭");
        keywordsMap.put(66, "茶餐厅、烧鹅、叉烧饭、菠萝油、冻奶茶、汉堡");
        keywordsMap.put(67, "西北菜、拉面、牛肉拉面");
        keywordsMap.put(68, "天津菜、包子、三鲜包子");
        keywordsMap.put(69, "天津菜、黑蒜子牛肉粒、八珍豆腐、爆三样");
        keywordsMap.put(70, "天津菜、八珍豆腐、九转大肠");
        keywordsMap.put(71, "天津菜、老爆三、罾蹦鲤鱼");
        keywordsMap.put(72, "小吃、素包");
        keywordsMap.put(73, "东北菜、饺子、锅包肉、地三鲜、酸菜");
        keywordsMap.put(74, "东北菜、锅包肉、地三鲜、杀猪菜");
        keywordsMap.put(75, "西餐、俄式、红菜汤、罐焖牛肉、牛排");
        keywordsMap.put(76, "西餐、俄式、红菜汤、罐焖牛肉、黑列巴、牛排");
        keywordsMap.put(77, "东北菜、铁锅炖、排骨、大鹅、地锅鸡");
        keywordsMap.put(78, "东北菜、牛肉蒸饺、锅包肉");
        keywordsMap.put(79, "西北菜、大盘鸡、羊肉串、手抓饭、皮带面");
        keywordsMap.put(80, "西北菜、大盘鸡、皮带面");
        keywordsMap.put(81, "西北菜、大盘鸡、大盘肚、大盘鱼");
        keywordsMap.put(82, "西北菜、辣子鸡、大盘鸡、手抓饭、烤串");
        keywordsMap.put(83, "西北菜、架子肉、烤包子、手抓饭、大盘鸡");
        keywordsMap.put(84, "西北菜、烤肉、红柳烤肉、架子肉");

        int count = 0;
        for (Map.Entry<Integer, String> entry : keywordsMap.entrySet()) {
            Integer id = entry.getKey();
            String keywords = entry.getValue();
            Restaurant r = restaurantMapper.selectById(id);
            if (r != null) {
                String existingDesc = r.getDescription() != null ? r.getDescription() : "";
                String cleanDesc = existingDesc.split(" \\| 关键词：")[0];
                String newDesc = cleanDesc + " | 关键词：" + keywords;
                r.setDescription(newDesc);
                restaurantMapper.updateById(r);
                count++;
            }
        }
        
        System.out.println("===== 餐厅关键词初始化完成，成功更新 " + count + " 家餐厅 =====");
    }
}
