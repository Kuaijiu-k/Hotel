package com.hotel.management.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Payment;

import java.util.List;

/**
 * 支付服务接口
 */
public interface PaymentService extends IService<Payment> {

    /**
     * 根据订单ID查询支付记录
     */
    Payment getByOrderId(Long orderId);
    
    /**
     * 根据用户ID查询支付记录列表
     */
    List<Payment> getByUserId(Long userId);
    
    /**
     * 根据支付状态查询支付记录列表
     */
    List<Payment> getByStatus(Integer status);
}
