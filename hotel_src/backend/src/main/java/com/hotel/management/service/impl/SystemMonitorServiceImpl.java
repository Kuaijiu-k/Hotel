package com.hotel.management.service.impl;

import com.hotel.management.service.SystemMonitorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 系统监控服务实现类
 */
@Service
public class SystemMonitorServiceImpl implements SystemMonitorService {

    private static final Logger logger = LoggerFactory.getLogger(SystemMonitorServiceImpl.class);

    // 存储接口调用记录（内存模拟）
    private final Map<String, List<ApiCallRecord>> apiCallRecords = new ConcurrentHashMap<>();

    // 存储异常记录（内存模拟）
    private final List<ExceptionRecord> exceptionRecords = Collections.synchronizedList(new ArrayList<>());

    /**
     * 获取系统性能指标
     */
    @Override
    public Map<String, Object> getSystemMetrics() {
        Map<String, Object> metrics = new HashMap<>();

        // 获取运行时信息
        Runtime runtime = Runtime.getRuntime();

        // CPU核心数
        metrics.put("availableProcessors", runtime.availableProcessors());

        // 内存信息（MB）
        long totalMemory = runtime.totalMemory() / 1024 / 1024;
        long freeMemory = runtime.freeMemory() / 1024 / 1024;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        long usedMemory = totalMemory - freeMemory;

        metrics.put("totalMemoryMB", totalMemory);
        metrics.put("freeMemoryMB", freeMemory);
        metrics.put("usedMemoryMB", usedMemory);
        metrics.put("maxMemoryMB", maxMemory);

        // JVM运行时间
        long uptime = ManagementFactory.getRuntimeMXBean().getUptime();
        metrics.put("uptimeSeconds", uptime / 1000);

        // 线程数
        metrics.put("threadCount", Thread.activeCount());

        // 系统负载（如果可用）
        double systemLoadAverage = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        metrics.put("systemLoadAverage", systemLoadAverage);

        // 时间戳
        metrics.put("timestamp", LocalDateTime.now());

        return metrics;
    }

    /**
     * 获取JVM内存信息
     */
    @Override
    public Map<String, Object> getMemoryInfo() {
        Map<String, Object> memoryInfo = new HashMap<>();

        // 获取内存管理Bean
        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();

        // 堆内存使用情况
        MemoryUsage heapMemoryUsage = memoryMXBean.getHeapMemoryUsage();
        Map<String, Object> heapInfo = new HashMap<>();
        heapInfo.put("initMB", heapMemoryUsage.getInit() / 1024 / 1024);
        heapInfo.put("usedMB", heapMemoryUsage.getUsed() / 1024 / 1024);
        heapInfo.put("committedMB", heapMemoryUsage.getCommitted() / 1024 / 1024);
        heapInfo.put("maxMB", heapMemoryUsage.getMax() / 1024 / 1024);
        heapInfo.put("usagePercent", Math.round((double) heapMemoryUsage.getUsed() / heapMemoryUsage.getMax() * 10000) / 100.0);
        memoryInfo.put("heap", heapInfo);

        // 非堆内存使用情况
        MemoryUsage nonHeapMemoryUsage = memoryMXBean.getNonHeapMemoryUsage();
        Map<String, Object> nonHeapInfo = new HashMap<>();
        nonHeapInfo.put("initMB", nonHeapMemoryUsage.getInit() / 1024 / 1024);
        nonHeapInfo.put("usedMB", nonHeapMemoryUsage.getUsed() / 1024 / 1024);
        nonHeapInfo.put("committedMB", nonHeapMemoryUsage.getCommitted() / 1024 / 1024);
        nonHeapInfo.put("maxMB", nonHeapMemoryUsage.getMax() / 1024 / 1024);
        memoryInfo.put("nonHeap", nonHeapInfo);

        // 待回收对象数量
        memoryInfo.put("pendingFinalizationCount", memoryMXBean.getObjectPendingFinalizationCount());

        return memoryInfo;
    }

    /**
     * 获取接口响应时间统计
     */
    @Override
    public Map<String, Object> getApiResponseStats() {
        Map<String, Object> stats = new HashMap<>();

        // 统计总调用次数
        int totalCalls = apiCallRecords.values().stream()
                .mapToInt(List::size)
                .sum();
        stats.put("totalCalls", totalCalls);

        // 统计成功和失败次数
        long successCount = apiCallRecords.values().stream()
                .flatMap(List::stream)
                .filter(record -> record.success)
                .count();
        long failureCount = totalCalls - successCount;
        stats.put("successCount", successCount);
        stats.put("failureCount", failureCount);

        // 按接口路径统计
        List<Map<String, Object>> apiStats = new ArrayList<>();
        for (Map.Entry<String, List<ApiCallRecord>> entry : apiCallRecords.entrySet()) {
            String apiPath = entry.getKey();
            List<ApiCallRecord> records = entry.getValue();

            if (records.isEmpty()) continue;

            Map<String, Object> apiStat = new HashMap<>();
            apiStat.put("apiPath", apiPath);
            apiStat.put("callCount", records.size());

            // 计算平均响应时间
            double avgResponseTime = records.stream()
                    .mapToLong(r -> r.responseTime)
                    .average()
                    .orElse(0.0);
            apiStat.put("avgResponseTimeMs", Math.round(avgResponseTime * 100) / 100.0);

            // 计算最大响应时间
            long maxResponseTime = records.stream()
                    .mapToLong(r -> r.responseTime)
                    .max()
                    .orElse(0L);
            apiStat.put("maxResponseTimeMs", maxResponseTime);

            // 计算最小响应时间
            long minResponseTime = records.stream()
                    .mapToLong(r -> r.responseTime)
                    .min()
                    .orElse(0L);
            apiStat.put("minResponseTimeMs", minResponseTime);

            // 成功率
            long apiSuccessCount = records.stream().filter(r -> r.success).count();
            double successRate = (double) apiSuccessCount / records.size() * 100;
            apiStat.put("successRate", Math.round(successRate * 100) / 100.0);

            apiStats.add(apiStat);
        }

        // 按调用次数排序
        apiStats.sort((a, b) -> Integer.compare((Integer) b.get("callCount"), (Integer) a.get("callCount")));
        stats.put("apiStats", apiStats);

        return stats;
    }

