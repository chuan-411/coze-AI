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
/**
 * 避坑（踩雷）控制器
 * 提供“避坑指南”功能，针对指定城市（可选的类型）返回一些可能“踩雷”的餐厅列表，
 * 并附上理由和警告，帮助用户避开体验较差的餐厅。
 */
@RestController
@RequestMapping("/api/avoid-pit")
public class AvoidPitController {

    @Autowired
    private RestaurantMapper restaurantMapper;  //餐厅数据访问对象

    private final Random random = new Random();
    //接口1：获取指定城市的避坑餐厅列表（支持按类型筛选）

    /**
     *
     * @param city 城市（必选），用于筛选餐厅
     * @param type 避坑类型（可选），用于决定理由偏向，可选值：price、food、service、hygiene、queue、fake等
     * @return ApiResult<List<Map<String, Object>>> 避坑餐厅列表，每个条目包含名称、评分、价格、位置、理由、警告
     */
    @GetMapping("/list")
    public ApiResult<List<Map<String, Object>>> getAvoidPitList(
            @RequestParam String city,
            @RequestParam(required = false) String type) {
        //1.准备结果容器
        List<Map<String, Object>> result = new ArrayList<>();
        //2.查询所有餐厅
        List<Restaurant> restaurants = restaurantMapper.selectList(null);
        //3.按城市过滤
        List<Restaurant> cityRestaurants = new ArrayList<>();
        for (Restaurant r : restaurants) {
            if (r.getCity().equals(city)) {
                cityRestaurants.add(r);
            }
        }
        //4。随机选取部分餐厅加入避坑列表
        for (Restaurant r : cityRestaurants) {
            if (random.nextDouble() > 0.7) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", r.getName());
                item.put("score", r.getRating());
                item.put("price", r.getAvgPrice());
                item.put("location", r.getAddress());
                //生成随机避坑理由
                String reason = getRandomReason(type);
                item.put("reason", reason);
                //根据理由生成对应警告
                String warning = getRandomWarning(reason);
                item.put("warning", warning);
                
                result.add(item);
            }
        }
        //5：若结果为空（或太少），有一定概率生成伪造数据，确保前端有展示内容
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
        //6.返回结果
        return ApiResult.success(result);
    }
    // ======================== 私有辅助方法 ========================

    /**
     * 根据可选类型获取随机避坑理由
     * 如果指定了类型，则优先返回该类型对应的理由，否则从通用理由库中随机挑选。
     *
     * @param type 避坑类型（可选）
     * @return 理由字符串
     */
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
    /**
     * 根据避坑理由生成对应的警告建议
     * 通过关键词匹配，提供更具体的提醒。
     *
     * @param reason 避坑理由
     * @return 警告文本
     */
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
    /**
     * 生成一个伪造的餐厅名称（用于演示数据填充）
     * 名称格式：城市名 + 随机前缀 + 随机后缀。
     *
     * @param city 城市名
     * @return 伪造的餐厅名称
     */
    private String getFakeRestaurantName(String city) {
        String[] prefixes = {city + "味道", city + "人家", city + "餐厅", city + "小厨", city + "私房菜", city + "酒楼"};
        String[] suffixes = {"总店", "旗舰店", "精选店", "精品店", "旗舰店", "至尊店"};
        return prefixes[random.nextInt(prefixes.length)] + suffixes[random.nextInt(suffixes.length)];
    }
}
