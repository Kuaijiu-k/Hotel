package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hotel.management.common.Result;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.User;
import com.hotel.management.service.PropertyService;
import com.hotel.management.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 管理员用户控制器
 */
@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private PropertyService propertyService;

    /**
     * 查询用户列表（分页）
     */
    @GetMapping("/users")
    public Result<IPage<User>> getUserList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) Integer status) {
        
        Page<User> userPage = new Page<>(page, pageSize);
        return Result.success(userService.getUserList(userPage, username, role, status));
    }

    /**
     * 创建用户
     */
    @PostMapping("/users")
    public Result<User> createUser(@RequestBody User user) {
        try {
            // 检查用户名是否已存在
            User existingUser = userService.getUserByUsername(user.getUsername());
            if (existingUser != null) {
                return Result.error("用户名已存在");
            }
            
            // 设置默认值
            if (user.getStatus() == null) {
                user.setStatus(1); // 默认激活
            }
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            
            // 保存用户
            boolean success = userService.save(user);
            if (success) {
                // 清除密码信息
                user.setPassword(null);
                return Result.success(user, "创建成功");
            } else {
                return Result.error("创建失败");
            }
        } catch (Exception e) {
            return Result.error("创建用户失败：" + e.getMessage());
        }
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/users/{id}")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody User user) {
        try {
            User existingUser = userService.getById(id);
            if (existingUser == null) {
                return Result.error("用户不存在");
            }
            
            // 如果修改了用户名，检查是否重复
            if (user.getUsername() != null && !user.getUsername().equals(existingUser.getUsername())) {
                User duplicateUser = userService.getUserByUsername(user.getUsername());
                if (duplicateUser != null) {
                    return Result.error("用户名已存在");
                }
            }
            
            // 更新用户信息
            user.setId(id);
            user.setUpdatedAt(LocalDateTime.now());
            // 如果没有修改密码，保持原密码
            if (user.getPassword() == null || user.getPassword().isEmpty()) {
                user.setPassword(existingUser.getPassword());
            }
            
            boolean success = userService.updateById(user);
            if (success) {
                return Result.success("更新成功");
            } else {
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新用户失败：" + e.getMessage());
        }
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/users/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        try {
            boolean success = userService.removeById(id);
            if (success) {
                return Result.success("删除成功");
            } else {
                return Result.error("删除失败");
            }
        } catch (Exception e) {
            return Result.error("删除用户失败：" + e.getMessage());
        }
    }

    /**
     * 修改用户状态
     */
    @PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody StatusRequest statusRequest) {
        boolean success = userService.updateUserStatus(id, statusRequest.getStatus());
        if (success) {
            return Result.success();
        } else {
            return Result.error("修改失败");
        }
    }

    /**
     * 查询所有房源（分页）
     */
    @GetMapping("/properties")
    public Result<IPage<Property>> getPropertyList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer status) {
        IPage<Property> propertyPage = propertyService.getPropertyPage(page, pageSize, name, city, status, null, null, null, null);
        return Result.success(propertyPage);
    }

    /**
     * 审核房源状态
     */
    @PutMapping("/properties/{id}/status")
    public Result updatePropertyStatus(
            @PathVariable Long id,
            @RequestBody PropertyStatusRequest request) {
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        property.setStatus(request.getStatus());
        property.setUpdatedAt(LocalDateTime.now());
        boolean success = propertyService.updateById(property);
        
        return success ? Result.success("审核成功") : Result.error("审核失败");
    }

    /**
     * 状态请求类
     */
    private static class StatusRequest {
        private Integer status;

        // getter和setter方法
        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }
    }

    /**
     * 房源状态请求类
     */
    private static class PropertyStatusRequest {
        private Integer status;

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }
    }
}