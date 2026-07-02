package com.example.foodrecommend.controller;

import com.example.foodrecommend.model.ApiResult;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/route")
public class RouteController {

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

    @GetMapping("/plan")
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

        switch (mode) {
            case "driving":
                distanceStr = String.format("%.1f 公里", distance);
                durationMinutes = (int) (distance / 80 * 60 + Math.random() * 30);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateDrivingSteps(origin, destination, (int) distance));
                break;
            case "transit":
                distanceStr = String.format("%.1f 公里", distance);
                durationMinutes = (int) (distance / 40 * 60 + Math.random() * 60);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateTransitSteps(origin, destination));
                break;
            case "walking":
                distanceStr = String.format("%.1f 公里", Math.min(distance, 10));
                durationMinutes = (int) (Math.min(distance, 10) / 4 * 60 + Math.random() * 20);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateWalkingSteps(origin, destination));
                break;
            case "cycling":
                distanceStr = String.format("%.1f 公里", Math.min(distance, 30));
                durationMinutes = (int) (Math.min(distance, 30) / 15 * 60 + Math.random() * 15);
                result.put("distance", distanceStr);
                result.put("duration", formatDuration(durationMinutes));
                result.put("steps", generateCyclingSteps(origin, destination));
                break;
            default:
                result.put("description", "请选择有效的出行方式");
        }

        return ApiResult.success(result);
    }

    private String formatDuration(int minutes) {
        if (minutes < 60) {
            return minutes + " 分钟";
        } else {
            int hours = minutes / 60;
            int mins = minutes % 60;
            if (mins > 0) {
                return hours + " 小时 " + mins + " 分钟";
            } else {
                return hours + " 小时";
            }
        }
    }

    private List<Map<String, Object>> generateDrivingSteps(String origin, String destination, int distance) {
        List<Map<String, Object>> steps = new ArrayList<>();
        int stepCount = 3 + (int) (Math.random() * 3);
        
        String[] roads = {"京藏高速", "京沪高速", "京港澳高速", "连霍高速", "沈海高速", "长深高速", "沪昆高速", "包茂高速"};
        String[] directions = {"向东", "向南", "向西", "向北", "东南方向", "西南方向", "东北方向", "西北方向"};
        
        int currentDistance = 0;
        Random random = new Random();
        
        for (int i = 0; i < stepCount; i++) {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("direction", directions[random.nextInt(directions.length)]);
            
            int segmentDistance;
            if (i == stepCount - 1) {
                segmentDistance = distance - currentDistance;
            } else {
                segmentDistance = (int) (distance / stepCount * (0.8 + Math.random() * 0.4));
            }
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

    private List<Map<String, Object>> generateTransitSteps(String origin, String destination) {
        List<Map<String, Object>> steps = new ArrayList<>();
        Random random = new Random();
        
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

    private List<Map<String, Object>> generateWalkingSteps(String origin, String destination) {
        List<Map<String, Object>> steps = new ArrayList<>();
        String[] landmarks = {"公园", "商场", "地铁站", "学校", "医院", "广场"};
        Random random = new Random();
        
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

    private List<Map<String, Object>> generateCyclingSteps(String origin, String destination) {
        List<Map<String, Object>> steps = new ArrayList<>();
        String[] paths = {"自行车道", "滨河路", "绿道", "步行街", "公园小径"};
        Random random = new Random();
        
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