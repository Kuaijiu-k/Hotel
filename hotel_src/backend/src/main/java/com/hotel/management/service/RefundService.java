package com.hotel.management.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Refund;

import java.math.BigDecimal;

/**
 * 退款服务接口
 */
public interface RefundService extends IService<Refund> {

    /**
     * 申请退款
     */
    Refund applyRefund(Long orderId, Long userId, String reason, BigDecimal refundAmount) throws Exception;

    /**
     * 处理退款（管理员）
     */
    boolean processRefund(Long refundId, Integer status, String remark);

    /**
     * 根据订单ID查询退款记录
     */
    Refund getByOrderId(Long orderId);
}
