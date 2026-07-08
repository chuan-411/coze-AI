package com.example.foodrecommend.controller;

import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ToolController {

    @Autowired
    private RestaurantMapper restaurantMapper;

    // ==================== 避坑功能 ====================
    @GetMapping("/avoid-pit/list")
    public ApiResult<List<Map<String, Object>>> getAvoidPitList(
            @RequestParam String city,
            @RequestParam(required = false) String type) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<Restaurant> restaurants = restaurantMapper.selectList(null);
        List<Restaurant> cityRestaurants = new ArrayList<>();
        for (Restaurant r : restaurants) {
            if (r.getCity().equals(city)) {
                cityRestaurants.add(r);
            }
        }
        Random random = new Random();
        for (Restaurant r : cityRestaurants) {
            if (random.nextDouble() > 0.7) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", r.getName());
                item.put("score", r.getRating());
                item.put("price", r.getAvgPrice());
                item.put("location", r.getAddress());
                String reason = getRandomReason(type, random);
                item.put("reason", reason);
                item.put("warning", getRandomWarning(reason));
                result.add(item);
            }
        }
        if (result.isEmpty() && random.nextDouble() > 0.5) {
            for (int i = 0; i < random.nextInt(3) + 1; i++) {
                Map<String, Object> item = new HashMap<>();
                String fakeName = getFakeRestaurantName(city, random);
                item.put("name", fakeName);
                item.put("score", 2.5 + random.nextDouble() * 1.0);
                item.put("price", 80 + random.nextInt(100));
                item.put("location", city + "市中心繁华地段");
                String reason = getRandomReason(type, random);
                item.put("reason", reason);
                item.put("warning", getRandomWarning(reason));
                result.add(item);
            }
        }
        return ApiResult.success(result);
    }

    private String getRandomReason(String type, Random random) {
        String[] reasons = {
            "价格虚高，菜品分量严重不足",
            "菜品味道极差，食材不新鲜",
            "服务态度恶劣，服务员爱答不理",
            "卫生条件差，厨房脏乱",
            "排队时间过长，性价比太低",
            "名不符实，网上好评都是刷出来的",
            "上菜速度极慢，催了多次才上齐",
            "环境嘈杂，座位拥挤",
            "菜品与图片严重不符",
            "结账时发现隐形消费"
        };
        if (type != null) {
            return switch (type) {
                case "price" -> "价格虚高，菜品分量严重不足";
                case "food" -> "菜品味道极差，食材不新鲜";
                case "service" -> "服务态度恶劣，服务员爱答不理";
                case "hygiene" -> "卫生条件差，厨房脏乱";
                case "queue" -> "排队时间过长，性价比太低";
                case "fake" -> "名不符实，网上好评都是刷出来的";
                default -> reasons[random.nextInt(reasons.length)];
            };
        }
        return reasons[random.nextInt(reasons.length)];
    }

    private String getRandomWarning(String reason) {
        if (reason.contains("价格")) return "建议提前查看菜单价格，避免被宰";
        if (reason.contains("味道")) return "建议先看评价再决定是否用餐";
        if (reason.contains("服务")) return "对服务有要求的慎选";
        if (reason.contains("卫生")) return "肠胃敏感者慎入";
        if (reason.contains("排队")) return "建议错峰用餐或提前取号";
        if (reason.contains("名不符实")) return "网红店噱头大，实际体验差";
        return "综合评价较差，建议谨慎选择";
    }

    private String getFakeRestaurantName(String city, Random random) {
        String[] prefixes = {city + "味道", city + "人家", city + "餐厅", city + "小厨", city + "私房菜", city + "酒楼"};
        String[] suffixes = {"总店", "旗舰店", "精选店", "精品店", "旗舰店", "至尊店"};
        return prefixes[random.nextInt(prefixes.length)] + suffixes[random.nextInt(suffixes.length)];
    }

    // ==================== 预算功能 ====================
    private static final Map<String, Double> purposeMultipliers = new HashMap<>();
    static {
        purposeMultipliers.put("daily", 1.0);
        purposeMultipliers.put("birthday", 1.3);
        purposeMultipliers.put("business", 1.8);
        purposeMultipliers.put("date", 1.5);
        purposeMultipliers.put("family", 1.2);
        purposeMultipliers.put("friends", 1.4);
    }

    @GetMapping("/budget/calculate")
    public ApiResult<Map<String, Object>> calculateBudget(
            @Parameter(description = "餐厅名称", example = "海底捞") @RequestParam String restaurant,
            @Parameter(description = "用餐人数", example = "4") @RequestParam(required = false) Integer people,
            @Parameter(description = "用餐用途：daily/birthday/business/date/family/friends", example = "family") 
            @RequestParam(required = false) String purpose) {

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("restaurant", restaurant);

        Restaurant found = findRestaurant(restaurant);
        double avgPrice = found != null && found.getAvgPrice() != null 
            ? found.getAvgPrice().doubleValue() 
            : estimatePrice(restaurant);
        
        result.put("avgPrice", Math.round(avgPrice));

        int actualPeople = people != null && people > 0 ? people : 2;
        double multiplier = purpose != null ? purposeMultipliers.getOrDefault(purpose, 1.0) : 1.0;
        double totalBudget = avgPrice * actualPeople * multiplier;
        
        List<Map<String, Object>> detail = new ArrayList<>();
        detail.add(createDetailItem("菜品消费", avgPrice * actualPeople));
        
        if ("business".equals(purpose) || "birthday".equals(purpose)) {
            detail.add(createDetailItem("酒水饮料", avgPrice * actualPeople * 0.3));
        } else if ("date".equals(purpose)) {
            detail.add(createDetailItem("酒水饮料", avgPrice * actualPeople * 0.2));
        } else {
            detail.add(createDetailItem("酒水饮料", avgPrice * actualPeople * 0.1));
        }
        
        if ("birthday".equals(purpose)) {
            detail.add(createDetailItem("生日蛋糕", 150));
        }
        
        if (actualPeople >= 10) {
            detail.add(createDetailItem("服务费", totalBudget * 0.1));
        }
        
        detail.add(createDetailItem("其他费用", avgPrice * actualPeople * 0.05));
        
        result.put("detail", detail);
        result.put("totalBudget", Math.round(totalBudget));
        
        String tips = generateTips(avgPrice, actualPeople, purpose);
        result.put("tips", tips);

        return ApiResult.success(result);
    }

    private Restaurant findRestaurant(String name) {
        List<Restaurant> all = restaurantMapper.selectList(null);
        return all.stream()
                .filter(r -> r.getName().toLowerCase().contains(name.toLowerCase()) 
                          || name.toLowerCase().contains(r.getName().toLowerCase()))
                .findFirst()
                .orElse(null);
    }

    private double estimatePrice(String restaurant) {
        String lower = restaurant.toLowerCase();
        if (lower.contains("海底捞") || lower.contains("全聚德") || lower.contains("四季民福")) return 150;
        if (lower.contains("火锅")) return 120;
        if (lower.contains("日料") || lower.contains("寿司")) return 180;
        if (lower.contains("川菜") || lower.contains("湘")) return 100;
        if (lower.contains("粤菜") || lower.contains("早茶")) return 90;
        if (lower.contains("西餐")) return 200;
        if (lower.contains("小吃")) return 40;
        return 100;
    }

    private Map<String, Object> createDetailItem(String name, double amount) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("amount", Math.round(amount));
        return item;
    }

    private String generateTips(double avgPrice, int people, String purpose) {
        StringBuilder tips = new StringBuilder();
        if (avgPrice > 150) tips.append("这家餐厅消费较高，建议提前查看团购优惠或会员折扣。");
        else if (avgPrice < 50) tips.append("这家餐厅性价比很高，适合日常用餐。");
        else tips.append("这家餐厅价格适中，人均消费在合理范围内。");
        
        if (people >= 6) tips.append("人数较多，建议提前预订包间。");
        
        if ("business".equals(purpose)) tips.append("商务宴请建议选择包间，显得更正式。");
        else if ("birthday".equals(purpose)) tips.append("生日聚会可以提前告知餐厅，部分餐厅会提供免费生日蛋糕或小礼品。");
        else if ("date".equals(purpose)) tips.append("情侣约会建议选择靠窗或安静的位置。");
        
        tips.append("用餐前可以查看大众点评等平台的优惠活动，节省开支。");
        return tips.toString();
    }

    // ==================== 路线功能 ====================
    private static final Map<String, Double[]> cityCoordinates = new HashMap<>();
    static {
        cityCoordinates.put("北京", new Double[]{116.4074, 39.9042});
        cityCoordinates.put("上海", new Double[]{121.4737, 31.2304});
        cityCoordinates.put("广州", new Double[]{113.2644, 23.1291});
        cityCoordinates.put("成都", new Double[]{104.0668, 30.5728});
        cityCoordinates.put("杭州", new Double[]{120.1551, 30.2741});
        cityCoordinates.put("西安", new Double[]{108.9480, 34.2632});
        cityCoordinates.put("长沙", new Double[]{112.9388, 28.2280});
        cityCoordinates.put("深圳", new Double[]{114.0579, 22.5431});
        cityCoordinates.put("天津", new Double[]{117.2008, 39.0842});
        cityCoordinates.put("哈尔滨", new Double[]{126.6329, 45.8038});
        cityCoordinates.put("乌鲁木齐", new Double[]{87.6168, 43.8256});
    }

    private static final Map<String, String> transportLabels = new HashMap<>();
    static {
        transportLabels.put("driving", "🚗 自驾");
        transportLabels.put("transit", "🚌 公共交通");
        transportLabels.put("walking", "🚶 步行");
        transportLabels.put("cycling", "🚲 骑行");
    }

    @GetMapping("/route/plan")
    public ApiResult<Map<String, Object>> planRoute(
            @Parameter(description = "出发地", example = "北京") @RequestParam String origin,
            @Parameter(description = "目的地", example = "上海") @RequestParam String destination,
            @Parameter(description = "出行方式：driving/transit/walking/cycling", example = "driving") 
            @RequestParam(required = false, defaultValue = "driving") String mode) {

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("origin", origin);
        result.put("destination", destination);
        result.put("mode", mode);
        result.put("modeLabel", transportLabels.getOrDefault(mode, "自驾"));

        Double[] originCoords = cityCoordinates.get(origin);
        Double[] destCoords = cityCoordinates.get(destination);

        double distance;
        String distanceStr;
        int durationMinutes;

        if (originCoords != null && destCoords != null) {
            double dx = Math.abs(originCoords[0] - destCoords[0]) * 111;
            double dy = Math.abs(originCoords[1] - destCoords[1]) * 111;
            distance = Math.sqrt(dx * dx + dy * dy);
        } else {
            distance = 50 + Math.random() * 500;
        }

        Random random = new Random();
        switch (mode) {
            case "driving":
                distanceStr = String.format("%.1f 公里", distance);
                durationMinutes = (int) (distance / 80 * 60 + random.nextDouble() * 30);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateDrivingSteps(origin, destination, (int) distance, random));
                break;
            case "transit":
                distanceStr = String.format("%.1f 公里", distance);
                durationMinutes = (int) (distance / 40 * 60 + random.nextDouble() * 60);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateTransitSteps(origin, destination, random));
                break;
            case "walking":
                distanceStr = String.format("%.1f 公里", Math.min(distance, 10));
                durationMinutes = (int) (Math.min(distance, 10) / 4 * 60 + random.nextDouble() * 20);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateWalkingSteps(origin, destination, random));
                break;
            case "cycling":
                distanceStr = String.format("%.1f 公里", Math.min(distance, 30));
                durationMinutes = (int) (Math.min(distance, 30) / 15 * 60 + random.nextDouble() * 15);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateCyclingSteps(origin, destination, random));
                break;
            default:
                result.put("description", "请选择有效的出行方式");
        }

        return ApiResult.success(result);
    }

    private String formatDuration(int minutes) {
        if (minutes < 60) return minutes + " 分钟";
        int hours = minutes / 60;
        int mins = minutes % 60;
        return mins > 0 ? hours + " 小时 " + mins + " 分钟" : hours + " 小时";
    }

    private List<Map<String, Object>> generateDrivingSteps(String origin, String destination, int distance, Random random) {
        List<Map<String, Object>> steps = new ArrayList<>();
        int stepCount = 3 + random.nextInt(3);
        String[] roads = {"京藏高速", "京沪高速", "京港澳高速", "连霍高速", "沈海高速", "长深高速", "沪昆高速", "包茂高速"};
        String[] directions = {"向东", "向南", "向西", "向北", "东南方向", "西南方向", "东北方向", "西北方向"};
        
        int currentDistance = 0;
        for (int i = 0; i < stepCount; i++) {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("direction", directions[random.nextInt(directions.length)]);
            
            int segmentDistance = (i == stepCount - 1) 
                ? distance - currentDistance 
                : (int) (distance / stepCount * (0.8 + random.nextDouble() * 0.4));
            currentDistance += segmentDistance;
            
            step.put("instruction", i == 0 
                ? String.format("从%s出发，进入%s行驶", origin, roads[random.nextInt(roads.length)])
                : i == stepCount - 1
                ? String.format("继续行驶，进入%s市区", destination)
                : String.format("沿%s继续行驶", roads[random.nextInt(roads.length)]));
            
            step.put("distance", segmentDistance + " 公里");
            step.put("duration", formatDuration((int) (segmentDistance / 100.0 * 60)));
            steps.add(step);
        }
        return steps;
    }

    private List<Map<String, Object>> generateTransitSteps(String origin, String destination, Random random) {
        List<Map<String, Object>> steps = new ArrayList<>();
        
        Map<String, Object> step1 = new LinkedHashMap<>();
        step1.put("direction", "步行");
        step1.put("instruction", String.format("从%s步行至%s火车站", origin, origin));
        step1.put("distance", (500 + random.nextInt(1500)) + " 米");
        step1.put("duration", (10 + random.nextInt(15)) + " 分钟");
        steps.add(step1);
        
        Map<String, Object> step2 = new LinkedHashMap<>();
        step2.put("direction", "火车");
        step2.put("instruction", String.format("乘坐高铁 %s-%s 次列车", 
            (char) ('G' + random.nextInt(3)) + "" + (100 + random.nextInt(900)),
            (char) ('G' + random.nextInt(3)) + "" + (100 + random.nextInt(900))));
        step2.put("distance", "约 1000 公里");
        step2.put("duration", (180 + random.nextInt(240)) + " 分钟");
        steps.add(step2);
        
        Map<String, Object> step3 = new LinkedHashMap<>();
        step3.put("direction", "地铁/公交");
        step3.put("instruction", String.format("从%s火车站乘坐地铁%s号线至目的地附近", 
            destination, random.nextInt(10) + 1));
        step3.put("distance", (5 + random.nextInt(15)) + " 公里");
        step3.put("duration", (20 + random.nextInt(30)) + " 分钟");
        steps.add(step3);
        
        return steps;
    }

    private List<Map<String, Object>> generateWalkingSteps(String origin, String destination, Random random) {
        List<Map<String, Object>> steps = new ArrayList<>();
        String[] landmarks = {"公园", "商场", "地铁站", "学校", "医院", "广场"};
        
        for (int i = 0; i < 4; i++) {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("direction", i == 0 ? "出发" : i == 3 ? "到达" : 
                new String[]{"直行", "左转", "右转", "直行", "穿过路口"}[i]);
            step.put("instruction", i == 0 
                ? String.format("从%s出发，开始步行", origin)
                : i == 3
                ? String.format("到达%s", destination)
                : String.format("经过%s继续前行", landmarks[random.nextInt(landmarks.length)]));
            step.put("distance", (200 + random.nextInt(500)) + " 米");
            step.put("duration", (5 + random.nextInt(10)) + " 分钟");
            steps.add(step);
        }
        return steps;
    }

    private List<Map<String, Object>> generateCyclingSteps(String origin, String destination, Random random) {
        List<Map<String, Object>> steps = new ArrayList<>();
        String[] paths = {"自行车道", "滨河路", "绿道", "步行街", "公园小径"};
        
        for (int i = 0; i < 4; i++) {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("direction", i == 0 ? "出发" : i == 3 ? "到达" : 
                new String[]{"直行", "左转", "右转", "沿河边骑行"}[i]);
            step.put("instruction", i == 0 
                ? String.format("从%s出发，开始骑行", origin)
                : i == 3
                ? String.format("到达%s", destination)
                : String.format("沿%s骑行", paths[random.nextInt(paths.length)]));
            step.put("distance", (800 + random.nextInt(1200)) + " 米");
            step.put("duration", (5 + random.nextInt(8)) + " 分钟");
            steps.add(step);
        }
        return steps;
    }
}