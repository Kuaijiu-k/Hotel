package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单实体类
 */
@Data
@TableName("orders")
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long propertyId;

    private Long landlordId;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private Integer totalNights;

    private Integer guestCount;

    private BigDecimal baseAmount;

    private BigDecimal cleaningFee;

    private BigDecimal serviceFee;

    private BigDecimal totalAmount;

    private Integer status; // 0-待支付, 1-已支付, 2-已确认, 3-已取消, 4-已完成, 5-已退款

    private String guestName;

    private String guestPhone;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // 以下为非数据库字段，用于前端展示
    @TableField(exist = false)
    private String propertyName;

    @TableField(exist = false)
    private String propertyCity;

    @TableField(exist = false)
    private String propertyAddress;

    @TableField(exist = false)
    private String[] propertyImages;

    @TableField(exist = false)
    private String createUserName; // 创建订单人姓名

    @TableField(exist = false)
    private String createUserPhone; // 创建订单人联系方式

}