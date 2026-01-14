-- 评论审核记录表
-- 用于存储AI自动审核和人工审核的全过程记录

CREATE TABLE IF NOT EXISTS review_audit_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    review_id BIGINT NOT NULL COMMENT '评论ID',
    order_id BIGINT COMMENT '订单ID',
    user_id BIGINT COMMENT '评论用户ID',
    audit_type INT NOT NULL COMMENT '审核类型：1-AI自动审核，2-人工审核',
    audit_result INT NOT NULL COMMENT '审核结果：0-拒绝，1-通过，2-待人工复审',
    hit_rules TEXT COMMENT '命中的审核规则（JSON数组字符串）',
    risk_level INT COMMENT '风险等级：1-低，2-中，3-高',
    confidence DECIMAL(3,2) COMMENT 'AI审核置信度（0.00-1.00）',
    auditor_id BIGINT COMMENT '审核员ID（人工审核时记录）',
    auditor_role INT COMMENT '审核员角色',
    remark TEXT COMMENT '审核备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    INDEX idx_review_id (review_id),
    INDEX idx_audit_type (audit_type),
    INDEX idx_audit_result (audit_result),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论审核记录表';
