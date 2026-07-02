package com.example.foodrecommend.controller;

import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@RestController
@RequestMapping("/api/avoid-pit")
public class AvoidPitController {

    @Autowired
    private RestaurantMapper restaurantMapper;

    private final Random random = new Random();

    @GetMapping("/list")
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
        
        for (Restaurant r : cityRestaurants) {
            if (random.nextDouble() > 0.7) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", r.getName());
                item.put("score", r.getRating());
                item.put("price", r.getAvgPrice());
                item.put("location", r.getAddress());
                
                String reason = getRandomReason(type);
                item.put("reason", reason);
                
                String warning = getRandomWarning(reason);
                item.put("warning", warning);
                
                result.add(item);
            }
        }
        
        if (result.isEmpty() && random.nextDouble() > 0.5) {
            for (int i = 0; i < random.nextInt(3) + 1; i++) {
                Map<String, Object> item = new HashMap<>();
                String fakeName = getFakeRestaurantName(city);
                item.put("name", fakeName);
                item.put("score", 2.5 + random.nextDouble() * 1.0);
                item.put("price", 80 + random.nextInt(100));
                item.put("location", city + "市中心繁华地段");
                
                String reason = getRandomReason(type);
                item.put("reason", reason);
                
                String warning = getRandomWarning(reason);
                item.put("warning", warning);
                
                result.add(item);
            }
        }
        
        return ApiResult.success(result);
    }

    private String getRandomReason(String type) {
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
            switch (type) {
                case "price":
                    return "价格虚高，菜品分量严重不足";
                case "food":
                    return "菜品味道极差，食材不新鲜";
                case "service":
                    return "服务态度恶劣，服务员爱答不理";
                case "hygiene":
                    return "卫生条件差，厨房脏乱";
                case "queue":
                    return "排队时间过长，性价比太低";
                case "fake":
                    return "名不符实，网上好评都是刷出来的";
                default:
                    return reasons[random.nextInt(reasons.length)];
            }
        }
        
        return reasons[random.nextInt(reasons.length)];
    }

    private String getRandomWarning(String reason) {
        if (reason.contains("价格")) {
            return "建议提前查看菜单价格，避免被宰";
        } else if (reason.contains("味道")) {
            return "建议先看评价再决定是否用餐";
        } else if (reason.contains("服务")) {
            return "对服务有要求的慎选";
        } else if (reason.contains("卫生")) {
            return "肠胃敏感者慎入";
        } else if (reason.contains("排队")) {
            return "建议错峰用餐或提前取号";
        } else if (reason.contains("名不符实")) {
            return "网红店噱头大，实际体验差";
        } else {
            return "综合评价较差，建议谨慎选择";
        }
    }

    private String getFakeRestaurantName(String city) {
        String[] prefixes = {city + "味道", city + "人家", city + "餐厅", city + "小厨", city + "私房菜", city + "酒楼"};
        String[] suffixes = {"总店", "旗舰店", "精选店", "精品店", "旗舰店", "至尊店"};
        return prefixes[random.nextInt(prefixes.length)] + suffixes[random.nextInt(suffixes.length)];
    }
}
