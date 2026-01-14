package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.service.SystemMonitorService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统监控控制器
 */
@RestController
@RequestMapping("/api/system/monitor")
public class SystemMonitorController {

    @Autowired
    private SystemMonitorService systemMonitorService;

    /**
     * 获取系统性能指标
     */
    @GetMapping("/metrics")
    public Result<Map<String, Object>> getSystemMetrics(HttpServletRequest request) {
        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取系统性能指标
        Map<String, Object> metrics = systemMonitorService.getSystemMetrics();
        return Result.success(metrics);
    }

    /**
     * 获取JVM内存信息
     */
    @GetMapping("/memory")
    public Result<Map<String, Object>> getMemoryInfo(HttpServletRequest request) {
        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取内存信息
        Map<String, Object> memoryInfo = systemMonitorService.getMemoryInfo();
        return Result.success(memoryInfo);
    }

    /**
     * 获取接口响应时间统计
     */
    @GetMapping("/api-stats")
    public Result<Map<String, Object>> getApiResponseStats(HttpServletRequest request) {
        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取接口统计
        Map<String, Object> apiStats = systemMonitorService.getApiResponseStats();
        return Result.success(apiStats);
    }

    /**
     * 获取异常日志统计
     */
    @GetMapping("/exception-stats")
    public Result<Map<String, Object>> getExceptionStats(
            @RequestParam(defaultValue = "7") Integer days,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取异常统计
        Map<String, Object> exceptionStats = systemMonitorService.getExceptionStats(days);
        return Result.success(exceptionStats);
    }

    /**
     * 记录接口调用（测试用）
     */
    @PostMapping("/record-api")
    public Result<String> recordApiCall(
            @RequestParam String apiPath,
            @RequestParam Long responseTime,
            @RequestParam(defaultValue = "true") Boolean success,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 记录接口调用
        systemMonitorService.recordApiCall(apiPath, responseTime, success);
        return Result.success(null, "记录成功");
    }

    /**
     * 记录异常（测试用）
     */
    @PostMapping("/record-exception")
    public Result<String> recordException(
            @RequestParam String exceptionType,
            @RequestParam String message,
            @RequestParam(required = false) String stackTrace,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 记录异常
        systemMonitorService.recordException(exceptionType, message, stackTrace);
        return Result.success(null, "记录成功");
    }

    /**
     * 模拟告警（测试用）
     */
    @PostMapping("/alert")
    public Result<String> sendAlert(
            @RequestParam String alertType,
            @RequestParam String message,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 发送告警
        systemMonitorService.sendAlert(alertType, message);
        return Result.success(null, "告警发送成功");
    }

    /**
     * 健康检查（无需认证）
     */
    @GetMapping("/health")
    public Result<String> healthCheck() {
        return Result.success("OK", "系统运行正常");
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 从请求中解析用户ID（使用mock token）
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
