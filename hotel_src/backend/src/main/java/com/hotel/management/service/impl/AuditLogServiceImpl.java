package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.AuditLog;
import com.hotel.management.mapper.AuditLogMapper;
import com.hotel.management.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志服务实现类
 */
@Service
public class AuditLogServiceImpl extends ServiceImpl<AuditLogMapper, AuditLog> implements AuditLogService {

    /**
     * 记录操作日志
     */
    @Override
    @Transactional
    public void log(Long operatorId, String operatorName, String operationType,
                    String operationModule, String operationDesc, String requestParams,
                    String ipAddress, String userAgent) {
        // 创建日志对象
        AuditLog log = new AuditLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setOperationType(operationType);
        log.setOperationModule(operationModule);
        log.setOperationDesc(operationDesc);
        log.setRequestParams(requestParams);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        log.setCreatedAt(LocalDateTime.now());

        // 保存日志
        this.save(log);
    }

    /**
     * 分页查询日志
     */
    @Override
    public IPage<AuditLog> getLogPage(Integer page, Integer pageSize, Long operatorId,
                                       String operationModule, String operationType,
                                       LocalDateTime startTime, LocalDateTime endTime) {
        // 创建分页对象
        Page<AuditLog> pageObj = new Page<>(page, pageSize);

        // 构建查询条件
        QueryWrapper<AuditLog> query = new QueryWrapper<>();

        // 操作人筛选
        if (operatorId != null) {
            query.eq("operator_id", operatorId);
        }

        // 模块筛选
        if (operationModule != null && !operationModule.isEmpty()) {
            query.eq("operation_module", operationModule);
        }

        // 操作类型筛选
        if (operationType != null && !operationType.isEmpty()) {
            query.eq("operation_type", operationType);
        }

        // 时间范围筛选
        if (startTime != null) {
            query.ge("created_at", startTime);
        }
        if (endTime != null) {
            query.le("created_at", endTime);
        }

        // 按创建时间倒序
        query.orderByDesc("created_at");

        return this.page(pageObj, query);
    }

    /**
     * 导出日志
     */
    @Override
    public List<AuditLog> exportLogs(Long operatorId, String operationModule,
                                     String operationType, LocalDateTime startTime,
                                     LocalDateTime endTime) {
        // 构建查询条件
        QueryWrapper<AuditLog> query = new QueryWrapper<>();

        // 操作人筛选
        if (operatorId != null) {
            query.eq("operator_id", operatorId);
        }

        // 模块筛选
        if (operationModule != null && !operationModule.isEmpty()) {
            query.eq("operation_module", operationModule);
        }

        // 操作类型筛选
        if (operationType != null && !operationType.isEmpty()) {
            query.eq("operation_type", operationType);
        }

        // 时间范围筛选
        if (startTime != null) {
            query.ge("created_at", startTime);
        }
        if (endTime != null) {
            query.le("created_at", endTime);
        }

        // 按创建时间倒序
        query.orderByDesc("created_at");

        return this.list(query);
    }

    /**
     * 清理过期日志
     */
    @Override
    @Transactional
    public int cleanExpiredLogs(int days) {
        // 计算过期时间
        LocalDateTime expireTime = LocalDateTime.now().minusDays(days);

        // 构建删除条件
        QueryWrapper<AuditLog> query = new QueryWrapper<>();
        query.lt("created_at", expireTime);

        // 执行删除
        return baseMapper.delete(query);
    }
}
