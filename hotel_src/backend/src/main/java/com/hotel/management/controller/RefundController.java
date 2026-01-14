package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.entity.Refund;
import com.hotel.management.service.RefundService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 退款管理控制器
 */
@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    @Autowired
    private RefundService refundService;

    /**
     * 申请退款
     */
    @PostMapping
    public Result applyRefund(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Long orderId = Long.parseLong(params.get("orderId").toString());
        String reason = (String) params.get("reason");
        BigDecimal refundAmount = new BigDecimal(params.get("refundAmount").toString());

        try {
            Refund refund = refundService.applyRefund(orderId, userId, reason, refundAmount);
            return Result.success(refund, "退款申请提交成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 处理退款（管理员）
     */
    @PutMapping("/{id}")
    public Result processRefund(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Integer status = (Integer) params.get("status");
        String remark = (String) params.get("remark");

        boolean success = refundService.processRefund(id, status, remark);
        return success ? Result.success("退款处理成功") : Result.error("退款处理失败");
    }

    /**
     * 根据订单ID查询退款记录
     */
    @GetMapping("/order/{orderId}")
    public Result<Refund> getRefundByOrderId(@PathVariable Long orderId, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Refund refund = refundService.getByOrderId(orderId);
        if (refund == null) {
            return Result.error("未找到退款记录");
        }

        return Result.success(refund);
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
}
