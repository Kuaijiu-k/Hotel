package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Payment;
import com.hotel.management.entity.Refund;
import com.hotel.management.mapper.RefundMapper;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PaymentService;
import com.hotel.management.service.RefundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 退款服务实现类
 */
@Service
public class RefundServiceImpl extends ServiceImpl<RefundMapper, Refund> implements RefundService {

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Override
    @Transactional
    public Refund applyRefund(Long orderId, Long userId, String reason, BigDecimal refundAmount) throws Exception {
        // 1. 校验订单
        Order order = orderService.getById(orderId);
        if (order == null) {
            throw new Exception("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new Exception("无权操作");
        }
        
        // 2. 检查订单状态
        if (order.getStatus() != 1 && order.getStatus() != 2) {
            throw new Exception("订单状态不支持退款");
        }

        // 3. 查询支付记录
        Payment payment = paymentService.getByOrderId(orderId);
        if (payment == null || payment.getPaymentStatus() != 1) {
            throw new Exception("订单未支付或支付失败");
        }

        // 4. 验证退款金额
        if (refundAmount.compareTo(order.getTotalAmount()) > 0) {
            throw new Exception("退款金额不能超过订单金额");
        }
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new Exception("退款金额必须大于0");
        }

        // 5. 检查是否已经申请过退款
        Refund existingRefund = getByOrderId(orderId);
        if (existingRefund != null && existingRefund.getRefundStatus() != 2) {
            throw new Exception("已存在退款申请");
        }

        // 6. 创建退款记录
        Refund refund = new Refund();
        refund.setRefundNo("REF" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        refund.setOrderId(orderId);
        refund.setPaymentId(payment.getId());
        refund.setUserId(userId);
        refund.setAmount(refundAmount);
        refund.setRefundStatus(0); // 申请中
        refund.setReason(reason);
        refund.setCreatedAt(LocalDateTime.now());
        refund.setUpdatedAt(LocalDateTime.now());

        this.save(refund);

        // 7. 更新订单状态为已退款
        orderService.updateOrderStatus(orderId, 5, userId, 2, "申请退款");

        return refund;
    }

    @Override
    @Transactional
    public boolean processRefund(Long refundId, Integer status, String remark) {
        Refund refund = this.getById(refundId);
        if (refund == null) {
            return false;
        }

        refund.setRefundStatus(status);
        if (status == 1) { // 退款成功
            refund.setTransactionId(UUID.randomUUID().toString());
            refund.setRefundTime(LocalDateTime.now());
        }
        refund.setUpdatedAt(LocalDateTime.now());

        return this.updateById(refund);
    }

    @Override
    public Refund getByOrderId(Long orderId) {
        QueryWrapper<Refund> query = new QueryWrapper<>();
        query.eq("order_id", orderId).orderByDesc("created_at").last("LIMIT 1");
        return this.getOne(query);
    }
}