    /**
     * 获取异常日志统计
     */
    @Override
    public Map<String, Object> getExceptionStats(Integer days) {
        Map<String, Object> stats = new HashMap<>();

        // 计算时间范围
        LocalDateTime startTime = LocalDateTime.now().minusDays(days == null ? 7 : days);

        // 过滤指定时间范围内的异常
        List<ExceptionRecord> filteredExceptions = exceptionRecords.stream()
                .filter(record -> record.timestamp.isAfter(startTime))
                .collect(Collectors.toList());

        // 总异常数
        stats.put("totalExceptions", filteredExceptions.size());

        // 按异常类型统计
        Map<String, Long> exceptionTypeCount = filteredExceptions.stream()
                .collect(Collectors.groupingBy(
                        record -> record.exceptionType,
                        Collectors.counting()
                ));
        stats.put("exceptionTypeCount", exceptionTypeCount);

        // 最近10条异常
        List<Map<String, Object>> recentExceptions = filteredExceptions.stream()
                .sorted((a, b) -> b.timestamp.compareTo(a.timestamp))
                .limit(10)
                .map(record -> {
                    Map<String, Object> ex = new HashMap<>();
                    ex.put("exceptionType", record.exceptionType);
                    ex.put("message", record.message);
                    ex.put("timestamp", record.timestamp);
                    return ex;
                })
                .collect(Collectors.toList());
        stats.put("recentExceptions", recentExceptions);

        // 按日期统计异常数量
        Map<String, Long> dailyExceptions = filteredExceptions.stream()
                .collect(Collectors.groupingBy(
                        record -> record.timestamp.toLocalDate().toString(),
                        Collectors.counting()
                ));
        stats.put("dailyExceptions", dailyExceptions);

        return stats;
    }

    /**
     * 记录接口调用
     */
    @Override
    public void recordApiCall(String apiPath, long responseTime, boolean success) {
        ApiCallRecord record = new ApiCallRecord(apiPath, responseTime, success, LocalDateTime.now());
        
        // 获取或创建该接口的记录列表
        apiCallRecords.computeIfAbsent(apiPath, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(record);

        // 限制每个接口最多保留1000条记录
        List<ApiCallRecord> records = apiCallRecords.get(apiPath);
        if (records.size() > 1000) {
            records.remove(0);
        }
    }

    /**
     * 记录异常
     */
    @Override
    public void recordException(String exceptionType, String message, String stackTrace) {
        ExceptionRecord record = new ExceptionRecord(exceptionType, message, stackTrace, LocalDateTime.now());
        exceptionRecords.add(record);

        // 限制最多保留10000条异常记录
        if (exceptionRecords.size() > 10000) {
            exceptionRecords.remove(0);
        }

        // 记录到日志
        logger.error("系统异常: {}, 消息: {}", exceptionType, message);

        // 检查是否需要告警（简单规则：1分钟内同类异常超过10次）
        long recentSameTypeCount = exceptionRecords.stream()
                .filter(r -> r.exceptionType.equals(exceptionType))
                .filter(r -> r.timestamp.isAfter(LocalDateTime.now().minusMinutes(1)))
                .count();

        if (recentSameTypeCount >= 10) {
            sendAlert("EXCEPTION_ALERT", "异常频繁: " + exceptionType + "，1分钟内发生" + recentSameTypeCount + "次");
        }
    }

    /**
     * 模拟告警
     */
    @Override
    public void sendAlert(String alertType, String message) {
        // 模拟发送告警（实际应用中可以发送邮件、短信、钉钉等）
        logger.warn("【系统告警】类型: {}, 消息: {}", alertType, message);
        
        // 可以在这里实现真实的告警逻辑
        // 例如：邮件服务、短信服务、钉钉机器人等
    }

    /**
     * 接口调用记录内部类
     */
    private static class ApiCallRecord {
        String apiPath;
        long responseTime;
        boolean success;
        LocalDateTime timestamp;

        ApiCallRecord(String apiPath, long responseTime, boolean success, LocalDateTime timestamp) {
            this.apiPath = apiPath;
            this.responseTime = responseTime;
            this.success = success;
            this.timestamp = timestamp;
        }
    }

    /**
     * 异常记录内部类
     */
    private static class ExceptionRecord {
        String exceptionType;
        String message;
        String stackTrace;
        LocalDateTime timestamp;

        ExceptionRecord(String exceptionType, String message, String stackTrace, LocalDateTime timestamp) {
            this.exceptionType = exceptionType;
            this.message = message;
            this.stackTrace = stackTrace;
            this.timestamp = timestamp;
        }
    }
}
