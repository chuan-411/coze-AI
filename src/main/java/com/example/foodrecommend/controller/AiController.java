package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.CozeService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
/**
 * AI 智能推荐与对话控制器
 * 提供美食词云、智能推荐卡片、快速提问、基于关键词的餐厅推荐以及流式 AI 对话等功能。
 * 该控制器集成了 Coze AI 平台，通过配置不同的 Bot ID 实现不同场景的智能问答。
 * 
 * ==================== 权限要求 ====================
 * - 词云、推荐卡片、快速提问、关键词推荐：公共接口，允许匿名访问
 * - AI对话接口（/api/ai/chat/stream）：需要登录，支持 user、manager、boss 角色
 * - 更新餐厅关键词：需要 manager 角色（管理员操作）
 */
@RestController
@RequestMapping("/api/ai")
@RequireRole({"user", "manager", "boss"})
public class AiController {

    private static final Logger logger = LoggerFactory.getLogger(AiController.class);

    @Autowired
    private CozeService cozeService;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Value("${coze.api.bot.recommend}")
    private String recommendBotId;

    @Value("${coze.api.bot.route}")
    private String routeBotId;

    @Value("${coze.api.bot.budget}")
    private String budgetBotId;

    @Value("${coze.api.bot.avoid-pit}")
    private String avoidPitBotId;

    // 接口1：获取美食词云数据

    /**
     *
     * @return ApiResult<List<Map<String, Object>>> 词云数据
     */
    @GetMapping("/word-cloud")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<List<Map<String, Object>>> getWordCloud() {
        List<Map<String, Object>> words = new ArrayList<>();
        //硬编码美食词汇
        String[] foodWords = {
                "火锅", "烧烤", "日料", "粤菜", "川菜", "北京菜", "浙菜", "湘菜", "西北菜", "东北菜",
                "烤鸭", "海鲜", "甜品", "咖啡", "奶茶", "汉堡", "披萨", "寿司", "拉面", "饺子",
                "炸鸡", "牛排", "烤鱼", "小龙虾", "冒菜", "串串", "麻辣烫", "酸菜鱼", "红烧肉", "佛跳墙"
        };
        //预设颜色列表
        String[] colors = {"#e67e22", "#c0392b", "#27ae60", "#2980b9", "#8e44ad", "#f39c12", "#1abc9c", "#34495e"};
        //构建词云项
        for (int i = 0; i < foodWords.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("text", foodWords[i]);
            // 权重：基础值10 + 循环偏移 + 随机增量，使大小有区分度
            item.put("weight", 10 + (i % 5) * 5 + (int) (Math.random() * 10));
            item.put("color", colors[i % colors.length]);
            item.put("rotation", (i % 3 - 1) * 15);
            words.add(item);
        }

        return ApiResult.success(words);
    }

    // 接口2：智能推荐卡片（盲盒形式）

    /**
     *
     * @return ApiResult<List<Map<String, Object>>> 推荐卡片列表
     */
    @GetMapping("/recommendations")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<List<Map<String, Object>>> getRecommendations() {
        List<Restaurant> all = restaurantMapper.selectList(null); //查询所有餐厅

        Random random = new Random();
        List<Restaurant> shuffled = new ArrayList<>(all);
        Collections.shuffle(shuffled, random);

        List<Map<String, Object>> result = new ArrayList<>();
        String[] suffixes = {"招牌", "主厨推荐", "人气", "限定", "经典"};
        //取前4家
        for (int i = 0; i < Math.min(4, shuffled.size()); i++) {
            Restaurant r = shuffled.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("restaurantName", r.getName());
            item.put("cuisine", r.getCuisine());
            item.put("city", r.getCity());
            item.put("rating", r.getRating());
            item.put("avgPrice", r.getAvgPrice());
            item.put("imageUrl", r.getImageUrl());
            item.put("address", r.getAddress());
            //虚拟菜品名称
            String dishName = suffixes[i % suffixes.length] + "·" + r.getName() + "套餐";
            item.put("dishName", dishName);
            //虚拟价格
            BigDecimal price = (r.getAvgPrice() == null)
                    ? BigDecimal.valueOf(68)
                    : r.getAvgPrice().multiply(BigDecimal.valueOf(0.8 + (i % 5) * 0.1)).setScale(0, BigDecimal.ROUND_HALF_UP);
            item.put("dishPrice", price);
            //虚拟匹配维度
            int taste = 30 + random.nextInt(20);
            int history = 35 + random.nextInt(20);
            int region = 100 - taste - history;
            item.put("matchDimensions", Arrays.asList(
                    Map.of("name", "口味", "value", taste, "color", "#e67e22"),
                    Map.of("name", "历史收藏", "value", history, "color", "#c0392b"),
                    Map.of("name", "地域", "value", region, "color", "#27ae60")
            ));
            //标记匹配类型
            item.put("matchType", i % 3 == 0 ? "hot" : "new");

            result.add(item);
        }

        return ApiResult.success(result);
    }

