package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Payment;
import com.hotel.management.service.NotificationService;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PaymentService;
import com.hotel.management.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * 支付管理控制器
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderService orderService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private JwtUtils jwtUtils;

    /**
     * 创建支付记录
     */
    @PostMapping
    public Result createPayment(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        try {
            Long orderId = Long.parseLong(params.get("orderId").toString());
            Integer paymentMethod = Integer.parseInt(params.get("paymentMethod").toString());

            // 验证支付方式
            if (paymentMethod < 1 || paymentMethod > 3) {
                return Result.error("不支持的支付方式");
            }

            // 获取订单信息
            Order order = orderService.getById(orderId);
            if (order == null) {
                return Result.error("订单不存在");
            }
            if (!order.getUserId().equals(userId)) {
                return Result.error(403, "无权操作该订单");
            }
            if (order.getStatus() != 0) {
                return Result.error("订单状态不正确，当前状态：" + getStatusText(order.getStatus()));
            }

            // 检查是否已经有未完成的支付记录
            Payment existingPayment = paymentService.getByOrderId(orderId);
            if (existingPayment != null && existingPayment.getPaymentStatus() == 0) {
                // 返回现有的支付记录
                return Result.success(existingPayment, "支付记录已存在");
            }

            // 创建支付记录
            Payment payment = new Payment();
            payment.setPaymentNo("PAY" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            payment.setOrderId(orderId);
            payment.setUserId(userId);
            payment.setAmount(order.getTotalAmount());
            payment.setPaymentMethod(paymentMethod);
            payment.setPaymentStatus(0); // 待支付
            payment.setCreatedAt(LocalDateTime.now());
            payment.setUpdatedAt(LocalDateTime.now());

            boolean saved = paymentService.save(payment);
            if (!saved) {
                return Result.error("支付记录创建失败");
            }

            return Result.success(payment, "支付记录创建成功");
        } catch (NumberFormatException e) {
            return Result.error("参数格式错误");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("创建支付记录失败：" + e.getMessage());
        }
    }

    /**
     * 支付回调处理（模拟）
     */
    @PostMapping("/{id}/notify")
    public Result paymentNotify(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        try {
            Payment payment = paymentService.getById(id);
            if (payment == null) {
                return Result.error("支付记录不存在");
            }

            // 检查支付状态
            if (payment.getPaymentStatus() == 1) {
                return Result.error("该支付记录已完成，请勿重复支付");
            }

            // 模拟支付成功
            payment.setPaymentStatus(1);
            payment.setTransactionId("TXN" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
            payment.setPaymentTime(LocalDateTime.now());
            payment.setUpdatedAt(LocalDateTime.now());
            
            boolean updated = paymentService.updateById(payment);
            if (!updated) {
                return Result.error("更新支付状态失败");
            }

            // 更新订单状态为已支付
            try {
                orderService.updateOrderStatus(payment.getOrderId(), 1, payment.getUserId(), 1, "支付成功");
                
                // 获取订单信息，给房东发送通知
                Order order = orderService.getById(payment.getOrderId());
                if (order != null && order.getLandlordId() != null) {
                    String message = String.format(
                        "您有一个新的订单已支付，订单号：%s，金额：￥%s",
                        order.getOrderNo(),
                        order.getTotalAmount()
                    );
                    notificationService.createNotification(
                        order.getLandlordId(),
                        "payment",
                        order.getId(),
                        order.getPropertyId(),
                        message
                    );
                }
            } catch (Exception e) {
                e.printStackTrace();
                return Result.error("更新订单状态失败：" + e.getMessage());
            }

            return Result.success(payment, "支付成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("支付失败：" + e.getMessage());
        }
    }

    /**
     * 查询支付状态
     */
    @GetMapping("/status/{orderId}")
    public Result getPaymentStatus(@PathVariable Long orderId, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        try {
            // 验证订单权限
            Order order = orderService.getById(orderId);
            if (order == null) {
                return Result.error("订单不存在");
            }
            if (!order.getUserId().equals(userId)) {
                return Result.error(403, "无权查看该订单的支付信息");
            }

            Payment payment = paymentService.getByOrderId(orderId);
            if (payment == null) {
                return Result.success(null, "暂无支付记录");
            }

            return Result.success(payment);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("查询支付状态失败：" + e.getMessage());
        }
    }
    
    /**
     * 获取订单状态文本
     */
    private String getStatusText(int status) {
        switch (status) {
            case 0: return "待支付";
            case 1: return "已支付";
            case 2: return "已确认";
            case 3: return "已取消";
            case 4: return "已完成";
            case 5: return "已退款";
            default: return "未知";
        }
    }

    /**
     * 从请求中获取用户ID
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        
        String token = authorizationHeader.substring(7);
        
        try {
            // 尝试使用JWT解析
            return jwtUtils.getUserIdFromToken(token);
        } catch (Exception e) {
            // 如果JWT解析失败，尝试mock token
            try {
                String[] tokenParts = token.split("-");
                if (tokenParts.length >= 3 && tokenParts[0].equals("mock") && tokenParts[1].equals("token")) {
                    return Long.parseLong(tokenParts[2]);
                }
            } catch (Exception ex) {
                // 忽略
            }
            return null;
        }
    }
}
