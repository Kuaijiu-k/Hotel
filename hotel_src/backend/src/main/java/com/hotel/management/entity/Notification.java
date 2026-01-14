package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知实体类
 */
@Data
@TableName("notifications")
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId; // 接收通知的用户ID

    private String type; // 通知类型: payment/cancel/refund/confirm

    @TableField("order_id")
    private Long orderId; // 关联订单ID

    @TableField("property_id")
    private Long propertyId; // 关联房源ID

    private String message; // 通知消息

    @TableField("is_read")
    private Integer isRead; // 是否已读: 0未读 1已读

    @TableField("created_at")
    private LocalDateTime createdAt;
}
