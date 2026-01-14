package com.hotel.management.service;

import java.util.Map;

/**
 * 系统监控服务接口
 */
public interface SystemMonitorService {

    /**
     * 获取系统性能指标
     */
    Map<String, Object> getSystemMetrics();

    /**
     * 获取JVM内存信息
     */
    Map<String, Object> getMemoryInfo();

    /**
     * 获取接口响应时间统计
     */
    Map<String, Object> getApiResponseStats();

    /**
     * 获取异常日志统计
     */
    Map<String, Object> getExceptionStats(Integer days);

    /**
     * 记录接口调用
     */
    void recordApiCall(String apiPath, long responseTime, boolean success);

    /**
     * 记录异常
     */
    void recordException(String exceptionType, String message, String stackTrace);

    /**
     * 模拟告警
     */
    void sendAlert(String alertType, String message);
}
