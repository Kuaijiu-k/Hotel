package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.entity.Notification;
import com.hotel.management.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通知管理控制器
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        long count = notificationService.getUnreadCount(userId);
        return Result.success(count);
    }

    /**
     * 获取通知列表
     */
    @GetMapping
    public Result<Map<String, Object>> getNotifications(
            @RequestParam(required = false, defaultValue = "20") Integer limit,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        List<Notification> notifications = notificationService.getUserNotifications(userId, limit);
        long unreadCount = notificationService.getUnreadCount(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", notifications);
        result.put("unreadCount", unreadCount);
        return Result.success(result);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/{id}/read")
    public Result markAsRead(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        boolean success = notificationService.markAsRead(id, userId);
        return success ? Result.success("标记成功") : Result.error("标记失败");
    }

    /**
     * 标记所有通知为已读
     */
    @PutMapping("/read-all")
    public Result markAllAsRead(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        boolean success = notificationService.markAllAsRead(userId);
        return success ? Result.success("全部已读") : Result.error("操作失败");
    }

    /**
     * 从请求中获取用户ID（解析mock token）
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }

        String token = authorizationHeader.substring(7);

        try {
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return null;
            }

            String userIdStr = tokenParts[2];
            return Long.parseLong(userIdStr);
        } catch (Exception e) {
            return null;
        }
    }
}
