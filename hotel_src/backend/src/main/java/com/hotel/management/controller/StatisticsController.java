package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.service.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/**
 * 数据统计控制器
 */
@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    /**
     * 获取收入统计
     */
    @GetMapping("/income")
    public Result<Map<String, Object>> getIncomeStatistics(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> stats = statisticsService.getIncomeStatistics(startDate, endDate, propertyId);
        return Result.success(stats);
    }

    /**
     * 获取入住率统计
     */
    @GetMapping("/occupancy")
    public Result<Map<String, Object>> getOccupancyRate(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> stats = statisticsService.getOccupancyRate(startDate, endDate, propertyId);
        return Result.success(stats);
    }

    /**
     * 获取订单量统计
     */
    @GetMapping("/orders")
    public Result<Map<String, Object>> getOrderStatistics(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> stats = statisticsService.getOrderStatistics(startDate, endDate, propertyId);
        return Result.success(stats);
    }

    /**
     * 获取综合KPI数据
     */
    @GetMapping("/kpi")
    public Result<Map<String, Object>> getKPIData(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> kpi = statisticsService.getKPIData(startDate, endDate);
        return Result.success(kpi);
    }

    /**
     * 生成多维度报表
     */
    @GetMapping("/report")
    public Result<Map<String, Object>> generateReport(
            @RequestParam String dimension,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 验证维度参数
        if (!dimension.matches("^(time|property|user)$")) {
            return Result.error("维度参数错误，支持：time、property、user");
        }

        Map<String, Object> report = statisticsService.generateReport(dimension, startDate, endDate);
        return Result.success(report);
    }

    /**
     * 获取房源评分统计
     */
    @GetMapping("/property-rating")
    public Result<Map<String, Object>> getPropertyRatingStatistics(
            @RequestParam Long propertyId) {
        
        Map<String, Object> stats = statisticsService.getPropertyRatingStatistics(propertyId);
        return Result.success(stats);
    }

    /**
     * 获取订单取消率统计
     */
    @GetMapping("/cancellation-rate")
    public Result<Map<String, Object>> getCancellationRate(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> stats = statisticsService.getCancellationRate(startDate, endDate, propertyId);
        return Result.success(stats);
    }

    /**
     * 获取入住量趋势数据
     */
    @GetMapping("/occupancy-trend")
    public Result<Map<String, Object>> getOccupancyTrend(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(defaultValue = "month") String granularity,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> trend = statisticsService.getOccupancyTrend(startDate, endDate, granularity, propertyId);
        return Result.success(trend);
    }

    /**
     * 获取好评率统计
     */
    @GetMapping("/positive-rating-rate")
    public Result<Map<String, Object>> getPositiveRatingRate(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Long propertyId,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Map<String, Object> stats = statisticsService.getPositiveRatingRate(startDate, endDate, propertyId);
        return Result.success(stats);
    }

    /**
     * 从请求中获取用户ID（解析mock token）
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        // 从Authorization头获取token
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        
        // 提取token
        String token = authorizationHeader.substring(7); // 去除"Bearer "前缀
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return null;
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            return Long.parseLong(userIdStr);
        } catch (NumberFormatException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
