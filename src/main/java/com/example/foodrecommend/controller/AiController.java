package com.example.foodrecommend.controller;

import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.CozeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
public class AiController {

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

    // ===== 美食词云数据 =====
    @GetMapping("/word-cloud")
    public ApiResult<List<Map<String, Object>>> getWordCloud() {
        List<Map<String, Object>> words = new ArrayList<>();
        
        String[] foodWords = {
            "火锅", "烧烤", "日料", "粤菜", "川菜", "北京菜", "浙菜", "湘菜", "西北菜", "东北菜",
            "烤鸭", "海鲜", "甜品", "咖啡", "奶茶", "汉堡", "披萨", "寿司", "拉面", "饺子",
            "炸鸡", "牛排", "烤鱼", "小龙虾", "冒菜", "串串", "麻辣烫", "酸菜鱼", "红烧肉", "佛跳墙"
        };
        
        String[] colors = {"#e67e22", "#c0392b", "#27ae60", "#2980b9", "#8e44ad", "#f39c12", "#1abc9c", "#34495e"};
        
        for (int i = 0; i < foodWords.length; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("text", foodWords[i]);
            item.put("weight", 10 + (i % 5) * 5 + (int) (Math.random() * 10));
            item.put("color", colors[i % colors.length]);
            item.put("rotation", (i % 3 - 1) * 15);
            words.add(item);
        }
        
        return ApiResult.success(words);
    }

    // ===== 智能推荐卡片（盲盒形式） =====
    @GetMapping("/recommendations")
    public ApiResult<List<Map<String, Object>>> getRecommendations() {
        List<Restaurant> all = restaurantMapper.selectList(null);
        
        Random random = new Random();
        List<Restaurant> shuffled = new ArrayList<>(all);
        Collections.shuffle(shuffled, random);
        
        List<Map<String, Object>> result = new ArrayList<>();
        String[] suffixes = {"招牌", "主厨推荐", "人气", "限定", "经典"};
        
        for (int i = 0; i < Math.min(6, shuffled.size()); i++) {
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
            
            String dishName = suffixes[i % suffixes.length] + "·" + r.getName() + "套餐";
            item.put("dishName", dishName);
            
            BigDecimal price = (r.getAvgPrice() == null)
                    ? BigDecimal.valueOf(68)
                    : r.getAvgPrice().multiply(BigDecimal.valueOf(0.8 + (i % 5) * 0.1)).setScale(0, BigDecimal.ROUND_HALF_UP);
            item.put("dishPrice", price);
            
            // 匹配维度（模拟）
            int taste = 30 + random.nextInt(20);
            int history = 35 + random.nextInt(20);
            int region = 100 - taste - history;
            item.put("matchDimensions", Arrays.asList(
                Map.of("name", "口味", "value", taste, "color", "#e67e22"),
                Map.of("name", "历史收藏", "value", history, "color", "#c0392b"),
                Map.of("name", "地域", "value", region, "color", "#27ae60")
            ));
            
            // 匹配类型：红色=高度匹配，浅蓝=新品尝试
            item.put("matchType", i % 3 == 0 ? "hot" : "new");
            
            result.add(item);
        }
        
        return ApiResult.success(result);
    }

    // ===== 快速开始推荐 =====
    @GetMapping("/quick-starts")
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

    // ===== AI 对话（词云点击后调用） =====
    @PostMapping("/recommend-by-keyword")
    public ApiResult<Map<String, Object>> recommendByKeyword(@RequestBody String keyword) {
        List<Restaurant> all = restaurantMapper.selectList(null);
        
        List<Restaurant> filtered = all.stream()
                .filter(r -> r.getName().contains(keyword) || 
                           r.getCuisine().contains(keyword) ||
                           r.getAddress().contains(keyword))
                .collect(Collectors.toList());
        
        if (filtered.isEmpty()) {
            filtered = all;
        }
        
        Collections.shuffle(filtered);
        Restaurant r = filtered.get(0);
        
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

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestParam String botType, @RequestBody String userMessage) {
        String botId = getBotIdByType(botType);
        if (botId == null) {
            return Flux.just("event: error\ndata: 无效的智能体类型\n\n");
        }

        return cozeService.chatStream(botId, userMessage)
                .map(rawData -> {
                    System.out.println("📤 转发数据: " + rawData);
                    if (rawData.startsWith("event:") || rawData.startsWith("data:")) {
                        return rawData + "\n";
                    }
                    return "data: " + rawData + "\n\n";
                });
    }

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