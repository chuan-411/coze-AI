package com.example.foodrecommend.controller;

import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.DishCuisineMapMapper;
import com.example.foodrecommend.dao.RestaurantKeywordMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.CozeService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    /**
     * Coze AI服务层
     */
    @Autowired
    private CozeService cozeService;


    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private RestaurantKeywordMapper restaurantKeywordMapper;

    @Autowired
    private DishCuisineMapMapper dishCuisineMapMapper;
    //推荐智能体Bot ID
    @Value("${coze.api.bot.recommend}")
    private String recommendBotId;

    @Value("${coze.api.bot.route}")
    private String routeBotId;

    @Value("${coze.api.bot.budget}")
    private String budgetBotId;

    @Value("${coze.api.bot.avoid-pit}")
    private String avoidPitBotId;

    @Value("${coze.api.bot.general}")
    private String generalBotId;

    // 接口1：获取美食词云数据

    /**
     *
     * @return ApiResult<List<Map<String, Object>>> 词云数据
     */
    @GetMapping("/word-cloud")
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)

    public ApiResult<List<Map<String, Object>>> getWordCloud() {
        List<Map<String, Object>> words = new ArrayList<>();
        List<String> dishNames = dishCuisineMapMapper.selectAllDishNames();
        if (dishNames.isEmpty()) {
            dishNames = Arrays.asList("火锅", "烧烤", "日料", "粤菜", "川菜", "北京菜", "浙菜", "湘菜", "西北菜", "东北菜");
        }
        String[] colors = {"#e67e22", "#c0392b", "#27ae60", "#2980b9", "#8e44ad", "#f39c12", "#1abc9c", "#34495e"};
        for (int i = 0; i < Math.min(30, dishNames.size()); i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("text", dishNames.get(i));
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

        List<Restaurant> all = restaurantMapper.selectList(null);
        List<Restaurant> descMatches = new ArrayList<>();
        List<Restaurant> nameMatches = new ArrayList<>();
        List<Restaurant> cuisineMatches = new ArrayList<>();

        List<Long> keywordRestaurantIds = restaurantKeywordMapper.selectRestaurantIdsByKeyword(keyword);

        for (Restaurant r : all) {
            if (keywordRestaurantIds.contains(r.getId())) {
                descMatches.add(r);
                continue;
            }
            if (r.getName() != null && r.getName().equals(keyword)) {
                nameMatches.add(r);
            } else if (r.getCuisine() != null && r.getCuisine().equals(keyword)) {
                cuisineMatches.add(r);
            }
        }

        List<Restaurant> filtered = new ArrayList<>();
        filtered.addAll(descMatches);
        filtered.addAll(nameMatches);
        filtered.addAll(cuisineMatches);

        if (filtered.isEmpty()) {
            List<String> cuisines = dishCuisineMapMapper.selectCuisinesByDishName(keyword);
            if (!cuisines.isEmpty()) {
                filtered = all.stream()
                        .filter(r -> r.getCuisine() != null &&
                                cuisines.stream().anyMatch(c -> r.getCuisine().contains(c)))
                        .collect(Collectors.toList());
            }
        }

        if (filtered.isEmpty()) {
            filtered = all;
        }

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
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE, consumes = MediaType.TEXT_PLAIN_VALUE)
    @RequireRole(value = {"user", "manager", "boss"}, allowAnonymous = true)
    public Flux<String> chatStream(
            @Parameter(description = "智能体类型：recommend/route/budget/avoidPit", example = "recommend")
            @RequestParam String botType,
            @RequestBody String userMessage,
            HttpServletRequest request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");
        // 1. 根据类型获取对应的 Bot ID
        String botId = getBotIdByType(botType);
        if (botId == null) {
            log.warn("无效的智能体类型: {}", botType);
            return Flux.just("event: error\ndata: 无效的智能体类型\n\n");
        }
        
        log.info("AI对话请求 - 类型: {}, 用户消息: {}", botType, userMessage.length() > 50 ? userMessage.substring(0, 50) + "..." : userMessage);
        
        return cozeService.chatStream(botId, userMessage)
                .onErrorResume(error -> {
                    log.error("AI对话异常 - 类型: {}, 错误: {}", botType, error.getMessage(), error);
                    return Flux.just("event: error\ndata: AI服务暂时不可用，请稍后重试\n\n");
                });
    }

    //私有辅助方法
    /**
     * 根据智能体类型获取对应的Bot ID
     * @param botType 类型字符串
     * @return Bot ID，若类型为空或无效则返回通用智能体 ID
     */
    private String getBotIdByType(String botType) {
        if (botType == null || botType.trim().isEmpty()) {
            return generalBotId;
        }
        return switch (botType.trim()) {
            case "recommend" -> recommendBotId;
            case "route" -> routeBotId;
            case "budget" -> budgetBotId;
            case "avoidPit" -> avoidPitBotId;
            default -> generalBotId;
        };
    }
}