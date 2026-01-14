package com.hotel.management.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 民宿实体类
 */
@Data
@TableName("properties")
public class Property implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long landlordId;

    private String name;

    private String address;

    private String city;

    private String district;

    private String description;

    private Integer roomCount;

    private Integer bedroomCount;

    private Integer bathroomCount;

    private Integer capacity;

    private BigDecimal basePrice;

    private BigDecimal cleaningFee;

    private BigDecimal serviceFee;

    private Integer minStay;

    private Integer maxStay;

    private String facilities;

    private String images;

    private Integer status; // 0-待审核, 1-已上线, 2-已下线, 3-审核失败

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // 非数据库字段 - 房东信息
    @TableField(exist = false)
    private String landlordName; // 房东姓名

    @TableField(exist = false)
    private String landlordPhone; // 房东联系方式

}