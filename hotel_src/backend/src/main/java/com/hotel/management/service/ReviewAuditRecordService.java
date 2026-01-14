package com.hotel.management.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.ReviewAuditRecord;

import java.math.BigDecimal;
import java.util.List;

/**
 * 评论审核记录服务接口
 * 用于记录AI自动审核和人工审核的全过程
 */
public interface ReviewAuditRecordService extends IService<ReviewAuditRecord> {

    /**
     * 记录AI审核结果
     * 
     * @param reviewId   评论ID
     * @param orderId    订单ID
     * @param userId     评论用户ID
     * @param auditResult 审核结果：0-拒绝，1-通过，2-待人工复审
     * @param hitRules   命中的审核规则（JSON数组字符串）
     * @param riskLevel  风险等级：1-低，2-中，3-高
     * @param confidence AI置信度（0.00-1.00）
     * @param remark     审核备注
     * @return 保存的审核记录
     */
    ReviewAuditRecord recordAiAuditResult(
            Long reviewId,
            Long orderId,
            Long userId,
            Integer auditResult,
            String hitRules,
            Integer riskLevel,
            BigDecimal confidence,
            String remark
    );

    /**
     * 记录人工审核结果
     * 
     * @param reviewId    评论ID
     * @param orderId     订单ID
     * @param userId      评论用户ID
     * @param auditResult 审核结果：0-拒绝，1-通过
     * @param auditorId   审核员ID
     * @param auditorRole 审核员角色
     * @param remark      审核备注
     * @return 保存的审核记录
     */
    ReviewAuditRecord recordHumanAuditResult(
            Long reviewId,
            Long orderId,
            Long userId,
            Integer auditResult,
            Long auditorId,
            Integer auditorRole,
            String remark
    );

    /**
     * 根据评论ID查询所有审核记录
     * 
     * @param reviewId 评论ID
     * @return 审核记录列表，按创建时间倒序排列
     */
    List<ReviewAuditRecord> listByReviewId(Long reviewId);

    /**
     * 获取评论的最新审核记录
     * 
     * @param reviewId 评论ID
     * @return 最新的审核记录，如不存在返回null
     */
    ReviewAuditRecord getLatestByReviewId(Long reviewId);

    /**
     * 查询待人工复审的评论审核记录
     * 
     * @return 待人工复审的记录列表
     */
    List<ReviewAuditRecord> listPendingHumanReview();
}
