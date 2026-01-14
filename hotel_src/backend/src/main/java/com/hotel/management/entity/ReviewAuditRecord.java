package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评论审核记录实体类
 * 用于存储AI自动审核和人工审核的全过程记录
 */
@Data
@TableName("review_audit_records")
public class ReviewAuditRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 审核类型常量 ==========
    /** 审核类型：AI自动审核 */
    public static final int AUDIT_TYPE_AI = 1;
    /** 审核类型：人工审核 */
    public static final int AUDIT_TYPE_HUMAN = 2;

    // ========== 审核结果常量 ==========
    /** 审核结果：拒绝 */
    public static final int AUDIT_RESULT_REJECTED = 0;
    /** 审核结果：通过 */
    public static final int AUDIT_RESULT_APPROVED = 1;
    /** 审核结果：待人工复审 */
    public static final int AUDIT_RESULT_PENDING_HUMAN = 2;

    // ========== 风险等级常量 ==========
    /** 风险等级：低 */
    public static final int RISK_LEVEL_LOW = 1;
    /** 风险等级：中 */
    public static final int RISK_LEVEL_MEDIUM = 2;
    /** 风险等级：高 */
    public static final int RISK_LEVEL_HIGH = 3;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 评论ID
     */
    @TableField("review_id")
    private Long reviewId;

    /**
     * 订单ID
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 评论用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 审核类型：1-AI自动审核，2-人工审核
     */
    @TableField("audit_type")
    private Integer auditType;

    /**
     * 审核结果：0-拒绝，1-通过，2-待人工复审
     */
    @TableField("audit_result")
    private Integer auditResult;

    /**
     * 命中的审核规则（JSON数组字符串）
     * 例如：["敏感词", "广告内容", "恶意攻击"]
     */
    @TableField("hit_rules")
    private String hitRules;

    /**
     * 风险等级：1-低，2-中，3-高
     */
    @TableField("risk_level")
    private Integer riskLevel;

    /**
     * AI审核置信度（0.00-1.00）
     */
    @TableField("confidence")
    private BigDecimal confidence;

    /**
     * 审核员ID（人工审核时记录）
     */
    @TableField("auditor_id")
    private Long auditorId;

    /**
     * 审核员角色
     */
    @TableField("auditor_role")
    private Integer auditorRole;

    /**
     * 审核备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    // ========== 非数据库字段，用于关联查询 ==========
    
    /**
     * 评论内容（非数据库字段）
     */
    @TableField(exist = false)
    private String reviewContent;

    /**
     * 用户名称（非数据库字段）
     */
    @TableField(exist = false)
    private String userName;

    /**
     * 房源名称（非数据库字段）
     */
    @TableField(exist = false)
    private String propertyName;

    /**
     * 审核员名称（非数据库字段）
     */
    @TableField(exist = false)
    private String auditorName;
}
