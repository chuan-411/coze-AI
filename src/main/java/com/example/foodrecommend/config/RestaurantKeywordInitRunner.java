package com.example.foodrecommend.config;

import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
// 初始化餐厅菜品关键词
@Component
public class RestaurantKeywordInitRunner implements CommandLineRunner {

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Override
    public void run(String... args) throws Exception {
        // 使用餐厅名称作为键，而不是 ID
        Map<String, String> keywordsMap = new HashMap<>();

        keywordsMap.put("粤味轩", "粤菜、早茶、虾饺、叉烧包、肠粉、凤爪、烧鹅、点心");
        keywordsMap.put("京味烤鸭店", "北京菜、烤鸭、果木烤鸭、鸭架汤、薄饼、葱丝、甜面酱");
        keywordsMap.put("达美乐披萨（天津西青大学城慧学道店）", "西餐、披萨、意式披萨、芝士、拉丝、意面、炸鸡");
        keywordsMap.put("全聚德烤鸭", "北京菜、烤鸭、挂炉烤鸭、薄饼、葱丝、甜面酱");
        keywordsMap.put("海底捞火锅", "火锅、川味火锅、番茄锅底、牛油锅底、毛肚、鸭肠、黄喉");
        keywordsMap.put("四季民福烤鸭店", "北京菜、烤鸭、京味小菜、创意鸭料理");
        keywordsMap.put("牛街清真满恒記", "火锅、涮羊肉、手切羊肉、麻酱蘸料、麻酱糖饼");
        keywordsMap.put("胡大饭馆", "川菜、小龙虾、麻辣小龙虾、蒜蓉小龙虾、辣子鸡、烧烤");
        keywordsMap.put("护国寺小吃", "小吃、北京小吃、豌豆黄、驴打滚、艾窝窝、豆汁、焦圈");
        keywordsMap.put("川味观", "川菜、水煮鱼、麻婆豆腐、回锅肉、麻辣");
        keywordsMap.put("樱之味日料", "日料、刺身、三文鱼、寿司、日式拉面、海鲜");
        keywordsMap.put("老正兴", "本帮菜、红烧肉、响油鳝糊、油爆虾、浓油赤酱");
        keywordsMap.put("南翔小笼包", "小吃、小笼包、蟹粉小笼、鲜肉小笼");
        keywordsMap.put("绿波廊", "本帮菜、蟹粉生煎、桂花拉糕、点心");
        keywordsMap.put("茂隆餐厅", "本帮菜、红烧肉、响油鳝糊、蟹粉豆腐");
        keywordsMap.put("粤珍轩", "粤菜、早茶、虾饺皇、凤爪、叉烧包、肠粉");
        keywordsMap.put("陶陶居", "粤菜、早茶、大虾饺、烧鹅、酥豆腐");
        keywordsMap.put("点都德", "粤菜、早茶、虾饺、叉烧包、红米肠");
        keywordsMap.put("莲香楼", "粤菜、早茶、乳鸽、流沙包、煲仔饭、甜品");
        keywordsMap.put("广州酒家", "粤菜、早茶、文昌鸡、乳鸽、虾饺");
        keywordsMap.put("百花甜品", "甜品、双皮奶、奶糊、糖水");
        keywordsMap.put("老四川火锅", "川菜、火锅、牛油锅底、毛肚、鸭肠、黄喉");
        keywordsMap.put("巴蜀大将火锅", "火锅、牛油红锅、鲜牛肉");
        keywordsMap.put("陈麻婆豆腐", "川菜、麻婆豆腐、夫妻肺片、回锅肉");
        keywordsMap.put("马旺子", "川菜、甜皮鸭、宫保鸡丁、鱼香肉丝");
        keywordsMap.put("烤匠麻辣烤鱼", "川菜、烤鱼、麻辣烤鱼、烤脑花、烧烤");
        keywordsMap.put("钟水饺", "小吃、水饺、红油水饺");
        keywordsMap.put("杭帮菜馆", "浙菜、西湖醋鱼、龙井虾仁、东坡肉、叫化鸡");
        keywordsMap.put("楼外楼", "浙菜、西湖醋鱼、宋嫂鱼羹、龙井虾仁、东坡肉");
        keywordsMap.put("知味观", "浙菜、东坡肉、西湖酥藕、定胜糕、小笼包");
        keywordsMap.put("四灶儿", "浙菜、红烧肉、脆皮大肠、黄鱼烧年糕");
        keywordsMap.put("新周记", "浙菜、杭帮菜、家常");
        keywordsMap.put("皇饭儿", "浙菜、杭帮菜、传统");
        keywordsMap.put("西北面馆", "西北菜、拉面、牛肉拉面、油泼面、臊子面");
        keywordsMap.put("老米家大雨泡馍", "西北菜、泡馍、牛肉泡馍、掰馍");
        keywordsMap.put("贾三灌汤包", "小吃、灌汤包、八宝粥、凉皮、烤串");
        keywordsMap.put("定家小酥肉", "小吃、小酥肉");
        keywordsMap.put("马洪小炒泡馍", "西北菜、小炒泡馍、羊肉");
        keywordsMap.put("老刘家牛羊肉泡馍", "西北菜、牛羊肉泡馍");
        keywordsMap.put("湘味人家", "湘菜、剁椒鱼头、辣椒炒肉、口味虾、香辣");
        keywordsMap.put("笨罗卜浏阳菜馆", "湘菜、辣椒炒肉、醋蒸鸡、酸菜炒粉皮");
        keywordsMap.put("费大厨辣椒炒肉", "湘菜、辣椒炒肉、香芋蒸排骨、擂茄子");
        keywordsMap.put("炊烟小炒黄牛肉", "湘菜、小炒黄牛肉、剁椒鱼头、口味虾");
        keywordsMap.put("大碗先生", "湘菜、辣椒炒肉、擂茄子、农家一碗香");
        keywordsMap.put("玉楼东", "湘菜、麻辣子鸡、口味蛇、剁椒鱼头");
        keywordsMap.put("潮汕牛肉火锅", "火锅、潮汕牛肉、吊龙、匙仁、五花趾、沙茶");
        keywordsMap.put("八合里牛肉火锅", "火锅、潮汕牛肉、匙仁、吊龙、沙茶");
        keywordsMap.put("陈鹏鹏潮汕卤鹅", "粤菜、卤鹅、鹅肝、鹅肉饭");
        keywordsMap.put("蘩楼", "粤菜、早茶、虾饺、红米肠、榴莲酥");
        keywordsMap.put("顺德公猪肚鸡", "粤菜、猪肚鸡、腊味煲仔饭");
        keywordsMap.put("新发烧腊茶餐厅", "茶餐厅、烧鹅、叉烧饭、菠萝油、冻奶茶、汉堡");
        keywordsMap.put("兰州拉面", "西北菜、拉面、牛肉拉面");
        keywordsMap.put("狗不理包子", "天津菜、包子、三鲜包子");
        keywordsMap.put("桂园餐厅", "天津菜、黑蒜子牛肉粒、八珍豆腐、爆三样");
        keywordsMap.put("红旗饭庄", "天津菜、八珍豆腐、九转大肠");
        keywordsMap.put("天泰楼", "天津菜、老爆三、罾蹦鲤鱼");
        keywordsMap.put("石头门坎", "小吃、素包");
        keywordsMap.put("东北饺子王", "东北菜、饺子、锅包肉、地三鲜、酸菜");
        keywordsMap.put("老厨家", "东北菜、锅包肉、地三鲜、杀猪菜");
        keywordsMap.put("华梅西餐厅", "西餐、俄式、红菜汤、罐焖牛肉、牛排");
        keywordsMap.put("波特曼西餐厅", "西餐、俄式、红菜汤、罐焖牛肉、黑列巴、牛排");
        keywordsMap.put("山河屯铁锅炖", "东北菜、铁锅炖、排骨、大鹅、地锅鸡");
        keywordsMap.put("老仁义酒楼", "东北菜、牛肉蒸饺、锅包肉");
        keywordsMap.put("新疆大盘鸡", "西北菜、大盘鸡、羊肉串、手抓饭、皮带面");
        keywordsMap.put("马风花大盘鸡", "西北菜、大盘鸡、皮带面");
        keywordsMap.put("血站大盘鸡", "西北菜、大盘鸡、大盘肚、大盘鱼");
        keywordsMap.put("柴窝堡22号辣子鸡", "西北菜、辣子鸡、大盘鸡、手抓饭、烤串");
        keywordsMap.put("丝路北牧油画新疆菜", "西北菜、架子肉、烤包子、手抓饭、大盘鸡");
        keywordsMap.put("楼兰小烤肉", "西北菜、烤肉、红柳烤肉、架子肉");

        // 获取所有餐厅
        List<Restaurant> allRestaurants = restaurantMapper.selectList(null);
        int count = 0;

        for (Restaurant r : allRestaurants) {
            String name = r.getName();
            if (keywordsMap.containsKey(name)) {
                String keywords = keywordsMap.get(name);
                String existingDesc = r.getDescription() != null ? r.getDescription() : "";
                // 去除已有的 " | 关键词：" 部分（如果存在），避免重复追加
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