package com.hotel.management.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Notification;

import java.util.List;

/**
 * 通知服务接口
 */
public interface NotificationService extends IService<Notification> {

    /**
     * 创建通知
     */
    void createNotification(Long userId, String type, Long orderId, Long propertyId, String message);

    /**
     * 创建通知（完整参数版本）
     */
    void createNotification(Notification notification);

    /**
     * 获取用户未读通知数量
     */
    long getUnreadCount(Long userId);

    /**
     * 获取用户通知列表
     */
    List<Notification> getUserNotifications(Long userId, Integer limit);

    /**
     * 标记通知为已读
     */
    boolean markAsRead(Long notificationId, Long userId);

    /**
     * 标记所有通知为已读
     */
    boolean markAllAsRead(Long userId);
}
