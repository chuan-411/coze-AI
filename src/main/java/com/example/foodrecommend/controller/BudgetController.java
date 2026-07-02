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
@RequestMapping("/api/budget")
public class BudgetController {

    @Autowired
    private RestaurantMapper restaurantMapper;

    private static final Map<String, Double> purposeMultipliers = new HashMap<>();
    static {
        purposeMultipliers.put("daily", 1.0);
        purposeMultipliers.put("birthday", 1.3);
        purposeMultipliers.put("business", 1.8);
        purposeMultipliers.put("date", 1.5);
        purposeMultipliers.put("family", 1.2);
        purposeMultipliers.put("friends", 1.4);
    }

    @GetMapping("/calculate")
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
        if (lower.contains("海底捞") || lower.contains("全聚德") || lower.contains("四季民福")) {
            return 150;
        } else if (lower.contains("火锅")) {
            return 120;
        } else if (lower.contains("日料") || lower.contains("寿司")) {
            return 180;
        } else if (lower.contains("川菜") || lower.contains("湘")) {
            return 100;
        } else if (lower.contains("粤菜") || lower.contains("早茶")) {
            return 90;
        } else if (lower.contains("西餐")) {
            return 200;
        } else if (lower.contains("小吃")) {
            return 40;
        }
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
        
        if (avgPrice > 150) {
            tips.append("这家餐厅消费较高，建议提前查看团购优惠或会员折扣。");
        } else if (avgPrice < 50) {
            tips.append("这家餐厅性价比很高，适合日常用餐。");
        } else {
            tips.append("这家餐厅价格适中，人均消费在合理范围内。");
        }
        
        if (people >= 6) {
            tips.append("人数较多，建议提前预订包间。");
        }
        
        if ("business".equals(purpose)) {
            tips.append("商务宴请建议选择包间，显得更正式。");
        } else if ("birthday".equals(purpose)) {
            tips.append("生日聚会可以提前告知餐厅，部分餐厅会提供免费生日蛋糕或小礼品。");
        } else if ("date".equals(purpose)) {
            tips.append("情侣约会建议选择靠窗或安静的位置。");
        }
        
        tips.append("用餐前可以查看大众点评等平台的优惠活动，节省开支。");
        
        return tips.toString();
    }
}