package com.hotel.management.audit;

import com.hotel.management.entity.Review;
import lombok.Data;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 基于规则的评论审核组件
 * 实现本地规则审核，不依赖外部AI/NLP服务
 * 
 * 使用 AuditKeywordLibrary 统一管理关键词库
 */
@Component
public class RuleBasedReviewAuditor {

    /**
     * 审核评论
     *
     * @param review 评论实体
     * @return 审核结果
     */
    public AuditResult audit(Review review) {
        // 获取评论内容（兼容comment和content两个字段）
        String content = getReviewContent(review);
        
        // 如果内容为空，直接通过
        if (!StringUtils.hasText(content)) {
            return AuditResult.approved("评论内容为空，默认通过");
        }

        List<String> hitRules = new ArrayList<>();
        int riskLevel = 1; // 默认低风险

        // 规则1：检查辱骂/脏话/人身攻击类关键词 → 直接拒绝
        Set<String> abuseHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.ABUSE_KEYWORDS);
        if (!abuseHits.isEmpty()) {
            hitRules.add("辱骂/人身攻击");
            return AuditResult.rejected(
                    hitRules,
                    3, // 高风险
                    new BigDecimal("0.95"),
                    "命中辱骂/人身攻击关键词: " + String.join(", ", abuseHits)
            );
        }

        // 规则2：检查威胁/敲诈/要挜类关键词 → 直接拒绝
        Set<String> threatHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.THREAT_KEYWORDS);
        if (!threatHits.isEmpty()) {
            hitRules.add("威胁/敲诈/要挜");
            return AuditResult.rejected(
                    hitRules,
                    3, // 高风险
                    new BigDecimal("0.93"),
                    "命中威胁/敲诈关键词: " + String.join(", ", threatHits)
            );
        }

        // 规则3：检查违法/指控类关键词 → 待人工复审
        Set<String> accusationHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.ACCUSATION_KEYWORDS);
        if (!accusationHits.isEmpty()) {
            hitRules.add("违法/指控类内容");
            riskLevel = Math.max(riskLevel, 3); // 高风险
            return AuditResult.pendingHuman(
                    hitRules,
                    riskLevel,
                    new BigDecimal("0.85"),
                    "命中指控类关键词，需人工复审: " + String.join(", ", accusationHits)
            );
        }

        // 规则4：检查与入住体验无关的内容 → 待人工复审
        Set<String> irrelevantHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.IRRELEVANT_KEYWORDS);
        if (!irrelevantHits.isEmpty()) {
            hitRules.add("与入住体验无关");
            riskLevel = Math.max(riskLevel, 2); // 中风险
            return AuditResult.pendingHuman(
                    hitRules,
                    riskLevel,
                    new BigDecimal("0.75"),
                    "评论与入住体验无关，需人工复审: " + String.join(", ", irrelevantHits)
            );
        }

        // 规则5：检查广告/营销类内容 → 待人工复审
        Set<String> adHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.AD_KEYWORDS);
        if (!adHits.isEmpty()) {
            hitRules.add("疑似广告内容");
            riskLevel = Math.max(riskLevel, 2); // 中风险
            return AuditResult.pendingHuman(
                    hitRules,
                    riskLevel,
                    new BigDecimal("0.80"),
                    "疑似广告内容，需人工复审: " + String.join(", ", adHits)
            );
        }

        // 规则6：检查极端负面情绪词（辅助判断，不直接拒绝）
        Set<String> extremeHits = AuditKeywordLibrary.findMatchedKeywords(content, AuditKeywordLibrary.EXTREME_NEGATIVE_KEYWORDS);
        if (!extremeHits.isEmpty()) {
            // 极端负面情绪不直接拒绝，但记录为中风险，仍然通过
            hitRules.add("极端负面情绪");
            return AuditResult.approved(
                    hitRules,
                    2, // 中风险
                    new BigDecimal("0.70"),
                    "包含极端负面情绪词，但属于正常差评: " + String.join(", ", extremeHits)
            );
        }

        // 规则7：普通主观评价 → 通过
        return AuditResult.approved("评论内容正常，AI审核通过");
    }

    /**
     * 获取评论内容（兼容comment和content两个字段）
     */
    private String getReviewContent(Review review) {
        if (StringUtils.hasText(review.getComment())) {
            return review.getComment();
        }
        return review.getContent();
    }

    // ==================== 审核结果内部类 ====================

    /**
     * 审核结果
     */
    @Data
    public static class AuditResult {
        /** 审核结果：0-拒绝，1-通过，2-待人工复审 */
        private Integer auditResult;
        /** 命中的规则列表 */
        private List<String> hitRules;
        /** 风险等级：1-低，2-中，3-高 */
        private Integer riskLevel;
        /** AI置信度（0-1） */
        private BigDecimal confidence;
        /** 审核备注 */
        private String remark;

        private AuditResult() {
            this.hitRules = new ArrayList<>();
        }

        /**
         * 创建"通过"结果
         */
        public static AuditResult approved(String remark) {
            AuditResult result = new AuditResult();
            result.auditResult = 1; // 通过
            result.riskLevel = 1;   // 低风险
            result.confidence = new BigDecimal("0.90");
            result.remark = remark;
            return result;
        }

        /**
         * 创建"通过"结果（带命中规则）
         */
        public static AuditResult approved(List<String> hitRules, Integer riskLevel,
                                            BigDecimal confidence, String remark) {
            AuditResult result = new AuditResult();
            result.auditResult = 1; // 通过
            result.hitRules = hitRules;
            result.riskLevel = riskLevel;
            result.confidence = confidence;
            result.remark = remark;
            return result;
        }

        /**
         * 创建"拒绝"结果
         */
        public static AuditResult rejected(List<String> hitRules, Integer riskLevel,
                                           BigDecimal confidence, String remark) {
            AuditResult result = new AuditResult();
            result.auditResult = 0; // 拒绝
            result.hitRules = hitRules;
            result.riskLevel = riskLevel;
            result.confidence = confidence;
            result.remark = remark;
            return result;
        }

        /**
         * 创建"待人工复审"结果
         */
        public static AuditResult pendingHuman(List<String> hitRules, Integer riskLevel,
                                               BigDecimal confidence, String remark) {
            AuditResult result = new AuditResult();
            result.auditResult = 2; // 待人工复审
            result.hitRules = hitRules;
            result.riskLevel = riskLevel;
            result.confidence = confidence;
            result.remark = remark;
            return result;
        }

        /**
         * 将命中规则列表转为JSON字符串
         */
        public String getHitRulesJson() {
            if (hitRules == null || hitRules.isEmpty()) {
                return null;
            }
            // 简单实现，不引入Jackson
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < hitRules.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(hitRules.get(i)).append("\"");
            }
            sb.append("]");
            return sb.toString();
        }
    }
}
