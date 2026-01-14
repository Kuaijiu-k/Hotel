package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.ReviewAuditRecord;
import com.hotel.management.mapper.ReviewAuditRecordMapper;
import com.hotel.management.service.ReviewAuditRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论审核记录服务实现类
 * 用于记录AI自动审核和人工审核的全过程
 * 
 * 示例调用代码：
 * 
 * // 1. 在评论创建后，写入一条AI审核记录
 * ReviewAuditRecord aiRecord = reviewAuditRecordService.recordAiAuditResult(
 *     review.getId(),           // 评论ID
 *     review.getOrderId(),      // 订单ID
 *     review.getUserId(),       // 用户ID
 *     ReviewAuditRecord.AUDIT_RESULT_APPROVED,  // 审核结果：通过
 *     null,                     // 命中规则（无）
 *     ReviewAuditRecord.RISK_LEVEL_LOW,         // 风险等级：低
 *     new BigDecimal("0.95"),   // AI置信度
 *     "AI自动审核通过"           // 备注
 * );
 * 
 * // 2. 在管理员审核后，写入一条人工审核记录
 * ReviewAuditRecord humanRecord = reviewAuditRecordService.recordHumanAuditResult(
 *     review.getId(),           // 评论ID
 *     review.getOrderId(),      // 订单ID
 *     review.getUserId(),       // 用户ID
 *     ReviewAuditRecord.AUDIT_RESULT_REJECTED,  // 审核结果：拒绝
 *     adminId,                  // 审核员ID
 *     1,                        // 审核员角色（1-管理员）
 *     "内容涉及广告推广"         // 审核备注
 * );
 * 
 * // 3. 查询某评论的所有审核记录
 * List<ReviewAuditRecord> records = reviewAuditRecordService.listByReviewId(reviewId);
 */
@Service
public class ReviewAuditRecordServiceImpl extends ServiceImpl<ReviewAuditRecordMapper, ReviewAuditRecord>
        implements ReviewAuditRecordService {

    @Override
    @Transactional
    public ReviewAuditRecord recordAiAuditResult(
            Long reviewId,
            Long orderId,
            Long userId,
            Integer auditResult,
            String hitRules,
            Integer riskLevel,
            BigDecimal confidence,
            String remark) {
        
        ReviewAuditRecord record = new ReviewAuditRecord();
        record.setReviewId(reviewId);
        record.setOrderId(orderId);
        record.setUserId(userId);
        record.setAuditType(ReviewAuditRecord.AUDIT_TYPE_AI);
        record.setAuditResult(auditResult);
        record.setHitRules(hitRules);
        record.setRiskLevel(riskLevel);
        record.setConfidence(confidence);
        record.setRemark(remark);
        record.setCreatedAt(LocalDateTime.now());
        
        // AI审核不需要设置审核员信息
        record.setAuditorId(null);
        record.setAuditorRole(null);
        
        this.save(record);
        return record;
    }

    @Override
    @Transactional
    public ReviewAuditRecord recordHumanAuditResult(
            Long reviewId,
            Long orderId,
            Long userId,
            Integer auditResult,
            Long auditorId,
            Integer auditorRole,
            String remark) {
        
        ReviewAuditRecord record = new ReviewAuditRecord();
        record.setReviewId(reviewId);
        record.setOrderId(orderId);
        record.setUserId(userId);
        record.setAuditType(ReviewAuditRecord.AUDIT_TYPE_HUMAN);
        record.setAuditResult(auditResult);
        record.setAuditorId(auditorId);
        record.setAuditorRole(auditorRole);
        record.setRemark(remark);
        record.setCreatedAt(LocalDateTime.now());
        
        // 人工审核不需要设置AI相关字段
        record.setHitRules(null);
        record.setRiskLevel(null);
        record.setConfidence(null);
        
        this.save(record);
        return record;
    }

    @Override
    public List<ReviewAuditRecord> listByReviewId(Long reviewId) {
        QueryWrapper<ReviewAuditRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("review_id", reviewId)
                .orderByDesc("created_at");
        return this.list(queryWrapper);
    }

    @Override
    public ReviewAuditRecord getLatestByReviewId(Long reviewId) {
        QueryWrapper<ReviewAuditRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("review_id", reviewId)
                .orderByDesc("created_at")
                .last("LIMIT 1");
        return this.getOne(queryWrapper);
    }

    @Override
    public List<ReviewAuditRecord> listPendingHumanReview() {
        QueryWrapper<ReviewAuditRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("audit_result", ReviewAuditRecord.AUDIT_RESULT_PENDING_HUMAN)
                .eq("audit_type", ReviewAuditRecord.AUDIT_TYPE_AI)
                .orderByAsc("created_at"); // 按时间正序，先进先审
        return this.list(queryWrapper);
    }
}
