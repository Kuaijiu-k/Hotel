package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hotel.management.common.Result;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.PropertyAvailabilityCalendar;
import com.hotel.management.entity.PropertyPriceCalendar;
import com.hotel.management.entity.User;
import com.hotel.management.service.PropertyService;
import com.hotel.management.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 房源管理控制器
 */
@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    @Autowired
    private PropertyService propertyService;

    @Autowired
    private UserService userService;

    @Autowired
    private com.hotel.management.service.NotificationService notificationService;

    /**
     * 分页查询房源列表
     * 管理员：查看所有房源
     * 房东：只查看自己的房源
     * 用户：查看所有已上线的房源
     */
    @GetMapping
    public Result<IPage<Property>> getPropertyList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) java.math.BigDecimal minPrice,
            @RequestParam(required = false) java.math.BigDecimal maxPrice,
            HttpServletRequest request) {
        
        // 获取当前用户ID和角色
        Long userId = getUserIdFromToken(request);
        Integer userRole = getUserRoleFromToken(request);
        
        // 根据角色过滤数据
        Long landlordId = null;
        if (userRole != null && userRole == 3) {
            // 房东：只查看自己的房源
            landlordId = userId;
        } else if (userRole != null && userRole == 2) {
            // 普通用户：只查看已上线的房源
            status = 1;
        }
        // 管理员（role=1）可以查看所有
        
        IPage<Property> propertyPage = propertyService.getPropertyPage(page, pageSize, name, city, status, landlordId, minCapacity, minPrice, maxPrice);
        return Result.success(propertyPage);
    }

    /**
     * 获取房源详情
     */
    @GetMapping("/{id}")
    public Result<Property> getPropertyDetail(@PathVariable Long id) {
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 关联查询房东信息
        if (property.getLandlordId() != null) {
            User landlord = userService.getById(property.getLandlordId());
            if (landlord != null) {
                property.setLandlordName(landlord.getName());
                property.setLandlordPhone(landlord.getPhone());
            }
        }
        
        return Result.success(property);
    }

    /**
     * 获取热门民宿（按评分排序）
     */
    @GetMapping("/hot")
    public Result<List<Property>> getHotProperties(
            @RequestParam(defaultValue = "6") Integer limit,
            @RequestParam(required = false) String city) {
        List<Property> hotProperties = propertyService.getHotProperties(limit, city);
        return Result.success(hotProperties);
    }

    /**
     * 获取附近民宿（根据用户位置）
     */
    @GetMapping("/nearby")
    public Result<List<Property>> getNearbyProperties(
            @RequestParam(defaultValue = "6") Integer limit,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        // 如果有城市参数，按城市筛选；否则返回热门民宿
        List<Property> nearbyProperties = propertyService.getNearbyProperties(limit, city);
        return Result.success(nearbyProperties);
    }

    /**
     * 创建房源（房东权限）
     */
    @PostMapping
    public Result createProperty(@RequestBody Property property, HttpServletRequest request) {
        // 从 mock token 获取当前用户ID
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        property.setLandlordId(userId);
        property.setStatus(0); // 默认待审核
        property.setCreatedAt(LocalDateTime.now());
        property.setUpdatedAt(LocalDateTime.now());
        
        boolean success = propertyService.save(property);
        if (success) {
            // 发送审核通知给所有管理员
            sendPropertyReviewNotification(property, userId);
            
            return Result.success(property, "房源创建成功，等待审核");
        }
        return Result.error("房源创建失败");
    }

    /**
     * 更新房源
     */
    @PutMapping("/{id}")
    public Result updateProperty(@PathVariable Long id, @RequestBody Property property, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 验证是否为房东
        Property existingProperty = propertyService.getById(id);
        if (existingProperty == null) {
            return Result.error("房源不存在");
        }
        if (!existingProperty.getLandlordId().equals(userId)) {
            return Result.error(403, "无权操作");
        }
        
        property.setId(id);
        property.setUpdatedAt(LocalDateTime.now());
        boolean success = propertyService.updateById(property);
        
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除房源
     */
    @DeleteMapping("/{id}")
    public Result deleteProperty(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 获取用户角色
        Integer userRole = getUserRoleFromToken(request);
        if (userRole == null) {
            return Result.error(401, "用户角色获取失败");
        }
        
        // 验证权限 - 只有房东可以删除自己的房源，管理员不能删除房源
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 只有房东可以删除自己的房源，管理员不能删除房源
        if (userRole == 1) { // 1-管理员
            return Result.error(403, "管理员不能删除房源");
        }
        
        if (userRole != 3 || !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权操作");
        }
        
        // 检查房源状态，根据不同状态提供不同提示
        if (property.getStatus() == 0) { // 0-待审核
            return Result.error("该房源未完成审核，请稍等");
        } else if (property.getStatus() != 2) { // 2-已下线
            return Result.error("房源未下线，当前不能删除该房源");
        }
        
        // 执行删除操作
        boolean success = propertyService.deletePropertyWithRelatedData(id, userId, userRole);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }
    
    /**
     * 下线房源
     */
    @PutMapping("/{id}/offline")
    public Result offlineProperty(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 获取用户角色
        Integer userRole = getUserRoleFromToken(request);
        if (userRole == null) {
            return Result.error(401, "用户角色获取失败");
        }
        
        // 验证权限 - 只有管理员和房东可以下线房源
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 管理员可以下线任何房源，房东只能下线自己的房源
        if (userRole != 1 && !property.getLandlordId().equals(userId)) { // 1-管理员，3-房东
            return Result.error(403, "无权操作");
        }
        
        // 检查是否有未完成的订单
        boolean hasUnfinishedOrders = propertyService.hasUnfinishedOrders(id);
        if (hasUnfinishedOrders) {
            return Result.error("存在未完成的订单，当前不能下线该房源");
        }
        
        // 执行下线操作
        boolean success = propertyService.offlineProperty(id, userId, userRole);
        if (success) {
            return Result.success("房源已下线");
        } else {
            return Result.error("下线失败");
        }
    }

    /**
     * 获取价格日历
     */
    @GetMapping("/{id}/prices")
    public Result<List<PropertyPriceCalendar>> getPriceCalendar(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        List<PropertyPriceCalendar> priceList = propertyService.getPriceCalendar(id, startDate, endDate);
        return Result.success(priceList);
    }

    /**
     * 批量设置价格
     */
    @PostMapping("/{id}/prices")
    public Result batchSetPrices(
            @PathVariable Long id,
            @RequestBody List<PropertyPriceCalendar> priceList,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 获取用户角色
        Integer userRole = getUserRoleFromToken(request);
        if (userRole == null) {
            return Result.error(401, "用户角色获取失败");
        }
        
        // 验证权限 - 只有房东可以设置价格
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        if (userRole == 1) { // 1-管理员
            return Result.error(403, "管理员不能设置价格");
        }
        
        if (userRole != 3 || !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权操作");
        }
        
        boolean success = propertyService.batchSetPrices(id, priceList);
        return success ? Result.success("设置成功") : Result.error("设置失败");
    }

    /**
     * 获取房态日历
     */
    @GetMapping("/{id}/availability")
    public Result<List<PropertyAvailabilityCalendar>> getAvailabilityCalendar(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        List<PropertyAvailabilityCalendar> availabilityList = propertyService.getAvailabilityCalendar(id, startDate, endDate);
        return Result.success(availabilityList);
    }

    /**
     * 批量设置房态
     */
    @PostMapping("/{id}/availability")
    public Result batchSetAvailability(
            @PathVariable Long id,
            @RequestBody List<PropertyAvailabilityCalendar> availabilityList,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 获取用户角色
        Integer userRole = getUserRoleFromToken(request);
        if (userRole == null) {
            return Result.error(401, "用户角色获取失败");
        }
        
        // 验证权限 - 只有房东可以设置房态
        Property property = propertyService.getById(id);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        if (userRole == 1) { // 1-管理员
            return Result.error(403, "管理员不能设置房态");
        }
        
        if (userRole != 3 || !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权操作");
        }
        
        boolean success = propertyService.batchSetAvailability(id, availabilityList);
        return success ? Result.success("设置成功") : Result.error("设置失败");
    }

    /**
     * 从请求中获取用户ID（解析mock token）
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        // 从Authorization头获取token
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        
        // 提取token
        String token = authorizationHeader.substring(7); // 去除"Bearer "前缀
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return null;
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            return Long.parseLong(userIdStr);
        } catch (NumberFormatException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 从请求中获取用户角色（查询数据库）
     */
    /**
     * 发送房源审核通知给管理员
     */
    private void sendPropertyReviewNotification(Property property, Long landlordId) {
        try {
            // 获取所有管理员
            java.util.List<com.hotel.management.entity.User> admins = userService.getUsersByRole(1); // 角色1是管理员
            
            for (com.hotel.management.entity.User admin : admins) {
                com.hotel.management.entity.Notification notification = new com.hotel.management.entity.Notification();
                notification.setUserId(admin.getId());
                notification.setType("PROPERTY_REVIEW");
                notification.setMessage("房东提交了一个新房源需要审核：" + property.getName() + " (ID: " + property.getId() + ")");
                notification.setOrderId(null); // 暂时设为null，因为我们不需要关联特定订单
                notification.setPropertyId(property.getId());
                notification.setIsRead(0); // 0表示未读
                notification.setCreatedAt(java.time.LocalDateTime.now());
                
                notificationService.createNotification(notification);
            }
        } catch (Exception e) {
            // 记录日志，但不影响主要流程
            e.printStackTrace();
        }
    }
    
    private Integer getUserRoleFromToken(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return null;
        }
        
        try {
            com.hotel.management.entity.User user = userService.getById(userId);
            return user != null ? user.getRole() : null;
        } catch (Exception e) {
            return null;
        }
    }
}