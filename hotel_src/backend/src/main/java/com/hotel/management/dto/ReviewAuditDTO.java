package com.hotel.management.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 评论人工审核请求DTO
 * 用于管理员审核评论时的参数校验
 */
@Data
public class ReviewAuditDTO {

    /**
     * 审核结果
     * 0 - 拒绝
     * 1 - 通过
     */
    @NotNull(message = "审核结果不能为空")
    @Min(value = 0, message = "审核结果必须是0(拒绝)或1(通过)")
    @Max(value = 1, message = "审核结果必须是0(拒绝)或1(通过)")
    private Integer auditResult;

    /**
     * 审核备注（必填）
     */
    @NotBlank(message = "审核备注不能为空")
    private String remark;
}
