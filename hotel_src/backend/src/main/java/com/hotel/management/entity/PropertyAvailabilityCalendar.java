package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 房源房态日历实体类
 */
@Data
@TableName("property_availability_calendar")
public class PropertyAvailabilityCalendar implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long propertyId;

    private LocalDate date;

    @TableField("availability_status")
    private Integer availabilityStatus; // 0-不可用，1-可用
    
    @TableField("remaining_rooms")
    private Integer remainingRooms; // 剩余房间数
    
    // 兼容旧字段
    @TableField(exist = false)
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
    
    // 兼容旧代码：获取status时返回availabilityStatus
    public Integer getStatus() {
        return this.availabilityStatus;
    }
    
    // 兼容旧代码：设置status时同时设置availabilityStatus
    public void setStatus(Integer status) {
        this.status = status;
        this.availabilityStatus = status;
    }
}
