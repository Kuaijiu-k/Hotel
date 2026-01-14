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
 * 评论实体类
 */
@Data
@TableName("reviews")
public class Review implements Serializable {

    // ========== 评论状态常量 ==========
    /** 状态：待审核 */
    public static final int STATUS_PENDING = 0;
    /** 状态：已发布 */
    public static final int STATUS_PUBLISHED = 1;
    /** 状态：已隐藏（审核拒绝） */
    public static final int STATUS_HIDDEN = 2;
    /** 状态：已删除（用户软删除） */
    public static final int STATUS_DELETED = 3;

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("property_id")
    private Long propertyId; // 房源ID

    @TableField("order_id")
    private Long orderId; // 订单ID

    @TableField("user_id")
    private Long userId; // 用户ID

    @TableField("overall_rating")
    private BigDecimal overallRating; // 综合评分 0-10

    @TableField("service_rating")
    private BigDecimal serviceRating; // 服务评分 0-10

    @TableField("cleanliness_rating")
    private BigDecimal cleanlinessRating; // 清洁评分 0-10

    @TableField("facilities_rating")
    private BigDecimal facilitiesRating; // 设施评分 0-10

    @TableField("location_rating")
    private BigDecimal locationRating; // 位置评分 0-10

    private Integer rating; // 星级评分 1-5（兼容旧字段）

    private String comment; // 评论内容

    private String content; // 评论内容（兼容旧字段）

    private String images; // 评论图片（JSON数组字符串）

    @TableField("reply_content")
    private String replyContent; // 房东回复

    @TableField("reply_time")
    private LocalDateTime replyTime; // 回复时间

    private Integer status; // 状态: 0-待审核 1-已发布 2-已隐藏 3-已删除

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    // 非数据库字段
    @TableField(exist = false)
    private String userName; // 用户名称

    @TableField(exist = false)
    private String userAvatar; // 用户头像

    @TableField(exist = false)
    private String propertyName; // 房源名称
}
