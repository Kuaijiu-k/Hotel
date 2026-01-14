package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.Notification;
import com.hotel.management.mapper.NotificationMapper;
import com.hotel.management.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知服务实现类
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Override
    public void createNotification(Long userId, String type, Long orderId, Long propertyId, String message) {
        try {
            if (userId == null) {
                logger.warn("创建通知失败：userId为空");
                return;
            }
            
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType(type);
            notification.setOrderId(orderId);
            notification.setPropertyId(propertyId);
            notification.setMessage(message);
            notification.setIsRead(0); // 未读
            notification.setCreatedAt(LocalDateTime.now());
            
            boolean saved = this.save(notification);
            if (saved) {
                logger.info("通知创建成功：userId={}, type={}, orderId={}, message={}", userId, type, orderId, message);
            } else {
                logger.error("通知创建失败：保存返回false，userId={}, type={}, orderId={}", userId, type, orderId);
            }
        } catch (Exception e) {
            logger.error("创建通知异常：userId={}, type={}, orderId={}, error={}", userId, type, orderId, e.getMessage(), e);
            throw new RuntimeException("创建通知失败：" + e.getMessage(), e);
        }
    }

    @Override
    public long getUnreadCount(Long userId) {
        QueryWrapper<Notification> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                    .eq("is_read", 0);
        return this.count(queryWrapper);
    }

    @Override
    public List<Notification> getUserNotifications(Long userId, Integer limit) {
        QueryWrapper<Notification> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                    .orderByDesc("created_at");
        
        if (limit != null && limit > 0) {
            queryWrapper.last("LIMIT " + limit);
        }
        
        return this.list(queryWrapper);
    }

    @Override
    public boolean markAsRead(Long notificationId, Long userId) {
        UpdateWrapper<Notification> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", notificationId)
                     .eq("user_id", userId)
                     .set("is_read", 1);
        return this.update(updateWrapper);
    }

    @Override
    public boolean markAllAsRead(Long userId) {
        UpdateWrapper<Notification> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("user_id", userId)
                     .eq("is_read", 0)
                     .set("is_read", 1);
        return this.update(updateWrapper);
    }
    
    @Override
    public void createNotification(Notification notification) {
        try {
            if (notification.getUserId() == null) {
                logger.warn("创建通知失败：userId为空");
                return;
            }
            
            boolean saved = this.save(notification);
            if (saved) {
                logger.info("通知创建成功：userId={}, type={}, message={}", 
                           notification.getUserId(), notification.getType(), notification.getMessage());
            } else {
                logger.error("通知创建失败：保存返回false，userId={}, type={}, message={}", 
                            notification.getUserId(), notification.getType(), notification.getMessage());
            }
        } catch (Exception e) {
            logger.error("创建通知异常：userId={}, type={}, message={}, error={}", 
                        notification.getUserId(), notification.getType(), notification.getMessage(), e.getMessage(), e);
            throw new RuntimeException("创建通知失败：" + e.getMessage(), e);
        }
    }
}