    // 接口3： 快速开始推荐 （预设的搜索建议文本）

    /**
     *
     * @return ApiResult<List<String>> 建议文本列表
     */
    @GetMapping("/quick-starts")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<List<String>> getQuickStarts() {
        List<String> suggestions = Arrays.asList(
                "推荐一家北京好吃的烤鸭店",
                "附近有什么性价比高的火锅?",
                "适合减脂的清淡菜品推荐",
                "广州有什么必吃的粤菜?",
                "推荐一家上海的日料店",
                "成都有什么地道的川菜?"
        );
        return ApiResult.success(suggestions);
    }

    // 接口4： 批量更新餐厅菜品关键词（用于精准搜索）

    /**
     *
     * @return ApiResult<String> 操作结果消息
     */
    @GetMapping("/update-restaurant-keywords")
    @RequireRole("manager")
    public ApiResult<String> updateRestaurantKeywords() {
        Map<Integer, List<String>> restaurantKeywords = new HashMap<>();
        // 硬编码关键词映射（餐厅ID -> 关键词列表）
        restaurantKeywords.put(1, Arrays.asList("粤菜", "早茶", "虾饺", "叉烧包", "肠粉", "凤爪", "烧鹅", "点心"));
        restaurantKeywords.put(2, Arrays.asList("北京菜", "烤鸭", "果木烤鸭", "鸭架汤", "薄饼", "葱丝", "甜面酱"));
        restaurantKeywords.put(3, Arrays.asList("西餐", "披萨", "意式披萨", "芝士", "拉丝", "意面"));
        restaurantKeywords.put(4, Arrays.asList("北京菜", "烤鸭", "挂炉烤鸭", "薄饼", "葱丝", "甜面酱", "中华老字号"));
        restaurantKeywords.put(5, Arrays.asList("火锅", "川味火锅", "番茄锅底", "牛油锅底", "毛肚", "鸭肠", "黄喉"));
        restaurantKeywords.put(6, Arrays.asList("北京菜", "烤鸭", "京味小菜", "创意鸭料理"));
        restaurantKeywords.put(7, Arrays.asList("火锅", "涮羊肉", "手切羊肉", "麻酱蘸料", "麻酱糖饼"));
        restaurantKeywords.put(8, Arrays.asList("川菜", "小龙虾", "麻辣小龙虾", "蒜蓉小龙虾", "辣子鸡", "烧烤"));
        restaurantKeywords.put(9, Arrays.asList("小吃", "北京小吃", "豌豆黄", "驴打滚", "艾窝窝", "豆汁", "焦圈"));
        restaurantKeywords.put(10, Arrays.asList("川菜", "水煮鱼", "麻婆豆腐", "回锅肉", "麻辣"));
        restaurantKeywords.put(11, Arrays.asList("日料", "刺身", "三文鱼", "寿司", "日式拉面", "海鲜"));
        restaurantKeywords.put(12, Arrays.asList("本帮菜", "红烧肉", "响油鳝糊", "油爆虾", "浓油赤酱"));
        restaurantKeywords.put(13, Arrays.asList("小吃", "小笼包", "蟹粉小笼", "鲜肉小笼"));
        restaurantKeywords.put(14, Arrays.asList("本帮菜", "蟹粉生煎", "桂花拉糕", "点心"));
        restaurantKeywords.put(15, Arrays.asList("本帮菜", "红烧肉", "响油鳝糊", "蟹粉豆腐"));
        restaurantKeywords.put(16, Arrays.asList("粤菜", "早茶", "虾饺皇", "凤爪", "叉烧包", "肠粉"));
        restaurantKeywords.put(17, Arrays.asList("粤菜", "早茶", "大虾饺", "烧鹅", "酥豆腐"));
        restaurantKeywords.put(18, Arrays.asList("粤菜", "早茶", "虾饺", "叉烧包", "红米肠"));
        restaurantKeywords.put(19, Arrays.asList("粤菜", "早茶", "乳鸽", "流沙包", "煲仔饭", "甜品"));
        restaurantKeywords.put(20, Arrays.asList("粤菜", "早茶", "文昌鸡", "乳鸽", "虾饺"));
        restaurantKeywords.put(21, Arrays.asList("甜品", "双皮奶", "奶糊", "糖水"));
        restaurantKeywords.put(22, Arrays.asList("川菜", "火锅", "牛油锅底", "毛肚", "鸭肠", "黄喉"));
        restaurantKeywords.put(23, Arrays.asList("火锅", "牛油红锅", "鲜牛肉"));
        restaurantKeywords.put(24, Arrays.asList("川菜", "麻婆豆腐", "夫妻肺片", "回锅肉"));
        restaurantKeywords.put(25, Arrays.asList("川菜", "甜皮鸭", "宫保鸡丁", "鱼香肉丝"));
        restaurantKeywords.put(26, Arrays.asList("川菜", "烤鱼", "麻辣烤鱼", "烤脑花", "烧烤"));
        restaurantKeywords.put(27, Arrays.asList("小吃", "水饺", "红油水饺"));
        restaurantKeywords.put(28, Arrays.asList("浙菜", "西湖醋鱼", "龙井虾仁", "东坡肉", "叫化鸡"));
        restaurantKeywords.put(29, Arrays.asList("浙菜", "西湖醋鱼", "宋嫂鱼羹", "龙井虾仁", "东坡肉"));
        restaurantKeywords.put(30, Arrays.asList("浙菜", "东坡肉", "西湖酥藕", "定胜糕", "小笼包"));
        restaurantKeywords.put(31, Arrays.asList("浙菜", "红烧肉", "脆皮大肠", "黄鱼烧年糕"));
        restaurantKeywords.put(32, Arrays.asList("浙菜", "杭帮菜", "家常"));
        restaurantKeywords.put(33, Arrays.asList("浙菜", "杭帮菜", "传统"));
        restaurantKeywords.put(34, Arrays.asList("西北菜", "拉面", "牛肉拉面", "油泼面", "臊子面"));
        restaurantKeywords.put(35, Arrays.asList("西北菜", "泡馍", "牛肉泡馍", "掰馍"));
        restaurantKeywords.put(36, Arrays.asList("小吃", "灌汤包", "八宝粥", "凉皮", "烤串"));
        restaurantKeywords.put(37, Arrays.asList("小吃", "小酥肉"));
        restaurantKeywords.put(38, Arrays.asList("西北菜", "小炒泡馍", "羊肉"));
        restaurantKeywords.put(39, Arrays.asList("西北菜", "牛羊肉泡馍"));
        restaurantKeywords.put(40, Arrays.asList("湘菜", "剁椒鱼头", "辣椒炒肉", "口味虾", "香辣"));
        restaurantKeywords.put(41, Arrays.asList("湘菜", "辣椒炒肉", "醋蒸鸡", "酸菜炒粉皮", "浏阳菜"));
        restaurantKeywords.put(42, Arrays.asList("湘菜", "辣椒炒肉", "香芋蒸排骨", "擂茄子"));
        restaurantKeywords.put(43, Arrays.asList("湘菜", "小炒黄牛肉", "剁椒鱼头", "口味虾"));
        restaurantKeywords.put(44, Arrays.asList("湘菜", "辣椒炒肉", "擂茄子", "农家一碗香"));
        restaurantKeywords.put(45, Arrays.asList("湘菜", "麻辣子鸡", "口味蛇", "剁椒鱼头"));
        restaurantKeywords.put(46, Arrays.asList("火锅", "潮汕牛肉", "吊龙", "匙仁", "五花趾", "沙茶"));
        restaurantKeywords.put(47, Arrays.asList("火锅", "潮汕牛肉", "匙仁", "吊龙", "沙茶"));
        restaurantKeywords.put(48, Arrays.asList("粤菜", "卤鹅", "鹅肝", "鹅肉饭"));
        restaurantKeywords.put(49, Arrays.asList("粤菜", "早茶", "虾饺", "红米肠", "榴莲酥"));
        restaurantKeywords.put(50, Arrays.asList("粤菜", "猪肚鸡", "腊味煲仔饭"));
        restaurantKeywords.put(51, Arrays.asList("茶餐厅", "烧鹅", "叉烧饭", "菠萝油", "冻奶茶"));
        restaurantKeywords.put(52, Arrays.asList("西北菜", "拉面", "牛肉拉面"));
        restaurantKeywords.put(53, Arrays.asList("天津菜", "包子", "三鲜包子"));
        restaurantKeywords.put(54, Arrays.asList("天津菜", "黑蒜子牛肉粒", "八珍豆腐", "爆三样"));
        restaurantKeywords.put(55, Arrays.asList("天津菜", "八珍豆腐", "九转大肠"));
        restaurantKeywords.put(56, Arrays.asList("天津菜", "老爆三", "罾蹦鲤鱼"));
        restaurantKeywords.put(57, Arrays.asList("小吃", "素包"));
        restaurantKeywords.put(58, Arrays.asList("东北菜", "饺子", "锅包肉", "地三鲜", "酸菜"));
        restaurantKeywords.put(59, Arrays.asList("东北菜", "锅包肉", "地三鲜", "杀猪菜"));
        restaurantKeywords.put(60, Arrays.asList("西餐", "俄式", "红菜汤", "罐焖牛肉", "软煎马哈鱼"));
        restaurantKeywords.put(61, Arrays.asList("西餐", "俄式", "红菜汤", "罐焖牛肉", "黑列巴"));
        restaurantKeywords.put(62, Arrays.asList("东北菜", "铁锅炖", "排骨", "大鹅", "地锅鸡"));
        restaurantKeywords.put(63, Arrays.asList("东北菜", "牛肉蒸饺", "锅包肉"));
        restaurantKeywords.put(64, Arrays.asList("西北菜", "大盘鸡", "羊肉串", "手抓饭", "皮带面"));
        restaurantKeywords.put(65, Arrays.asList("西北菜", "大盘鸡", "皮带面"));
        restaurantKeywords.put(66, Arrays.asList("西北菜", "大盘鸡", "大盘肚", "大盘鱼"));
        restaurantKeywords.put(67, Arrays.asList("西北菜", "辣子鸡", "大盘鸡", "手抓饭", "烤串"));
        restaurantKeywords.put(68, Arrays.asList("西北菜", "架子肉", "烤包子", "手抓饭", "大盘鸡"));
        restaurantKeywords.put(69, Arrays.asList("西北菜", "烤肉", "红柳烤肉", "架子肉"));

        int count = 0;
        //遍历映射，更新每个餐厅的description
        for (Map.Entry<Integer, List<String>> entry : restaurantKeywords.entrySet()) {
            Integer id = entry.getKey();
            List<String> keywords = entry.getValue();
            Restaurant r = restaurantMapper.selectById(id);
            if (r != null) {
                String existingDesc = r.getDescription() != null ? r.getDescription() : "";
                String newKeywords = String.join("、", keywords);
                String newDesc = existingDesc + " | 关键词：" + newKeywords;
                r.setDescription(newDesc);
                restaurantMapper.updateById(r);
                count++;
            }
        }

        return ApiResult.success("成功为 " + count + " 家餐厅添加菜品关键词");
    }

