package com.hotel.management.controller;

import com.hotel.management.annotation.AuditLog;
import com.hotel.management.common.Result;
import com.hotel.management.entity.User;
import com.hotel.management.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 获取当前用户信息
     */
    @GetMapping("/profile")
    public Result<User> getProfile(HttpServletRequest request) {
        // 从Authorization头获取token
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Result.error(401, "未授权，请登录");
        }
        
        // 提取token
        String token = authorizationHeader.substring(7); // 去除"Bearer "前缀
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return Result.error(401, "无效的token格式");
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            Long userId = Long.parseLong(userIdStr);
            
            // 查询用户信息
            User user = userService.getById(userId);
            if (user == null) {
                return Result.notFound();
            }
            
            // 清除密码信息
            user.setPassword(null);
            
            return Result.success(user);
        } catch (NumberFormatException e) {
            return Result.error(401, "无效的用户ID");
        } catch (Exception e) {
            return Result.error(500, "获取用户信息失败");
        }
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/profile")
    @AuditLog(operationType = "UPDATE", operationModule = "USER", operationDesc = "更新用户个人信息")
    public Result<Void> updateProfile(@RequestBody User user, HttpServletRequest request) {
        // 从Mock Token中获取用户ID
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Result.error(401, "未授权，请登录");
        }
        
        // 提取token
        String token = authorizationHeader.substring(7);
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return Result.error(401, "无效的token格式");
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            Long userId = Long.parseLong(userIdStr);
            
            // 更新用户信息
            boolean success = userService.updateUserInfo(userId, user);
            if (success) {
                return Result.success();
            } else {
                return Result.error("更新失败");
            }
        } catch (NumberFormatException e) {
            return Result.error(401, "无效的用户ID");
        } catch (Exception e) {
            return Result.error(500, "更新用户信息失败");
        }
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    @AuditLog(operationType = "UPDATE", operationModule = "USER", operationDesc = "用户修改密码")
    public Result<Void> changePassword(@RequestBody PasswordRequest passwordRequest, HttpServletRequest request) {
        // 从Mock Token中获取用户ID
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Result.error(401, "未授权，请登录");
        }
        
        // 提取token
        String token = authorizationHeader.substring(7);
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return Result.error(401, "无效的token格式");
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            Long userId = Long.parseLong(userIdStr);
            
            // 修改密码
            boolean success = userService.changePassword(userId, passwordRequest.getOldPassword(), passwordRequest.getNewPassword());
            if (success) {
                return Result.success();
            } else {
                return Result.error("旧密码错误");
            }
        } catch (NumberFormatException e) {
            return Result.error(401, "无效的用户ID");
        } catch (Exception e) {
            return Result.error(500, "修改密码失败");
        }
    }

    /**
     * 更新用户头像
     */
    @PutMapping("/avatar")
    @AuditLog(operationType = "UPDATE", operationModule = "USER", operationDesc = "更新用户头像")
    public Result<Void> updateAvatar(@RequestBody AvatarRequest avatarRequest, HttpServletRequest request) {
        // 从 Mock Token 中获取用户ID
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Result.error(401, "未授权，请登录");
        }
        
        String token = authorizationHeader.substring(7);
        
        try {
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return Result.error(401, "无效的token格式");
            }
            
            Long userId = Long.parseLong(tokenParts[2]);
            
            // 更新头像
            User user = new User();
            user.setAvatar(avatarRequest.getAvatar());
            boolean success = userService.updateUserInfo(userId, user);
            
            if (success) {
                return Result.success();
            } else {
                return Result.error("头像更新失败");
            }
        } catch (Exception e) {
            return Result.error(500, "头像更新失败: " + e.getMessage());
        }
    }

    /**
     * 密码请求类
     */
    private static class PasswordRequest {
        private String oldPassword;
        private String newPassword;

        // getter和setter方法
        public String getOldPassword() {
            return oldPassword;
        }

        public void setOldPassword(String oldPassword) {
            this.oldPassword = oldPassword;
        }

        public String getNewPassword() {
            return newPassword;
        }

        public void setNewPassword(String newPassword) {
            this.newPassword = newPassword;
        }
    }

    /**
     * 头像请求类
     */
    private static class AvatarRequest {
        private String avatar;

        public String getAvatar() {
            return avatar;
        }

        public void setAvatar(String avatar) {
            this.avatar = avatar;
        }
    }
}