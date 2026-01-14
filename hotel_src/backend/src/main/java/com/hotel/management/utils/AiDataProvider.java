package com.hotel.management.utils;

import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PropertyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI数据提供器
 * 根据用户意图查询数据库并返回结构化数据
 */
@Component
@Slf4j
public class AiDataProvider {

    @Autowired
    private OrderService orderService;

    @Autowired
    private PropertyService propertyService;

    /**
     * 根据用户ID和意图类型获取数据
     * @param userId 用户ID
     * @param intentType 意图类型
     * @param question 原始问题（可能用于参数提取）
     * @return 结构化数据
     */
    public Map<String, Object> getDataByIntent(Long userId, UserIntentDetector.IntentType intentType, String question) {
        Map<String, Object> data = new HashMap<>();

        switch (intentType) {
            case BOOKING_INFO:
                // 获取用户的订单信息
                List<Order> orders = orderService.getOrdersByUserId(userId);
                data.put("orders", orders);
                break;
            case PROPERTY_INFO:
                // 获取房源信息
                List<Property> properties = propertyService.getAllProperties();
                data.put("properties", properties);
                break;
            default:
                // 对于其他意图类型，返回空数据
                break;
        }

        return data;
    }

    /**
     * 获取用户的订单信息
     * @param userId 用户ID
     * @return 订单信息列表
     */
    public List<Order> getUserOrders(Long userId) {
        try {
            return orderService.getOrdersByUserId(userId);
        } catch (Exception e) {
            log.error("查询用户订单信息失败，用户ID: {}", userId, e);
            return null;
        }
    }

    /**
     * 获取房源信息
     * @return 房源信息列表
     */
    public List<Property> getAllProperties() {
        try {
            return propertyService.getAllProperties();
        } catch (Exception e) {
            log.error("查询房源信息失败", e);
            return null;
        }
    }

    /**
     * 根据房源ID获取房源信息
     * @param propertyId 房源ID
     * @return 房源信息
     */
    public Property getPropertyById(Long propertyId) {
        try {
            return propertyService.getPropertyById(propertyId);
        } catch (Exception e) {
            log.error("查询房源信息失败，房源ID: {}", propertyId, e);
            return null;
        }
    }
}