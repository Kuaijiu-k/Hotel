package com.hotel.management.aspect;

import com.hotel.management.entity.AuditLog;
import com.hotel.management.service.AuditLogService;
import com.hotel.management.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

/**
 * 审计日志切面
 * 自动记录标记了@AuditLog注解的方法调用
 */
@Aspect
@Component
public class AuditLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(AuditLogAspect.class);

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private JwtUtils jwtUtils;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Around("@annotation(auditLog)")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint, com.hotel.management.annotation.AuditLog auditLog) throws Throwable {
        // 获取当前请求
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            // 如果不是在Web请求上下文中，直接执行方法
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        long startTime = System.currentTimeMillis();

        Object result = null;
        boolean success = true;

        try {
            // 执行目标方法
            result = joinPoint.proceed();
        } catch (Throwable throwable) {
            success = false;
            throw throwable;
        } finally {
            long endTime = System.currentTimeMillis();
            long executionTime = endTime - startTime;

            // 记录审计日志
            recordAuditLog(joinPoint, auditLog, request, executionTime, success);
        }

        return result;
    }

    /**
     * 记录审计日志
     */
    private void recordAuditLog(ProceedingJoinPoint joinPoint, com.hotel.management.annotation.AuditLog auditLog, 
                               HttpServletRequest request, long executionTime, boolean success) {
        try {
            // 从Token中获取用户ID
            String token = request.getHeader("Authorization");
            Long operatorId = null;
            String operatorName = "匿名用户";

            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
                try {
                    operatorId = jwtUtils.getUserIdFromToken(token);
                    if (operatorId != null) {
                        operatorName = "用户ID: " + operatorId; // 实际应用中可以从用户服务获取真实姓名
                    }
                } catch (Exception e) {
                    logger.warn("解析用户Token失败: {}", e.getMessage());
                }
            }

            // 获取IP地址
            String ipAddress = getClientIp(request);

            // 获取User-Agent
            String userAgent = request.getHeader("User-Agent");

            // 获取请求参数
            String requestParams = "";
            if (auditLog.recordParams()) {
                requestParams = getRequestParams(joinPoint);
            }

            // 构建操作描述
            String operationDesc = auditLog.operationDesc();
            if (operationDesc.isEmpty()) {
                operationDesc = String.format("执行方法 %s.%s，耗时 %d ms，结果: %s", 
                    joinPoint.getTarget().getClass().getSimpleName(),
                    joinPoint.getSignature().getName(),
                    executionTime,
                    success ? "成功" : "失败");
            }

            // 创建审计日志实体
            com.hotel.management.entity.AuditLog log = new com.hotel.management.entity.AuditLog();
            log.setOperatorId(operatorId);
            log.setOperatorName(operatorName);
            log.setOperationType(auditLog.operationType().isEmpty() ? "OTHER" : auditLog.operationType());
            log.setOperationModule(auditLog.operationModule().isEmpty() ? "SYSTEM" : auditLog.operationModule());
            log.setOperationDesc(operationDesc);
            log.setRequestParams(requestParams);
            log.setIpAddress(ipAddress);
            log.setUserAgent(userAgent);
            log.setCreatedAt(LocalDateTime.now());

            // 保存审计日志
            auditLogService.save(log);

            logger.debug("审计日志记录成功: {} - {}", log.getOperationModule(), log.getOperationDesc());
        } catch (Exception e) {
            logger.error("记录审计日志失败: {}", e.getMessage(), e);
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

    /**
     * 获取请求参数
     */
    private String getRequestParams(ProceedingJoinPoint joinPoint) {
        try {
            Object[] args = joinPoint.getArgs();
            if (args == null || args.length == 0) {
                return "{}";
            }

            // 只记录非HttpServletRequest和HttpServletResponse类型的参数
            Object[] filteredArgs = new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                if (args[i] != null && 
                    !args[i].getClass().getName().contains("HttpServletRequest") &&
                    !args[i].getClass().getName().contains("HttpServletResponse")) {
                    filteredArgs[i] = args[i];
                }
            }

            return objectMapper.writeValueAsString(filteredArgs);
        } catch (Exception e) {
            logger.error("序列化请求参数失败: {}", e.getMessage());
            return "参数序列化失败";
        }
    }
}