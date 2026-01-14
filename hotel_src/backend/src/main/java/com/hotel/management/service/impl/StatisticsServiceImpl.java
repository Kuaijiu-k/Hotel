package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.Review;
import com.hotel.management.mapper.OrderMapper;
import com.hotel.management.mapper.PropertyMapper;
import com.hotel.management.mapper.ReviewMapper;
import com.hotel.management.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据统计服务实现类
 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private PropertyMapper propertyMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    @Override
    public Map<String, Object> getIncomeStatistics(LocalDate startDate, LocalDate endDate, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 构建查询条件
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("created_at", startDate.atStartOfDay())
             .le("created_at", endDate.atTime(23, 59, 59))
             .in("status", Arrays.asList(1, 2, 4)); // 已支付、已确认、已完成

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        // 查询订单列表
        List<Order> orders = orderMapper.selectList(query);

        // 计算总收入
        BigDecimal totalIncome = orders.stream()
            .map(Order::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 计算平均订单金额
        BigDecimal averageOrderAmount = orders.isEmpty() ? BigDecimal.ZERO :
            totalIncome.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);

        // 按日期统计收入
        Map<LocalDate, BigDecimal> dailyIncome = orders.stream()
            .collect(Collectors.groupingBy(
                order -> order.getCreatedAt().toLocalDate(),
                Collectors.reducing(BigDecimal.ZERO, Order::getTotalAmount, BigDecimal::add)
            ));

        result.put("totalIncome", totalIncome);
        result.put("orderCount", orders.size());
        result.put("averageOrderAmount", averageOrderAmount);
        result.put("dailyIncome", dailyIncome);

        return result;
    }

    @Override
    public Map<String, Object> getOccupancyRate(LocalDate startDate, LocalDate endDate, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 计算总天数
        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        // 构建查询条件
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("check_in_date", startDate)
             .le("check_out_date", endDate)
             .in("status", Arrays.asList(1, 2, 4)); // 已支付、已确认、已完成

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        List<Order> orders = orderMapper.selectList(query);

        // 计算已入住天数
        long occupiedDays = orders.stream()
            .mapToLong(order -> ChronoUnit.DAYS.between(
                order.getCheckInDate().isAfter(startDate) ? order.getCheckInDate() : startDate,
                order.getCheckOutDate().isBefore(endDate) ? order.getCheckOutDate() : endDate
            ))
            .sum();

        // 获取房源数量
        long propertyCount = 1;
        if (propertyId == null) {
            propertyCount = propertyMapper.selectCount(null);
        }

        // 计算入住率
        long totalAvailableDays = totalDays * propertyCount;
        double occupancyRate = totalAvailableDays > 0 ?
            (double) occupiedDays / totalAvailableDays * 100 : 0;

        result.put("totalDays", totalDays);
        result.put("occupiedDays", occupiedDays);
        result.put("occupancyRate", Math.round(occupancyRate * 100) / 100.0);
        result.put("propertyCount", propertyCount);

        return result;
    }

    @Override
    public Map<String, Object> getOrderStatistics(LocalDate startDate, LocalDate endDate, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 构建查询条件
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("created_at", startDate.atStartOfDay())
             .le("created_at", endDate.atTime(23, 59, 59));

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        List<Order> orders = orderMapper.selectList(query);

        // 按状态统计
        Map<Integer, Long> statusCount = orders.stream()
            .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));

        // 按日期统计订单量
        Map<LocalDate, Long> dailyOrders = orders.stream()
            .collect(Collectors.groupingBy(
                order -> order.getCreatedAt().toLocalDate(),
                Collectors.counting()
            ));

        result.put("totalOrders", orders.size());
        result.put("pendingOrders", statusCount.getOrDefault(0, 0L));
        result.put("paidOrders", statusCount.getOrDefault(1, 0L));
        result.put("confirmedOrders", statusCount.getOrDefault(2, 0L));
        result.put("cancelledOrders", statusCount.getOrDefault(3, 0L));
        result.put("completedOrders", statusCount.getOrDefault(4, 0L));
        result.put("refundedOrders", statusCount.getOrDefault(5, 0L));
        result.put("dailyOrders", dailyOrders);

        return result;
    }

    @Override
    public Map<String, Object> getKPIData(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();

        // 收入KPI
        Map<String, Object> incomeStats = getIncomeStatistics(startDate, endDate, null);
        result.put("totalRevenue", incomeStats.get("totalIncome"));
        result.put("averageOrderValue", incomeStats.get("averageOrderAmount"));

        // 订单KPI
        Map<String, Object> orderStats = getOrderStatistics(startDate, endDate, null);
        result.put("totalOrders", orderStats.get("totalOrders"));
        result.put("completedOrders", orderStats.get("completedOrders"));

        // 入住率KPI
        Map<String, Object> occupancyStats = getOccupancyRate(startDate, endDate, null);
        result.put("occupancyRate", occupancyStats.get("occupancyRate"));

        // 房源数量
        long propertyCount = propertyMapper.selectCount(null);
        result.put("totalProperties", propertyCount);

        // 活跃房源数量（有订单的房源）
        QueryWrapper<Order> activeQuery = new QueryWrapper<>();
        activeQuery.ge("created_at", startDate.atStartOfDay())
                   .le("created_at", endDate.atTime(23, 59, 59))
                   .select("DISTINCT property_id");
        long activeProperties = orderMapper.selectCount(activeQuery);
        result.put("activeProperties", activeProperties);

        return result;
    }

    @Override
    public Map<String, Object> generateReport(String dimension, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();

        switch (dimension.toLowerCase()) {
            case "time":
                result = generateTimeReport(startDate, endDate);
                break;
            case "property":
                result = generatePropertyReport(startDate, endDate);
                break;
            case "user":
                result = generateUserReport(startDate, endDate);
                break;
            default:
                result.put("error", "不支持的维度类型");
        }

        return result;
    }

    @Override
    public Map<String, Object> getPropertyRatingStatistics(Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 查询该房源的所有评论
        QueryWrapper<Review> query = new QueryWrapper<>();
        query.eq("property_id", propertyId)
             .eq("status", 1); // 只统计正常状态的评论

        List<Review> reviews = reviewMapper.selectList(query);

        if (reviews.isEmpty()) {
            result.put("averageRating", 0.0);
            result.put("totalReviews", 0);
            result.put("ratingDistribution", new HashMap<>());
            return result;
        }

        // 计算平均评分
        double averageRating = reviews.stream()
            .mapToInt(Review::getRating)
            .average()
            .orElse(0.0);

        // 评分分布统计
        Map<Integer, Long> ratingDistribution = reviews.stream()
            .collect(Collectors.groupingBy(Review::getRating, Collectors.counting()));

        result.put("averageRating", Math.round(averageRating * 100) / 100.0);
        result.put("totalReviews", reviews.size());
        result.put("ratingDistribution", ratingDistribution);

        return result;
    }

    /**
     * 生成时间维度报表
     */
    private Map<String, Object> generateTimeReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();

        // 按日期统计
        List<Map<String, Object>> dailyData = new ArrayList<>();
        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", currentDate);

            // 当日收入
            Map<String, Object> incomeStats = getIncomeStatistics(currentDate, currentDate, null);
            dayData.put("income", incomeStats.get("totalIncome"));
            dayData.put("orderCount", incomeStats.get("orderCount"));

            dailyData.add(dayData);
            currentDate = currentDate.plusDays(1);
        }

        result.put("dimension", "time");
        result.put("data", dailyData);

        return result;
    }

    /**
     * 生成房源维度报表
     */
    private Map<String, Object> generatePropertyReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();

        // 查询所有房源
        List<Property> properties = propertyMapper.selectList(null);

        List<Map<String, Object>> propertyData = new ArrayList<>();
        for (Property property : properties) {
            Map<String, Object> data = new HashMap<>();
            data.put("propertyId", property.getId());
            data.put("propertyName", property.getName());

            // 房源收入统计
            Map<String, Object> incomeStats = getIncomeStatistics(startDate, endDate, property.getId());
            data.put("income", incomeStats.get("totalIncome"));
            data.put("orderCount", incomeStats.get("orderCount"));

            // 房源入住率
            Map<String, Object> occupancyStats = getOccupancyRate(startDate, endDate, property.getId());
            data.put("occupancyRate", occupancyStats.get("occupancyRate"));

            // 房源评分
            Map<String, Object> ratingStats = getPropertyRatingStatistics(property.getId());
            data.put("averageRating", ratingStats.get("averageRating"));

            propertyData.add(data);
        }

        result.put("dimension", "property");
        result.put("data", propertyData);

        return result;
    }

    /**
     * 生成用户维度报表
     */
    private Map<String, Object> generateUserReport(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();

        // 查询时间范围内的所有订单
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("created_at", startDate.atStartOfDay())
             .le("created_at", endDate.atTime(23, 59, 59));

        List<Order> orders = orderMapper.selectList(query);

        // 按用户分组统计
        Map<Long, List<Order>> userOrders = orders.stream()
            .collect(Collectors.groupingBy(Order::getUserId));

        List<Map<String, Object>> userData = new ArrayList<>();
        for (Map.Entry<Long, List<Order>> entry : userOrders.entrySet()) {
            Map<String, Object> data = new HashMap<>();
            data.put("userId", entry.getKey());
            data.put("orderCount", entry.getValue().size());

            // 用户总消费
            BigDecimal totalSpent = entry.getValue().stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            data.put("totalSpent", totalSpent);

            userData.add(data);
        }

        // 按消费金额降序排序
        userData.sort((a, b) -> ((BigDecimal) b.get("totalSpent"))
            .compareTo((BigDecimal) a.get("totalSpent")));

        result.put("dimension", "user");
        result.put("data", userData);

        return result;
    }

    @Override
    public Map<String, Object> getCancellationRate(LocalDate startDate, LocalDate endDate, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 构建查询条件
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("created_at", startDate.atStartOfDay())
             .le("created_at", endDate.atTime(23, 59, 59));

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        List<Order> orders = orderMapper.selectList(query);

        // 统计取消订单数量（status=3）
        long cancelledCount = orders.stream()
            .filter(order -> order.getStatus() == 3)
            .count();

        // 计算取消率
        double cancellationRate = orders.isEmpty() ? 0 :
            (double) cancelledCount / orders.size() * 100;

        result.put("totalOrders", orders.size());
        result.put("cancelledOrders", cancelledCount);
        result.put("cancellationRate", Math.round(cancellationRate * 100) / 100.0);

        return result;
    }

    @Override
    public Map<String, Object> getOccupancyTrend(LocalDate startDate, LocalDate endDate, String granularity, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 构建查询条件
        QueryWrapper<Order> query = new QueryWrapper<>();
        query.ge("check_in_date", startDate)
             .le("check_out_date", endDate)
             .in("status", Arrays.asList(1, 2, 4));

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        List<Order> orders = orderMapper.selectList(query);

        // 根据粒度生成趋势数据
        List<Map<String, Object>> trendData = new ArrayList<>();
        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            LocalDate nextDate;
            if ("month".equalsIgnoreCase(granularity)) {
                nextDate = currentDate.plusMonths(1);
            } else if ("year".equalsIgnoreCase(granularity)) {
                nextDate = currentDate.plusYears(1);
            } else {
                nextDate = currentDate.plusDays(1);
            }

            final LocalDate periodStart = currentDate;
            final LocalDate periodEnd = nextDate.minusDays(1);

            // 统计该时间段订单数
            long orderCount = orders.stream()
                .filter(order -> !order.getCheckInDate().isAfter(periodEnd) &&
                               !order.getCheckOutDate().isBefore(periodStart))
                .count();

            Map<String, Object> point = new HashMap<>();
            point.put("date", periodStart.toString());
            point.put("count", orderCount);
            trendData.add(point);

            currentDate = nextDate;
        }

        result.put("granularity", granularity);
        result.put("trendData", trendData);

        return result;
    }

    @Override
    public Map<String, Object> getPositiveRatingRate(LocalDate startDate, LocalDate endDate, Long propertyId) {
        Map<String, Object> result = new HashMap<>();

        // 构建查询条件
        QueryWrapper<Review> query = new QueryWrapper<>();
        query.ge("created_at", startDate.atStartOfDay())
             .le("created_at", endDate.atTime(23, 59, 59))
             .eq("status", 1); // 已发布

        if (propertyId != null) {
            query.eq("property_id", propertyId);
        }

        List<Review> reviews = reviewMapper.selectList(query);

        if (reviews.isEmpty()) {
            result.put("totalReviews", 0);
            result.put("positiveReviews", 0);
            result.put("positiveRatingRate", 0.0);
            result.put("averageRating", 0.0);
            return result;
        }

        // 统计好评（综合评分>=8）
        long positiveCount = reviews.stream()
            .filter(review -> review.getOverallRating() != null &&
                            review.getOverallRating().compareTo(BigDecimal.valueOf(8)) >= 0)
            .count();

        // 计算平均评分
        BigDecimal avgRating = reviews.stream()
            .filter(review -> review.getOverallRating() != null)
            .map(Review::getOverallRating)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);

        // 计算好评率
        double positiveRate = (double) positiveCount / reviews.size() * 100;

        result.put("totalReviews", reviews.size());
        result.put("positiveReviews", positiveCount);
        result.put("positiveRatingRate", Math.round(positiveRate * 100) / 100.0);
        result.put("averageRating", avgRating.doubleValue());

        return result;
    }
}
