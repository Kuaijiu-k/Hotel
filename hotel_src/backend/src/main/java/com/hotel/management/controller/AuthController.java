package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.entity.User;
import com.hotel.management.exception.BusinessException;
import com.hotel.management.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<User> register(@RequestBody User user) {
        try {
            // 验证必填字段
            if (user.getUsername() == null || user.getUsername().isEmpty()) {
                throw new BusinessException("用户名不能为空");
            }
            if (user.getPassword() == null || user.getPassword().isEmpty()) {
                throw new BusinessException("密码不能为空");
            }
            
            // 调用服务层注册用户
            User registeredUser = userService.register(user);
            return Result.success(registeredUser);
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody Map<String, String> loginMap) {
        try {
            // 1. 从loginMap获取username和password
            String username = loginMap.get("username");
            String password = loginMap.get("password");
            
            // 2. 参数验证（非空检查）
            if (username == null || username.isEmpty()) {
                throw new BusinessException(1001, "用户名不能为空");
            }
            if (password == null || password.isEmpty()) {
                throw new BusinessException(1002, "密码不能为空");
            }
            
            // 3. 查询用户信息
            User user = userService.getUserByUsername(username);
            
            // 4. 验证用户存在、状态正常、密码正确
            if (user == null) {
                throw new BusinessException(1003, "用户不存在");
            }
            
            // 检查用户状态（1=启用，0=禁用）
            if (user.getStatus() != User.Status.ENABLED) {
                throw new BusinessException(1004, "用户已被禁用");
            }
            
            // 手动验证密码（暂时直接比较明文）
            if (!password.equals(user.getPassword())) {
                throw new BusinessException(1005, "密码错误");
            }
            
            // 5. 生成token并返回响应
            String timestamp = String.valueOf(System.currentTimeMillis());
            String token = "mock-token-" + user.getId() + "-" + timestamp;
            
            // 返回用户信息时清除密码字段
            user.setPassword(null);
            
            // 构建响应
            LoginResponse response = new LoginResponse();
            response.setToken(token);
            response.setUser(user);
            
            return Result.success(response);
        } catch (BusinessException e) {
            return Result.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "登录失败：" + e.getMessage());
        }
    }
    
    /**
     * 登录响应类
     */
    public static class LoginResponse {
        private String token;
        private User user;

        // 无参构造函数
        public LoginResponse() {
        }

        // getter和setter方法
        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public User getUser() {
            return user;
        }

        public void setUser(User user) {
            this.user = user;
        }
    }
}