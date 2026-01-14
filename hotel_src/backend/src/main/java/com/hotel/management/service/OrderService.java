package com.hotel.management.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Order;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 订单服务接口
 */
public interface OrderService extends IService<Order> {
    /**
     * 创建订单（包含房态校验和价格计算）
     */
    Order createOrder(Order order) throws Exception;

    /**
     * 分页查询订单列表
     */
    IPage<Order> getOrderPage(Integer page, Integer pageSize, Long userId, Integer status, Integer userRole);

    /**
     * 更新订单状态
     */
    boolean updateOrderStatus(Long orderId, Integer newStatus, Long operatorId, Integer operatorType, String remark);

    /**
     * 取消订单
     */
    boolean cancelOrder(Long orderId, Long userId, String reason);

    /**
     * 申请退款（用户）
     * 状态从 1(已支付) 或 2(已确认) 改为 5(已退款)
     */
    boolean refundOrder(Long orderId, Long userId, String reason) throws Exception;

    /**
     * 计算订单价格
     */
    Map<String, Object> calculateOrderPrice(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate);

    /**
     * 校验房态是否可用
     */
    boolean checkAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate);

    /**
     * 锁定房态库存
     */
    boolean lockAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate);

    /**
     * 释放房态库存
     */
    boolean releaseAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate);

    /**
     * 确认订单（房东/管理员）
     * 状态从 1(已支付) 改为 2(已确认)
     */
    boolean confirmOrder(Long orderId, Long operatorId, Integer operatorRole) throws Exception;

    /**
     * 完成订单（房东/管理员）
     * 状态从 2(已确认) 改为 4(已完成)
     */
    boolean completeOrder(Long orderId, Long operatorId, Integer operatorRole) throws Exception;

    /**
     * 根据用户ID获取订单列表
     * @param userId 用户ID
     * @return 订单列表
     */
    List<Order> getOrdersByUserId(Long userId);
}