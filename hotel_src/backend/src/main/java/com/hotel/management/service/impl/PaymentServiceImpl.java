package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.Payment;
import com.hotel.management.mapper.PaymentMapper;
import com.hotel.management.service.PaymentService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 支付服务实现类
 */
@Service
public class PaymentServiceImpl extends ServiceImpl<PaymentMapper, Payment> implements PaymentService {

    @Override
    public Payment getByOrderId(Long orderId) {
        QueryWrapper<Payment> query = new QueryWrapper<>();
        query.eq("order_id", orderId).orderByDesc("created_at").last("LIMIT 1");
        return this.getOne(query);
    }
    
    @Override
    public List<Payment> getByUserId(Long userId) {
        QueryWrapper<Payment> query = new QueryWrapper<>();
        query.eq("user_id", userId).orderByDesc("created_at");
        return this.list(query);
    }
    
    @Override
    public List<Payment> getByStatus(Integer status) {
        QueryWrapper<Payment> query = new QueryWrapper<>();
        query.eq("payment_status", status).orderByDesc("created_at");
        return this.list(query);
    }
}
