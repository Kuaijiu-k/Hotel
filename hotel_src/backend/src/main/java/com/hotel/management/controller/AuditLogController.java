package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hotel.management.common.Result;
import com.hotel.management.entity.AuditLog;
import com.hotel.management.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志管理控制器
 */
@RestController
@RequestMapping("/api/system/logs")
public class AuditLogController {

    @Autowired
    private AuditLogService auditLogService;

    /**
     * 分页查询操作日志
     */
    @GetMapping
    public Result<IPage<AuditLog>> getLogList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String operationModule,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 分页查询日志
        IPage<AuditLog> logPage = auditLogService.getLogPage(
                page, pageSize, operatorId, operationModule, operationType, startTime, endTime);

        return Result.success(logPage);
    }

    /**
     * 获取日志详情
     */
    @GetMapping("/{id}")
    public Result<AuditLog> getLogById(
            @PathVariable Long id,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 查询日志
        AuditLog log = auditLogService.getById(id);
        if (log == null) {
            return Result.error("日志不存在");
        }

        return Result.success(log);
    }

    /**
     * 导出操作日志
     */
    @GetMapping("/export")
    public Result<List<AuditLog>> exportLogs(
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String operationModule,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 导出日志
        List<AuditLog> logs = auditLogService.exportLogs(
                operatorId, operationModule, operationType, startTime, endTime);

        return Result.success(logs, "导出成功");
    }

    /**
     * 清理过期日志
     */
    @DeleteMapping("/clean")
    public Result<String> cleanExpiredLogs(
            @RequestParam(defaultValue = "90") Integer days,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 清理过期日志
        int deletedCount = auditLogService.cleanExpiredLogs(days);

        return Result.success(null, "清理成功，删除了" + deletedCount + "条日志");
    }

    /**
     * 记录操作日志（供其他模块调用）
     */
    @PostMapping
    public Result<String> createLog(
            @RequestBody AuditLog log,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 从请求中获取IP和UserAgent
        String ipAddress = getClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        // 记录日志
        auditLogService.log(
                log.getOperatorId(),
                log.getOperatorName(),
                log.getOperationType(),
                log.getOperationModule(),
                log.getOperationDesc(),
                log.getRequestParams(),
                ipAddress,
                userAgent
        );

        return Result.success(null, "记录日志成功");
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

    /**
     * 获取客户端IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
