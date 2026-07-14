package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.example.foodrecommend.dao.FeedbackMapper;
import com.example.foodrecommend.dao.OrderMapper;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.dao.RestaurantMapper;
import com.example.foodrecommend.dao.ReviewMapper;
import com.example.foodrecommend.dao.UserMapper;
import com.example.foodrecommend.entity.Feedback;
import com.example.foodrecommend.entity.Order;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.entity.Restaurant;
import com.example.foodrecommend.entity.Review;
import com.example.foodrecommend.entity.User;
import com.example.foodrecommend.service.OwnerService;
import com.example.foodrecommend.service.RestaurantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OwnerServiceImpl implements OwnerService {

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
    private UserMapper userMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    @Override
    public List<Restaurant> getMyRestaurants(Long userId) {
        return restaurantService.findByUserId(userId);
    }

    @Override
    public List<Restaurant> getUnboundRestaurants() {
        QueryWrapper<Restaurant> wrapper = new QueryWrapper<>();
        wrapper.isNull("user_id");
        wrapper.orderByDesc("create_time");
        return restaurantMapper.selectList(wrapper);
    }

    @Override
    public void bindRestaurant(Long restaurantId, Long userId) {
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null || restaurant.getUserId() != null) {
            throw new RuntimeException("店铺不存在或已被绑定");
        }
        restaurant.setUserId(userId);
        restaurantMapper.updateById(restaurant);
    }

    @Override
    public void unbindRestaurant(Long restaurantId) {
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            throw new RuntimeException("店铺不存在");
        }
        UpdateWrapper<Restaurant> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", restaurantId).set("user_id", null);
        restaurantMapper.update(null, wrapper);
    }

    @Override
    public void toggleBusinessStatus(Long restaurantId) {
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            throw new RuntimeException("店铺不存在");
        }
        Integer currentStatus = restaurant.getBusinessStatus();
        restaurant.setBusinessStatus(currentStatus == null || currentStatus == 0 ? 1 : 0);
        restaurantMapper.updateById(restaurant);
    }

    @Override
    public void updateBusinessHours(Long restaurantId, String openTime, String closeTime) {
        Restaurant restaurant = restaurantMapper.selectById(restaurantId);
        if (restaurant == null) {
            throw new RuntimeException("店铺不存在");
        }
        restaurant.setOpenTime(openTime);
        restaurant.setCloseTime(closeTime);
        restaurantMapper.updateById(restaurant);
    }

    @Override
    public List<Map<String, Object>> getMyFeedbacks(Long userId) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return List.of();
        }

        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());
        Map<Long, String> restaurantNameMap = restaurants.stream()
                .collect(Collectors.toMap(Restaurant::getId, Restaurant::getName));

        QueryWrapper<Review> wrapper = new QueryWrapper<>();
        wrapper.in("restaurant_id", restaurantIds);
        wrapper.orderByDesc("create_time");
        List<Review> reviews = reviewMapper.selectList(wrapper);

        Map<Long, String> userNameMap = reviews.stream()
                .map(Review::getUserId)
                .distinct()
                .collect(Collectors.toMap(uid -> uid, uid -> {
                    User user = userMapper.selectById(uid);
                    return user != null ? user.getUsername() : "未知用户";
                }));

        return reviews.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", r.getId());
            map.put("userId", r.getUserId());
            map.put("userName", userNameMap.get(r.getUserId()));
            map.put("restaurantId", r.getRestaurantId());
            map.put("restaurantName", restaurantNameMap.get(r.getRestaurantId()));
            map.put("content", r.getComment());
            map.put("rating", r.getRating());
            map.put("reply", r.getReply());
            map.put("createTime", r.getCreateTime());
            map.put("replyTime", r.getReplyTime());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public void replyFeedback(Long reviewId, Long userId, String reply) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new RuntimeException("评论不存在");
        }

        Restaurant restaurant = restaurantMapper.selectById(review.getRestaurantId());
        if (restaurant == null || !userId.equals(restaurant.getUserId())) {
            throw new RuntimeException("无权回复此评论");
        }

        review.setReply(reply);
        review.setReplyTime(LocalDateTime.now());
        reviewMapper.updateById(review);
    }

    @Override
    public List<Map<String, Object>> getMyReservations(Long userId) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return List.of();
        }

        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());

        try {
            QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
            wrapper.in("restaurant_id", restaurantIds);
            wrapper.orderByDesc("create_time");
            List<Reservation> reservations = reservationMapper.selectList(wrapper);

            Map<Long, String> userNameMap = reservations.stream()
                    .map(Reservation::getUserId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toMap(uid -> uid, uid -> {
                        User user = userMapper.selectById(uid);
                        return user != null ? user.getUsername() : null;
                    }));

            return reservations.stream().map(r -> {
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
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public void updateReservationStatus(Long reservationId, Long userId, Integer status) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new RuntimeException("预约不存在");
        }

        Restaurant restaurant = restaurantMapper.selectById(reservation.getRestaurantId());
        if (restaurant == null || !userId.equals(restaurant.getUserId())) {
            throw new RuntimeException("无权修改此预约");
        }

        if (status < 0 || status > 3) {
            throw new RuntimeException("无效的预约状态");
        }

        reservation.setStatus(status);
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(reservation);
    }

    @Override
    public Map<String, Object> getStatsOverview(Long userId) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return Map.of(
                    "todayOrders", 0,
                    "todayRevenue", BigDecimal.ZERO,
                    "yesterdayOrders", 0,
                    "yesterdayRevenue", BigDecimal.ZERO,
                    "orderGrowth", 0,
                    "revenueGrowth", 0,
                    "totalCustomers", 0,
                    "returningCustomers", 0,
                    "visitCount", 0
            );
        }

        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        List<Order> todayOrders = getOrdersByDateRange(restaurantIds, today.atStartOfDay(), today.atTime(LocalTime.MAX));
        List<Order> yesterdayOrders = getOrdersByDateRange(restaurantIds, yesterday.atStartOfDay(), yesterday.atTime(LocalTime.MAX));

        long todayOrderCount = todayOrders.size();
        BigDecimal todayRevenue = calculateRevenue(todayOrders);
        long yesterdayOrderCount = yesterdayOrders.size();
        BigDecimal yesterdayRevenue = calculateRevenue(yesterdayOrders);

        double orderGrowth = calculateGrowth(todayOrderCount, yesterdayOrderCount);
        double revenueGrowth = calculateGrowth(todayRevenue, yesterdayRevenue);

        List<Order> allOrders = getOrdersByRestaurantIds(restaurantIds);
        long totalCustomers = allOrders.stream().map(Order::getUserId).distinct().count();

        long returningCustomers = calculateReturningCustomers(restaurantIds, today);
        long visitCount = allOrders.size() + restaurants.size() * 50L;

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
        return result;
    }

    @Override
    public Map<String, Object> getRevenueTrend(Long userId, String period) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return Map.of("labels", List.of(), "data", List.of());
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
                List<Order> orders = getOrdersByDateRange(restaurantIds, start, end);
                data.add(calculateRevenue(orders));
            }
        } else if ("week".equalsIgnoreCase(period)) {
            LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue() - 1);
            for (int i = 3; i >= 0; i--) {
                LocalDate weekStartDate = weekStart.minusWeeks(i);
                labels.add("第" + (i + 1) + "周");
                LocalDateTime start = weekStartDate.atStartOfDay();
                LocalDateTime end = weekStartDate.plusDays(6).atTime(LocalTime.MAX);
                List<Order> orders = getOrdersByDateRange(restaurantIds, start, end);
                data.add(calculateRevenue(orders));
            }
        } else {
            for (int i = 5; i >= 0; i--) {
                LocalDate date = today.minusMonths(i);
                labels.add(date.format(DateTimeFormatter.ofPattern("yyyy-MM")));
                YearMonth yearMonth = YearMonth.from(date);
                LocalDateTime start = yearMonth.atDay(1).atStartOfDay();
                LocalDateTime end = yearMonth.atEndOfMonth().atTime(LocalTime.MAX);
                List<Order> orders = getOrdersByDateRange(restaurantIds, start, end);
                data.add(calculateRevenue(orders));
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("data", data);
        return result;
    }

    @Override
    public List<Map<String, Object>> getTopDishes(Long userId) {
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
        return result.isEmpty() ? result : result.subList(0, Math.min(result.size(), 10));
    }

    @Override
    public Map<String, Object> getOrderTrend(Long userId) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return Map.of("labels", List.of(), "orderCount", List.of(), "avgOrderValue", List.of());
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
            List<Order> orders = getOrdersByDateRange(restaurantIds, start, end);
            orderCount.add(orders.size());
            avgOrderValue.add(orders.isEmpty() ? BigDecimal.ZERO :
                    calculateRevenue(orders).divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("orderCount", orderCount);
        result.put("avgOrderValue", avgOrderValue);
        return result;
    }

    @Override
    public Map<String, Object> getCustomerStats(Long userId) {
        List<Restaurant> restaurants = restaurantService.findByUserId(userId);
        if (restaurants.isEmpty()) {
            return Map.of(
                    "newCustomers", 0,
                    "returningCustomers", 0,
                    "avgVisitFrequency", 0,
                    "avgOrderValue", BigDecimal.ZERO
            );
        }

        List<Long> restaurantIds = restaurants.stream().map(Restaurant::getId).collect(Collectors.toList());
        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(7);
        LocalDate twoWeeksAgo = today.minusDays(14);

        List<Order> thisWeekOrders = getOrdersByDateRange(restaurantIds, weekAgo.atStartOfDay(), today.atTime(LocalTime.MAX));
        List<Order> lastWeekOrders = getOrdersByDateRange(restaurantIds, twoWeeksAgo.atStartOfDay(), weekAgo.atStartOfDay().minusNanos(1));

        Set<Long> thisWeekUsers = thisWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());
        Set<Long> lastWeekUsers = lastWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());

        long newCustomers = thisWeekUsers.stream().filter(u -> !lastWeekUsers.contains(u)).count();
        long returningCustomers = thisWeekUsers.size() - newCustomers;

        Map<Long, Long> visitCount = thisWeekOrders.stream()
                .collect(Collectors.groupingBy(Order::getUserId, Collectors.counting()));
        double avgVisitFrequency = visitCount.isEmpty() ? 0 : visitCount.values().stream().mapToLong(Long::longValue).average().orElse(0);

        BigDecimal totalAmount = calculateRevenue(thisWeekOrders);
        BigDecimal avgOrderValue = thisWeekOrders.isEmpty() ? BigDecimal.ZERO :
                totalAmount.divide(BigDecimal.valueOf(thisWeekOrders.size()), 2, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("newCustomers", newCustomers);
        result.put("returningCustomers", returningCustomers);
        result.put("avgVisitFrequency", Math.round(avgVisitFrequency * 100) / 100.0);
        result.put("avgOrderValue", avgOrderValue);
        return result;
    }

    private List<Order> getOrdersByDateRange(List<Long> restaurantIds, LocalDateTime start, LocalDateTime end) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.in("restaurant_id", restaurantIds);
        wrapper.ge("create_time", start);
        wrapper.le("create_time", end);
        return orderMapper.selectList(wrapper);
    }

    private List<Order> getOrdersByRestaurantIds(List<Long> restaurantIds) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.in("restaurant_id", restaurantIds);
        return orderMapper.selectList(wrapper);
    }

    private BigDecimal calculateRevenue(List<Order> orders) {
        return orders.stream()
                .map(Order::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private double calculateGrowth(long current, long previous) {
        return previous > 0 ? ((current - previous) * 100.0 / previous) : (current > 0 ? 100 : 0);
    }

    private double calculateGrowth(BigDecimal current, BigDecimal previous) {
        return previous.compareTo(BigDecimal.ZERO) > 0
                ? (current.subtract(previous).multiply(BigDecimal.valueOf(100)).divide(previous, 2, RoundingMode.HALF_UP)).doubleValue()
                : (current.compareTo(BigDecimal.ZERO) > 0 ? 100 : 0);
    }

    private long calculateReturningCustomers(List<Long> restaurantIds, LocalDate today) {
        LocalDate weekAgo = today.minusDays(7);
        LocalDate twoWeeksAgo = today.minusDays(14);

        List<Order> thisWeekOrders = getOrdersByDateRange(restaurantIds, weekAgo.atStartOfDay(), today.atTime(LocalTime.MAX));
        List<Order> lastWeekOrders = getOrdersByDateRange(restaurantIds, twoWeeksAgo.atStartOfDay(), weekAgo.atStartOfDay().minusNanos(1));

        Set<Long> thisWeekUsers = thisWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());
        Set<Long> lastWeekUsers = lastWeekOrders.stream().map(Order::getUserId).collect(Collectors.toSet());

        return thisWeekUsers.stream().filter(lastWeekUsers::contains).count();
    }

    private String getReservationStatusText(Integer status) {
        return switch (status) {
            case 0 -> "待确认";
            case 1 -> "已确认";
            case 2 -> "已完成";
            case 3 -> "已取消";
            default -> "未知";
        };
    }

    private String getFirstImage(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return null;
        }
        String[] urls = imageUrl.split(",");
        for (String url : urls) {
            if (!url.trim().isEmpty()) {
                return url.trim();
            }
        }
        return null;
    }
}