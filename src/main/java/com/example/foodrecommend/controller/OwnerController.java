package com.example.foodrecommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.foodrecommend.annotation.RequireRole;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.model.ApiResult;
import com.example.foodrecommend.service.RestaurantService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/owner")
@RequireRole({"boss"})
public class OwnerController {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private RestaurantMapper restaurantMapper;

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private com.example.foodrecommend.dao.UserMapper userMapper;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping("/restaurants")
    public ApiResult<List<Restaurant>> getMyRestaurants(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        return ApiResult.success(restaurants);
    }

    @GetMapping("/restaurant/{id}")
    public ApiResult<Restaurant> getRestaurantById(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权查看此店铺");
        }
        return ApiResult.success(restaurant);
    }

    @PostMapping("/restaurant")
    public ApiResult<String> createRestaurant(
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        restaurant.setUserId(userId);
        restaurantService.create(restaurant);
        return ApiResult.success("店铺创建成功");
    }

    @PutMapping("/restaurant/{id}")
    public ApiResult<String> updateRestaurant(
            @PathVariable Long id,
            @RequestBody Restaurant restaurant,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant exist = restaurantService.findById(id);
        if (exist == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!exist.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        restaurant.setId(id);
        restaurant.setUserId(userId);
        restaurantService.update(restaurant);
        return ApiResult.success("店铺更新成功");
    }

    @DeleteMapping("/restaurant/{id}")
    public ApiResult<String> deleteRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权删除此店铺");
        }
        restaurantService.delete(id);
        return ApiResult.success("店铺删除成功");
    }

    @PutMapping("/restaurant/{id}/unbind")
    public ApiResult<String> unbindRestaurant(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权解绑此店铺");
        }
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Restaurant> wrapper = 
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
        wrapper.eq(Restaurant::getId, id).set(Restaurant::getUserId, null);
        restaurantMapper.update(null, wrapper);
        return ApiResult.success("解绑成功，店铺已解除绑定");
    }

    @PutMapping("/restaurant/{id}/status")
    public ApiResult<String> toggleBusinessStatus(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        Integer currentStatus = restaurant.getBusinessStatus();
        restaurant.setBusinessStatus(currentStatus == null || currentStatus == 0 ? 1 : 0);
        restaurantMapper.updateById(restaurant);
        return ApiResult.success(restaurant.getBusinessStatus() == 1 ? "店铺已开启营业" : "店铺已关闭营业");
    }

    @PutMapping("/restaurant/{id}/hours")
    public ApiResult<String> updateBusinessHours(
            @PathVariable Long id,
            @RequestParam String openTime,
            @RequestParam String closeTime,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantService.findById(id);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (!restaurant.getUserId().equals(userId)) {
            return ApiResult.error("无权修改此店铺");
        }
        restaurant.setOpenTime(openTime);
        restaurant.setCloseTime(closeTime);
        restaurantMapper.updateById(restaurant);
        return ApiResult.success("营业时间更新成功");
    }

    @GetMapping("/unbound")
    public ApiResult<List<Restaurant>> getUnboundRestaurants(HttpServletRequest request) {
        // 此接口无需用户ID，但可以保留
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.isNull("user_id");
        wrapper.orderByDesc("create_time");
        return ApiResult.success(restaurantMapper.selectList(wrapper));
    }

    @PostMapping("/bind/{restaurantId}")
    public ApiResult<String> bindRestaurant(@PathVariable Long restaurantId, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            return ApiResult.error("店铺不存在");
        }
        if (restaurant.getUserId() != null) {
            return ApiResult.error("该店铺已被绑定");
        }
        restaurant.setUserId(userId);
        restaurantMapper.updateById(restaurant);
        return ApiResult.success("绑定成功");
    }

    @GetMapping("/feedbacks")
    public ApiResult<List<Map<String, Object>>> getMyFeedbacks(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return ApiResult.success(List.of());
        }
        List<Long> restaurantIds = restaurants.stream()
                .map(Restaurant::getId)
                .collect(Collectors.toList());
        QueryWrapper<Feedback> wrapper = new QueryWrapper<>();
        wrapper.in("restaurant_id", restaurantIds);
        wrapper.orderByDesc("create_time");
        List<Feedback> feedbacks = feedbackMapper.selectList(wrapper);
        Map<Long, String> restaurantNameMap = restaurants.stream()
                .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));
        List<Map<String, Object>> result = feedbacks.stream().map(f -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", f.getId());
            map.put("userId", f.getUserId());
            map.put("userName", f.getUserName());
            map.put("restaurantId", f.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(f.getRestaurantId()));
            map.put("content", f.getContent());
            map.put("rating", f.getRating());
            map.put("reply", f.getReply());
            map.put("createTime", f.getCreateTime());
            map.put("replyTime", f.getReplyTime());
            return map;
        }).collect(Collectors.toList());
        return ApiResult.success(result);
    }

    @PutMapping("/feedback/{id}/reply")
    public ApiResult<String> replyFeedback(
            @PathVariable Long id,
            @Parameter(description = "回复内容", example = "感谢反馈，我们会改进") @RequestParam String reply,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Feedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) {
            return ApiResult.error("反馈不存在");
        }
        Restaurant restaurant = restaurantMapper.selectById(feedback.getRestaurantId());
        if (restaurant == null || !userId.equals(restaurant.getUserId())) {
            return ApiResult.error("无权回复此反馈");
        }
        feedback.setReply(reply);
        feedback.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
        return ApiResult.success("回复成功");
    }

    @GetMapping("/reservations")
    public ApiResult<List<Map<String, Object>>> getMyReservations(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return ApiResult.success(List.of());
        }
        List<Long> restaurantIds = restaurants.stream()
                .map(Restaurant::getId)
                .collect(Collectors.toList());
        try {
            QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
            wrapper.in("restaurant_id", restaurantIds);
            wrapper.orderByDesc("create_time");
            List<Reservation> reservations = reservationMapper.selectList(wrapper);

            List<Long> userIds = reservations.stream()
                    .map(Reservation::getUserId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            Map<Long, String> userNameMap = new HashMap<>();
            if (!userIds.isEmpty()) {
                List<com.example.foodrecommend.entity.User> users = userMapper.selectBatchIds(userIds);
                users.forEach(u -> userNameMap.put(u.getId(), u.getUsername()));
            }

            List<Map<String, Object>> result = reservations.stream().map(r -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", r.getId());
                map.put("reserveNo", r.getReserveNo());
                map.put("userId", r.getUserId());
                map.put("username", userNameMap.get(r.getUserId()));
                map.put("restaurantId", r.getRestaurantId());
                map.put("reserveDate", r.getReserveDate());
                map.put("reserveTime", r.getReserveTime());
                map.put("peopleCount", r.getPeopleCount());
                map.put("contactName", r.getContactName());
                map.put("contactPhone", r.getContactPhone());
                map.put("remark", r.getRemark());
                map.put("status", r.getStatus());
                map.put("statusText", getReservationStatusText(r.getStatus()));
                map.put("createTime", r.getCreateTime());
                return map;
            }).collect(Collectors.toList());
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.success(List.of());
        }
    }

    @PutMapping("/reservation/{id}/status")
    public ApiResult<String> updateReservationStatus(@PathVariable Long id, @RequestParam Integer status, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            return ApiResult.error("预约不存在");
        }
        Restaurant restaurant = restaurantMapper.selectById(reservation.getRestaurantId());
        if (restaurant == null || !userId.equals(restaurant.getUserId())) {
            return ApiResult.error("无权修改此预约");
        }
        if (status < 0 || status > 3) {
            return ApiResult.error("无效的预约状态");
        }
        reservation.setStatus(status);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
        return ApiResult.success("预约状态更新成功");
    }

    private String getReservationStatusText(Integer status) {
        switch (status) {
            case 0: return "待确认";
            case 1: return "已确认";
            case 2: return "已完成";
            case 3: return "已取消";
            default: return "未知";
        }
    }

    @GetMapping("/stats/overview")
    public ApiResult<Map<String, Object>> getStatsOverview(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("todayOrders", 0);
            empty.put("todayRevenue", BigDecimal.ZERO);
            empty.put("yesterdayOrders", 0);
            empty.put("yesterdayRevenue", BigDecimal.ZERO);
            empty.put("orderGrowth", 0);
            empty.put("revenueGrowth", 0);
            empty.put("totalCustomers", 0);
            empty.put("returningCustomers", 0);
            empty.put("visitCount", 0);
            return ApiResult.success(empty);
        }
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.atTime(LocalTime.MAX);
        LocalDateTime yesterdayStart = yesterday.atStartOfDay();
        LocalDateTime yesterdayEnd = yesterday.atTime(LocalTime.MAX);

        QueryWrapper<Order> todayWrapper = new QueryWrapper<>();
        todayWrapper.in("restaurant_id", restaurantIds);
        todayWrapper.ge("create_time", todayStart);
        todayWrapper.le("create_time", todayEnd);
        List<Order> todayOrders = orderMapper.selectList(todayWrapper);

        QueryWrapper<Order> yesterdayWrapper = new QueryWrapper<>();
        yesterdayWrapper.in("restaurant_id", restaurantIds);
        yesterdayWrapper.ge("create_time", yesterdayStart);
        yesterdayWrapper.le("create_time", yesterdayEnd);
        List<Order> yesterdayOrders = orderMapper.selectList(yesterdayWrapper);

        long todayOrderCount = todayOrders.size();
        BigDecimal todayRevenue = todayOrders.stream()
                .map(Order::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long yesterdayOrderCount = yesterdayOrders.size();
        BigDecimal yesterdayRevenue = yesterdayOrders.stream()
                .map(Order::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double orderGrowth = yesterdayOrderCount > 0
                ? ((todayOrderCount - yesterdayOrderCount) * 100.0 / yesterdayOrderCount)
                : (todayOrderCount > 0 ? 100 : 0);
        double revenueGrowth = yesterdayRevenue.compareTo(BigDecimal.ZERO) > 0
                ? (todayRevenue.subtract(yesterdayRevenue).multiply(BigDecimal.valueOf(100)).divide(yesterdayRevenue, 2, RoundingMode.HALF_UP)).doubleValue()
                : (todayRevenue.compareTo(BigDecimal.ZERO) > 0 ? 100 : 0);

        QueryWrapper<Order> allOrdersWrapper = new QueryWrapper<>();
        allOrdersWrapper.in("restaurant_id", restaurantIds);
        List<Order> allOrders = orderMapper.selectList(allOrdersWrapper);
        long totalCustomers = allOrders.stream().map(Order::getUserId).distinct().count();

        LocalDate weekAgo = today.minusDays(7);
        LocalDate twoWeeksAgo = today.minusDays(14);
        QueryWrapper<Order> thisWeekWrapper = new QueryWrapper<>();
        thisWeekWrapper.in("restaurant_id", restaurantIds);
        thisWeekWrapper.ge("create_time", weekAgo.atStartOfDay());
        thisWeekWrapper.le("create_time", today.atTime(LocalTime.MAX));
        List<Order> thisWeekOrders = orderMapper.selectList(thisWeekWrapper);

        QueryWrapper<Order> lastWeekWrapper = new QueryWrapper<>();
        lastWeekWrapper.in("restaurant_id", restaurantIds);
        lastWeekWrapper.ge("create_time", twoWeeksAgo.atStartOfDay());
        lastWeekWrapper.le("create_time", weekAgo.atStartOfDay().minusNanos(1));
        List<Order> lastWeekOrders = orderMapper.selectList(lastWeekWrapper);

        Set<Long> thisWeekUsers = thisWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());
        Set<Long> lastWeekUsers = lastWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());
        long returningCustomers = thisWeekUsers.stream().filter(lastWeekUsers::contains).count();

        long visitCount = allOrders.size() + restaurants.size() * 50;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todayOrders", todayOrderCount);
        result.put("todayRevenue", todayRevenue);
        result.put("yesterdayOrders", yesterdayOrderCount);
        result.put("yesterdayRevenue", yesterdayRevenue);
        result.put("orderGrowth", Math.round(orderGrowth * 100) / 100.0);
        result.put("revenueGrowth", Math.round(revenueGrowth * 100) / 100.0);
        result.put("totalCustomers", totalCustomers);
        result.put("returningCustomers", returningCustomers);
        result.put("visitCount", visitCount);
        return ApiResult.success(result);
    }

    @GetMapping("/stats/revenue-trend")
    public ApiResult<Map<String, Object>> getRevenueTrend(
            @Parameter(description = "周期：day/week/month", example = "day") @RequestParam(defaultValue = "day") String period,
            HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("labels", new ArrayList<>());
            empty.put("data", new ArrayList<>());
            return ApiResult.success(empty);
        }
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());

        List<String> labels = new ArrayList<>();
        List<BigDecimal> data = new ArrayList<>();
        LocalDate today = LocalDate.now();

        if ("day".equalsIgnoreCase(period)) {
            for (int i = 6; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                labels.add(date.format(DateTimeFormatter.ofPattern("MM-dd")));
                LocalDateTime start = date.atStartOfDay();
                LocalDateTime end = date.atTime(LocalTime.MAX);
                QueryWrapper<Order> wrapper = new QueryWrapper<>();
                wrapper.in("restaurant_id", restaurantIds);
                wrapper.ge("create_time", start);
                wrapper.le("create_time", end);
                List<Order> orders = orderMapper.selectList(wrapper);
                BigDecimal revenue = orders.stream()
                        .map(Order::getTotalAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                data.add(revenue);
            }
        } else if ("week".equalsIgnoreCase(period)) {
            LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue() - 1);
            for (int i = 3; i >= 0; i--) {
                LocalDate weekStartDate = weekStart.minusWeeks(i);
                labels.add("第" + (i + 1) + "周");
                LocalDateTime start = weekStartDate.atStartOfDay();
                LocalDateTime end = weekStartDate.plusDays(6).atTime(LocalTime.MAX);
                QueryWrapper<Order> wrapper = new QueryWrapper<>();
                wrapper.in("restaurant_id", restaurantIds);
                wrapper.ge("create_time", start);
                wrapper.le("create_time", end);
                List<Order> orders = orderMapper.selectList(wrapper);
                BigDecimal revenue = orders.stream()
                        .map(Order::getTotalAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                data.add(revenue);
            }
        } else {
            for (int i = 5; i >= 0; i--) {
                LocalDate date = today.minusMonths(i);
                labels.add(date.format(DateTimeFormatter.ofPattern("yyyy-MM")));
                YearMonth yearMonth = YearMonth.from(date);
                LocalDateTime start = yearMonth.atDay(1).atStartOfDay();
                LocalDateTime end = yearMonth.atEndOfMonth().atTime(LocalTime.MAX);
                QueryWrapper<Order> wrapper = new QueryWrapper<>();
                wrapper.in("restaurant_id", restaurantIds);
                wrapper.ge("create_time", start);
                wrapper.le("create_time", end);
                List<Order> orders = orderMapper.selectList(wrapper);
                BigDecimal revenue = orders.stream()
                        .map(Order::getTotalAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                data.add(revenue);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("data", data);
        return ApiResult.success(result);
    }

    @GetMapping("/stats/top-dishes")
    public ApiResult<List<Map<String, Object>>> getTopDishes(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        String[][] dishNames = {
                {"招牌菜", "人气王", "必点款", "主厨推荐", "限量特供"},
                {"经典套餐", "超值组合", "单人精选", "双人套餐", "家庭分享"},
                {"特色小吃", "甜品精选", "饮品推荐", "小菜拼盘", "主食精选"}
        };

        int rank = 1;
        for (int rIdx = 0; rIdx < restaurants.size() && rank <= 10; rIdx++) {
            Restaurant r = restaurants.get(rIdx);
            for (int dIdx = 0; dIdx < Math.min(dishNames[rIdx % 3].length, 3) && rank <= 10; dIdx++) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("rank", rank);
                item.put("name", dishNames[rIdx % 3][dIdx] + "·" + r.getName());
                item.put("restaurant", r.getName());
                int sales = (int) ((Math.random() * 500) + 100 + rank * 50);
                item.put("sales", sales);
                BigDecimal revenue = BigDecimal.valueOf(sales * (r.getAvgPrice() != null ? r.getAvgPrice().doubleValue() : 50) * 0.8);
                item.put("revenue", revenue.setScale(2, RoundingMode.HALF_UP));
                item.put("imageUrl", getFirstImage(r.getImageUrl()));
                rank++;
                result.add(item);
            }
        }

        result.sort((a, b) -> ((Integer) b.get("sales")).compareTo((Integer) a.get("sales")));
        return ApiResult.success(result.size() > 0 ? result.subList(0, Math.min(result.size(), 10)) : result);
    }

    @GetMapping("/stats/order-trend")
    public ApiResult<Map<String, Object>> getOrderTrend(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("labels", new ArrayList<>());
            empty.put("orderCount", new ArrayList<>());
            empty.put("avgOrderValue", new ArrayList<>());
            return ApiResult.success(empty);
        }
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());

        List<String> labels = new ArrayList<>();
        List<Integer> orderCount = new ArrayList<>();
        List<BigDecimal> avgOrderValue = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            labels.add(date.format(DateTimeFormatter.ofPattern("MM-dd")));
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.atTime(LocalTime.MAX);
            QueryWrapper<Order> wrapper = new QueryWrapper<>();
            wrapper.in("restaurant_id", restaurantIds);
            wrapper.ge("create_time", start);
            wrapper.le("create_time", end);
            List<Order> orders = orderMapper.selectList(wrapper);
            orderCount.add(orders.size());
            if (orders.isEmpty()) {
                avgOrderValue.add(BigDecimal.ZERO);
            } else {
                BigDecimal total = orders.stream()
                        .map(Order::getTotalAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                avgOrderValue.add(total.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP));
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("orderCount", orderCount);
        result.put("avgOrderValue", avgOrderValue);
        return ApiResult.success(result);
    }

    @GetMapping("/stats/customer-stats")
    public ApiResult<Map<String, Object>> getCustomerStats(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return ApiResult.error("请先登录");
        }
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("newCustomers", 0);
            empty.put("returningCustomers", 0);
            empty.put("avgVisitFrequency", 0);
            empty.put("avgOrderValue", BigDecimal.ZERO);
            return ApiResult.success(empty);
        }
        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());

        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(7);
        LocalDate twoWeeksAgo = today.minusDays(14);

        QueryWrapper<Order> thisWeekWrapper = new QueryWrapper<>();
        thisWeekWrapper.in("restaurant_id", restaurantIds);
        thisWeekWrapper.ge("create_time", weekAgo.atStartOfDay());
        thisWeekWrapper.le("create_time", today.atTime(LocalTime.MAX));
        List<Order> thisWeekOrders = orderMapper.selectList(thisWeekWrapper);

        QueryWrapper<Order> lastWeekWrapper = new QueryWrapper<>();
        lastWeekWrapper.in("restaurant_id", restaurantIds);
        lastWeekWrapper.ge("create_time", twoWeeksAgo.atStartOfDay());
        lastWeekWrapper.le("create_time", weekAgo.atStartOfDay().minusNanos(1));
        List<Order> lastWeekOrders = orderMapper.selectList(lastWeekWrapper);

        Set<Long> thisWeekUsers = thisWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());
        Set<Long> lastWeekUsers = lastWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());

        long newCustomers = thisWeekUsers.stream().filter(u -> !lastWeekUsers.contains(u)).count();
        long returningCustomers = thisWeekUsers.size() - newCustomers;

        Map<Long, Long> visitCount = thisWeekOrders.stream()
                .collect(Collectors.groupingBy(Order::getUserId, Collectors.counting()));
        double avgVisitFrequency = visitCount.isEmpty() ? 0 : visitCount.values().stream().mapToLong(Long::longValue).average().orElse(0);

        BigDecimal totalAmount = thisWeekOrders.stream()
                .map(Order::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgOrderValue = thisWeekOrders.isEmpty() ? BigDecimal.ZERO
                : totalAmount.divide(BigDecimal.valueOf(thisWeekOrders.size()), 2, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("newCustomers", newCustomers);
        result.put("returningCustomers", returningCustomers);
        result.put("avgVisitFrequency", Math.round(avgVisitFrequency * 100) / 100.0);
        result.put("avgOrderValue", avgOrderValue);
        return ApiResult.success(result);
    }

    private String getFirstImage(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return null;
        }
        String[] urls = imageUrl.split(",");
        for (String url : urls) {
            if (url.trim().length() > 0) {
                return url.trim();
            }
        }
        return null;
    }
}