    // 接口5：基于关键词推荐餐厅（词云点击后调用）

    /**
     *
     * @param request 包含 keyword 的 JSON 请求体
     * @return ApiResult<Map<String, Object>> 包含推荐的餐厅、菜品名、价格和理由
     */
    @PostMapping("/recommend-by-keyword")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public ApiResult<Map<String, Object>> recommendByKeyword(@RequestBody Map<String, String> request) {
        String keyword = request.get("keyword");
        if (keyword == null || keyword.trim().isEmpty()) {
            return ApiResult.error("关键词不能为空");
        }
        System.out.println("===== 收到关键词: [" + keyword + "] =====");

        List<Restaurant> all = restaurantMapper.selectList(null);
        //优先级匹配集合
        List<Restaurant> descMatches = new ArrayList<>();
        List<Restaurant> nameMatches = new ArrayList<>();
        List<Restaurant> cuisineMatches = new ArrayList<>();

        for (Restaurant r : all) {
            //1.在description中提取“关键词：”后的部分，检查是否包含该词
            if (r.getDescription() != null) {
                String desc = r.getDescription();
                int keywordIndex = desc.indexOf("关键词：");
                if (keywordIndex >= 0) {
                    String keywordPart = desc.substring(keywordIndex + 4);
                    String[] keywords = keywordPart.split("、");
                    boolean match = false;
                    for (String kw : keywords) {
                        kw = kw.trim();
                        if (kw.equals(keyword) || kw.contains(keyword)) {
                            match = true;
                            break;
                        }
                    }
                    if (match) {
                        descMatches.add(r);
                        continue;
                    }
                }
            }
            //2.名称完全匹配
            if (r.getName() != null && r.getName().equals(keyword)) {
                nameMatches.add(r);
            } else if (r.getCuisine() != null && r.getCuisine().equals(keyword)) {
                //3.菜系完全匹配
                cuisineMatches.add(r);
            }
        }
        //合并结果，按优先级排序
        List<Restaurant> filtered = new ArrayList<>();
        filtered.addAll(descMatches);
        filtered.addAll(nameMatches);
        filtered.addAll(cuisineMatches);
        //若未匹配到，尝试使用菜品->菜系映射进行回退
        if (filtered.isEmpty()) {
            Map<String, List<String>> dishCuisineMap = new HashMap<>();
            dishCuisineMap.put("火锅", Arrays.asList("火锅"));
            dishCuisineMap.put("烧烤", Arrays.asList("川菜", "西北菜", "东北菜"));
            dishCuisineMap.put("日料", Arrays.asList("日料"));
            dishCuisineMap.put("粤菜", Arrays.asList("粤菜"));
            dishCuisineMap.put("川菜", Arrays.asList("川菜"));
            dishCuisineMap.put("北京菜", Arrays.asList("北京菜"));
            dishCuisineMap.put("浙菜", Arrays.asList("浙菜"));
            dishCuisineMap.put("湘菜", Arrays.asList("湘菜"));
            dishCuisineMap.put("西北菜", Arrays.asList("西北菜"));
            dishCuisineMap.put("东北菜", Arrays.asList("东北菜"));
            dishCuisineMap.put("烤鸭", Arrays.asList("北京菜"));
            dishCuisineMap.put("海鲜", Arrays.asList("粤菜", "浙菜"));
            dishCuisineMap.put("甜品", Arrays.asList("粤菜", "甜品"));
            dishCuisineMap.put("咖啡", Arrays.asList("西餐"));
            dishCuisineMap.put("奶茶", Arrays.asList("粤菜", "茶餐厅"));
            dishCuisineMap.put("汉堡", Arrays.asList("西餐"));
            dishCuisineMap.put("披萨", Arrays.asList("西餐"));
            dishCuisineMap.put("寿司", Arrays.asList("日料"));
            dishCuisineMap.put("拉面", Arrays.asList("日料", "西北菜"));
            dishCuisineMap.put("饺子", Arrays.asList("东北菜", "北京菜"));
            dishCuisineMap.put("炸鸡", Arrays.asList("西餐", "川菜"));
            dishCuisineMap.put("牛排", Arrays.asList("西餐"));
            dishCuisineMap.put("烤鱼", Arrays.asList("川菜"));
            dishCuisineMap.put("小龙虾", Arrays.asList("川菜", "湘菜"));
            dishCuisineMap.put("冒菜", Arrays.asList("川菜"));
            dishCuisineMap.put("串串", Arrays.asList("川菜"));
            dishCuisineMap.put("麻辣烫", Arrays.asList("川菜"));
            dishCuisineMap.put("酸菜鱼", Arrays.asList("川菜", "湘菜"));
            dishCuisineMap.put("红烧肉", Arrays.asList("本帮菜", "浙菜"));
            dishCuisineMap.put("佛跳墙", Arrays.asList("粤菜"));
            dishCuisineMap.put("水煮鱼", Arrays.asList("川菜"));
            dishCuisineMap.put("麻婆豆腐", Arrays.asList("川菜"));
            dishCuisineMap.put("叉烧包", Arrays.asList("粤菜"));
            dishCuisineMap.put("虾饺", Arrays.asList("粤菜"));
            dishCuisineMap.put("肠粉", Arrays.asList("粤菜"));
            dishCuisineMap.put("小笼包", Arrays.asList("浙菜", "小吃"));
            dishCuisineMap.put("锅包肉", Arrays.asList("东北菜"));
            dishCuisineMap.put("大盘鸡", Arrays.asList("西北菜"));
            dishCuisineMap.put("泡馍", Arrays.asList("西北菜"));
            dishCuisineMap.put("烤串", Arrays.asList("西北菜", "川菜"));
            dishCuisineMap.put("炒饭", Arrays.asList("粤菜", "茶餐厅"));

            List<String> cuisines = dishCuisineMap.get(keyword);
            if (cuisines != null) {
                filtered = all.stream()
                        .filter(r -> r.getCuisine() != null &&
                                cuisines.stream().anyMatch(c -> r.getCuisine().contains(c)))
                        .collect(Collectors.toList());
            }
        }
        //若仍然为空，则返回所有餐厅
        if (filtered.isEmpty()) {
            filtered = all;
        }
        //取第一个结果作为推荐
        Restaurant r = filtered.get(0);
        //构造虚拟菜品名称和价格
        String[] dishNames = {"招牌套餐", "主厨精选", "人气爆款", "限定特惠"};
        String dishName = keyword + " · " + dishNames[(int)(Math.random() * dishNames.length)];

        BigDecimal dishPrice = (r.getAvgPrice() == null)
                ? BigDecimal.valueOf(88)
                : r.getAvgPrice().multiply(BigDecimal.valueOf(0.9)).setScale(0, BigDecimal.ROUND_HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("restaurant", r);
        result.put("dishName", dishName);
        result.put("dishPrice", dishPrice);
        result.put("reason", "根据您选择的「" + keyword + "」为您推荐这家餐厅的招牌菜品");

        return ApiResult.success(result);
    }
    //接口6：流式AI对话接口（SSE）
    //根据传入的 botType 选择对应的智能体，将用户消息转发给 Coze 平台，并以流式方式返回 AI 的回复（逐词/逐句输出）。
    /**
     * 流式 AI 对话接口（Server-Sent Events）
     * <p>
     * 核心功能：
     * 1. 根据 botType 映射到对应的 Coze 智能体 Bot ID
     * 2. 从请求中动态获取用户ID（由 JwtAuthenticationFilter 设置）
     * 3. 将用户消息转发给 CozeService，支持流式响应
     * 4. 用户ID不再硬编码，而是从登录态动态获取
     * <p>
     * 用户ID获取逻辑：
     * - 已登录用户：从 request.getAttribute("userId") 获取，格式为 "user-{userId}"
     * - 未登录用户：生成临时标识，格式为 "anonymous-{timestamp}"
     *
     * @param botType     智能体类型：recommend(美食推荐)/route(路线规划)/budget(预算管理)/avoidPit(避坑指南)
     * @param userMessage 用户输入的文本消息
     * @param request     HTTP 请求对象，用于获取用户登录态信息
     * @return Flux<String> SSE 格式的数据流，每个事件为前端期望的 JSON 格式 {"type": "answer", "content": "..."}
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(
            @Parameter(description = "智能体类型：recommend/route/budget/avoidPit", example = "recommend")
            @RequestParam String botType,
            @RequestBody String userMessage,
            HttpServletRequest request) {
        // 1. 根据类型获取对应的 Bot ID
        String botId = getBotIdByType(botType);
        if (botId == null) {
            return Flux.just("event: error\ndata: 无效的智能体类型\n\n");
        }

        // 2. 动态获取用户ID（从请求属性中，由 JwtAuthenticationFilter 设置）
        Long userId = (Long) request.getAttribute("userId");
        // 已登录用户使用用户ID，未登录用户生成临时匿名标识
        String userIdStr = userId != null ? "user-" + userId : "anonymous-" + System.currentTimeMillis();

        logger.info("[AiController] 用户发起AI对话，userId={}, botType={}", userIdStr, botType);

        // 3. 调用 CozeService 发起流式对话（用户ID动态传入，不再硬编码）
        return cozeService.chatStream(botId, userIdStr, userMessage);
    }

    // 测试接口：直接返回模拟数据，用于验证前端解析逻辑
    @PostMapping(value = "/chat/test", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public Flux<String> chatTest(@RequestBody String userMessage) {
        return Flux.just(
                "data: {\"type\":\"answer\",\"content\":\"这是一个测试回复。\"}\n\n",
                "data: {\"type\":\"answer\",\"content\":\"您的消息是：" + userMessage + "\"}\n\n"
        );
    }

    //私有辅助方法
    /**
     * 根据智能体类型获取对应的Bot ID
     * @param botType 类型字符串
     * @return Bot ID，若类型无效则返回 null
     */
    private String getBotIdByType(String botType) {
        return switch (botType) {
            case "recommend" -> recommendBotId;
            case "route" -> routeBotId;
            case "budget" -> budgetBotId;
            case "avoidPit" -> avoidPitBotId;
            default -> null;
        };
    }
}