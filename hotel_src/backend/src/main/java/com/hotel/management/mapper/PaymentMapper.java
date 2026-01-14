package com.hotel.management.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hotel.management.entity.Payment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付记录Mapper
 */
@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {

}
