package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.management.annotation.AuditLog;
import com.hotel.management.common.Result;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.User;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PropertyService;
import com.hotel.management.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单管理控制器
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserService userService;

    @Autowired
    private PropertyService propertyService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 创建订单
     */
    @PostMapping
    @AuditLog(operationType = "CREATE", operationModule = "ORDER", operationDesc = "用户创建订单")
    public Result createOrder(@RequestBody Order order, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        order.setUserId(userId);

        try {
            Order createdOrder = orderService.createOrder(order);
            return Result.success(createdOrder, "订单创建成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询订单列表
     */
    @GetMapping
    public Result<IPage<Order>> getOrderList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取用户角色
        User user = userService.getById(userId);
        Integer userRole = user != null ? user.getRole() : 2;

        IPage<Order> orderPage = orderService.getOrderPage(page, pageSize, userId, status, userRole);
        
        // 补充订单列表中每个订单的房源信息（包括图片）
        List<Order> orders = orderPage.getRecords();
        for (Order order : orders) {
            // 关联查询房源信息
            if (order.getPropertyId() != null) {
                Property property = propertyService.getById(order.getPropertyId());
                if (property != null) {
                    order.setPropertyName(property.getName());
                    order.setPropertyCity(property.getCity());
                    order.setPropertyAddress(property.getAddress());
                    // 解析JSON格式的图片数据
                    if (property.getImages() != null && !property.getImages().isEmpty()) {
                        try {
                            List<String> imageList = objectMapper.readValue(
                                property.getImages(),
                                new TypeReference<List<String>>(){}
                            );
                            order.setPropertyImages(imageList.toArray(new String[0]));
                        } catch (Exception e) {
                            // 如果JSON解析失败，尝试使用逗号分割（兼容旧数据）
                            order.setPropertyImages(property.getImages().split(","));
                        }
                    }
                }
            }
        }
        
        return Result.success(orderPage);
    }

    /**
     * 获取订单统计数据
     */
    @GetMapping("/statistics")
    public Result getOrderStatistics(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取用户角色
        User user = userService.getById(userId);
        Integer userRole = user != null ? user.getRole() : 2;

        Map<String, Object> statistics = new HashMap<>();
        statistics.put("总订单数", 0);
        statistics.put("待支付", 0);
        statistics.put("已完成", 0);
        
        return Result.success(statistics);
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{id}")
    public Result<Order> getOrderDetail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Order order = orderService.getById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 权限校验
        User user = userService.getById(userId);
        Integer userRole = user.getRole();
        
        if (userRole == 1) {
            // 管理员：可以查看所有订单
        } else if (userRole == 3) {
            // 房东：只能查看自己房源的订单
            if (order.getLandlordId() == null || !order.getLandlordId().equals(userId)) {
                return Result.error(403, "无权查看此订单");
            }
        } else {
            // 普通用户：只能查看自己的订单
            if (order.getUserId() == null || !order.getUserId().equals(userId)) {
                return Result.error(403, "无权查看此订单");
            }
        }

        // 关联查询创建订单用户信息
        if (order.getUserId() != null) {
            User createUser = userService.getById(order.getUserId());
            if (createUser != null) {
                order.setCreateUserName(createUser.getName());
                order.setCreateUserPhone(createUser.getPhone());
            }
        }
        
        // 关联查询房源信息
        if (order.getPropertyId() != null) {
            Property property = propertyService.getById(order.getPropertyId());
            if (property != null) {
                order.setPropertyName(property.getName());
                order.setPropertyCity(property.getCity());
                order.setPropertyAddress(property.getAddress());
                // 解析JSON格式的图片数据
                if (property.getImages() != null && !property.getImages().isEmpty()) {
                    try {
                        List<String> imageList = objectMapper.readValue(
                            property.getImages(),
                            new TypeReference<List<String>>(){}
                        );
                        order.setPropertyImages(imageList.toArray(new String[0]));
                    } catch (Exception e) {
                        // 如果JSON解析失败，尝试使用逗号分割（入容旧数据）
                        order.setPropertyImages(property.getImages().split(","));
                    }
                }
            }
        }

        return Result.success(order);
    }

    /**
     * 更新订单状态
     */
    @PutMapping("/{id}/status")
    public Result updateOrderStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Integer newStatus = (Integer) params.get("status");
        String remark = (String) params.get("remark");

        boolean success = orderService.updateOrderStatus(id, newStatus, userId, 2, remark);
        return success ? Result.success("状态更新成功") : Result.error("状态更新失败");
    }

    /**
     * 取消订单
     */
    @PostMapping("/{id}/cancel")
    @AuditLog(operationType = "UPDATE", operationModule = "ORDER", operationDesc = "用户取消订单")
    public Result cancelOrder(
            @PathVariable Long id,
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        String reason = params.get("reason");
        boolean success = orderService.cancelOrder(id, userId, reason);
        return success ? Result.success("订单取消成功") : Result.error("订单取消失败");
    }

    /**
     * 申请退款（用户）
     * 只有已支付和已确认状态可以退款
     */
    @PostMapping("/{id}/refund")
    @AuditLog(operationType = "CREATE", operationModule = "REFUND", operationDesc = "用户申请退款")
    public Result requestRefund(
            @PathVariable Long id,
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        String reason = params.get("reason");
        try {
            boolean success = orderService.refundOrder(id, userId, reason);
            return success ? Result.success("退款申请已提交") : Result.error("退款申请失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 确认订单（房东/管理员）
     * - 管理员：可确认所有订单
     * - 房东：只能确认自己房源的订单
     */
    @PutMapping("/{id}/confirm")
    @AuditLog(operationType = "UPDATE", operationModule = "ORDER", operationDesc = "房东/管理员确认订单")
    public Result confirmOrder(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取用户角色
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        Integer userRole = user.getRole();
        
        // 只有管理员和房东可以确认订单
        if (userRole != 1 && userRole != 3) {
            return Result.error(403, "无权限操作");
        }

        try {
            boolean success = orderService.confirmOrder(id, userId, userRole);
            return success ? Result.success("订单确认成功") : Result.error("订单确认失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完成订单/退租（房东/管理员）
     * - 管理员：可完成所有订单
     * - 房东：只能完成自己房源的订单
     */
    @PutMapping("/{id}/complete")
    @AuditLog(operationType = "UPDATE", operationModule = "ORDER", operationDesc = "房东/管理员完成订单")
    public Result completeOrder(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 获取用户角色
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        Integer userRole = user.getRole();
        
        // 只有管理员和房东可以完成订单
        if (userRole != 1 && userRole != 3) {
            return Result.error(403, "无权限操作");
        }

        try {
            boolean success = orderService.completeOrder(id, userId, userRole);
            return success ? Result.success("订单已完成") : Result.error("订单完成失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 计算订单价格
     */
    @GetMapping("/calculate-price")
    public Result<Map<String, Object>> calculatePrice(
            @RequestParam Long propertyId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkInDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkOutDate) {
        Map<String, Object> priceInfo = orderService.calculateOrderPrice(propertyId, checkInDate, checkOutDate);
        return Result.success(priceInfo);
    }

    /**
     * 校验房态是否可用
     */
    @GetMapping("/check-availability")
    public Result<Boolean> checkAvailability(
            @RequestParam Long propertyId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkInDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkOutDate) {
        boolean available = orderService.checkAvailability(propertyId, checkInDate, checkOutDate);
        return Result.success(available);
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
