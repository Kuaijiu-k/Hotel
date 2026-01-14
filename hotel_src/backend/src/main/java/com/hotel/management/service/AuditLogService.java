package com.hotel.management.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.AuditLog;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志服务接口
 */
public interface AuditLogService extends IService<AuditLog> {

    /**
     * 记录操作日志
     */
    void log(Long operatorId, String operatorName, String operationType, 
             String operationModule, String operationDesc, String requestParams,
             String ipAddress, String userAgent);

    /**
     * 分页查询日志
     */
    IPage<AuditLog> getLogPage(Integer page, Integer pageSize, Long operatorId,
                                String operationModule, String operationType,
                                LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出日志
     */
    List<AuditLog> exportLogs(Long operatorId, String operationModule,
                              String operationType, LocalDateTime startTime,
                              LocalDateTime endTime);

    /**
     * 清理过期日志
     */
    int cleanExpiredLogs(int days);
}
