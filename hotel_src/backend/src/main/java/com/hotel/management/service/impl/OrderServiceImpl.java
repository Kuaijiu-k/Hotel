package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.Notification;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.PropertyPriceCalendar;
import com.hotel.management.mapper.OrderMapper;
import com.hotel.management.service.NotificationService;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PropertyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 订单服务实现类
 */
@Service
@Slf4j
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    @Autowired
    private OrderMapper orderMapper;
    
    @Autowired
    private PropertyService propertyService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private com.hotel.management.mapper.PropertyAvailabilityCalendarMapper availabilityCalendarMapper;

    @Override
    @Transactional
    public Order createOrder(Order order) throws Exception {
        // 实现创建订单逻辑
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        
        // 检查房源在指定日期范围内是否可用
        if (order.getPropertyId() != null && order.getCheckInDate() != null && order.getCheckOutDate() != null) {
            boolean isAvailable = checkAvailability(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());
            if (!isAvailable) {
                throw new Exception("房源在指定日期范围内不可用或已满房");
            }
            
            // 锁定房源库存
            boolean locked = lockAvailability(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());
            if (!locked) {
                throw new Exception("锁定房源库存失败");
            }
        }
        
        // 如果订单号为空，则自动生成订单号
        if (order.getOrderNo() == null || order.getOrderNo().isEmpty()) {
            order.setOrderNo(generateOrderNo());
        }
        
        // 根据property_id获取房源信息，从中获取房东ID
        if (order.getPropertyId() != null) {
            Property property = propertyService.getById(order.getPropertyId());
            if (property != null) {
                order.setLandlordId(property.getLandlordId());
            }
        }
        
        // 计算入住总晚数
        if (order.getCheckInDate() != null && order.getCheckOutDate() != null) {
            long nights = order.getCheckInDate().until(order.getCheckOutDate()).getDays();
            order.setTotalNights((int) nights);
        }
        
        // 如果价格相关字段未设置，则计算订单价格
        if (order.getBaseAmount() == null || order.getTotalAmount() == null) {
            calculateAndUpdateOrderPrice(order);
        }
        
        this.save(order);
        return order;
    }
    
    /**
     * 生成订单号
     * 格式：ORD + 时间戳 + 随机数
     */
    private String generateOrderNo() {
        StringBuilder sb = new StringBuilder();
        sb.append("ORD");
        sb.append(System.currentTimeMillis());
        sb.append(String.format("%04d", (int)(Math.random() * 10000))); // 添加4位随机数避免冲突
        return sb.toString();
    }
    
    /**
     * 计算并更新订单价格
     */
    private void calculateAndUpdateOrderPrice(Order order) {
        if (order.getPropertyId() != null && order.getCheckInDate() != null && order.getCheckOutDate() != null) {
            try {
                // 从房源获取价格信息
                Property property = propertyService.getById(order.getPropertyId());
                if (property != null) {
                    // 获取日期范围内的价格日历
                    List<PropertyPriceCalendar> priceCalendars = 
                        propertyService.getPriceCalendar(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());
                    
                    BigDecimal totalBaseAmount = BigDecimal.ZERO;
                    
                    // 如果有具体的价格日历数据，按日计算；否则使用房源基础价格
                    if (priceCalendars != null && !priceCalendars.isEmpty()) {
                        for (PropertyPriceCalendar calendar : priceCalendars) {
                            totalBaseAmount = totalBaseAmount.add(calendar.getPrice());
                        }
                    } else {
                        // 使用房源的基础价格乘以天数
                        BigDecimal basePrice = property.getBasePrice();
                        if (basePrice != null) {
                            int nights = order.getTotalNights() != null ? order.getTotalNights() : 
                                (int) order.getCheckInDate().until(order.getCheckOutDate()).getDays();
                            totalBaseAmount = basePrice.multiply(BigDecimal.valueOf(nights));
                        }
                    }
                    
                    // 设置基础金额
                    order.setBaseAmount(totalBaseAmount);
                    
                    // 设置清洁费和服务费（如果未设置）
                    if (order.getCleaningFee() == null) {
                        order.setCleaningFee(property.getCleaningFee() != null ? property.getCleaningFee() : BigDecimal.ZERO);
                    }
                    if (order.getServiceFee() == null) {
                        order.setServiceFee(property.getServiceFee() != null ? property.getServiceFee() : BigDecimal.ZERO);
                    }
                    
                    // 计算总金额
                    BigDecimal totalAmount = totalBaseAmount.add(order.getCleaningFee()).add(order.getServiceFee());
                    order.setTotalAmount(totalAmount);
                }
            } catch (Exception e) {
                log.error("计算订单价格失败: ", e);
                // 如果计算失败，设置默认值
                order.setBaseAmount(BigDecimal.ZERO);
                order.setCleaningFee(BigDecimal.ZERO);
                order.setServiceFee(BigDecimal.ZERO);
                order.setTotalAmount(BigDecimal.ZERO);
            }
        }
    }

    @Override
    public IPage<Order> getOrderPage(Integer page, Integer pageSize, Long userId, Integer status, Integer userRole) {
        Page<Order> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Order> queryWrapper = new QueryWrapper<>();
        
        // 根据用户ID过滤（房东只能看到自己的房源订单，普通用户只能看到自己的订单）
        if (userRole != null && userRole == 3) { // 房东
            queryWrapper.eq("landlord_id", userId);
        } else if (userRole != null && userRole == 1) { // 管理员
            // 管理员可以看到所有订单，不需要额外的过滤条件
        } else { // 普通用户
            queryWrapper.eq("user_id", userId);
        }
        
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        
        queryWrapper.orderByDesc("created_at");
        return this.page(pageParam, queryWrapper);
    }

    @Override
    @Transactional
    public boolean updateOrderStatus(Long orderId, Integer newStatus, Long operatorId, Integer operatorType, String remark) {
        Order order = this.getById(orderId);
        if (order == null) {
            return false;
        }
        
        Integer oldStatus = order.getStatus();
        order.setStatus(newStatus);
        order.setUpdatedAt(LocalDateTime.now());
        
        boolean result = this.updateById(order);
        
        // 发送通知给用户，根据不同状态发送不同类型的通知
        if (result && order.getUserId() != null) {
            String message = "";
            String type = "status";
            
            if (newStatus == 1 && oldStatus == 0) { // 从待支付到已支付
                type = "payment";
                message = "您的订单已支付成功，等待房东确认。";
            } else if (newStatus == 2 && oldStatus == 1) { // 从已支付到已确认
                type = "confirm";
                message = "您的订单已确认，房东已接受预订。";
            } else if (newStatus == 4 && oldStatus == 2) { // 从已确认到已完成
                type = "complete";
                message = "您的订单已完成，感谢您选择我们的民宿！";
            } else if (newStatus == 3 && oldStatus == 0) { // 取消订单
                type = "cancel";
                message = "您的订单已取消。";
            } else if (newStatus == 5) { // 退款
                type = "refund";
                message = "您的订单退款申请已处理。";
            }
            
            if (!message.isEmpty()) {
                notificationService.createNotification(order.getUserId(), type, orderId, order.getPropertyId(), message);
            }
        }
        
        return result;
    }

    @Override
    @Transactional
    public boolean cancelOrder(Long orderId, Long userId, String reason) {
        Order order = this.getById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            return false;
        }
        
        // 只有待支付状态的订单才能取消
        if (order.getStatus() != 0) {
            return false;
        }
        
        order.setStatus(3); // 3-已取消
        order.setUpdatedAt(LocalDateTime.now());
        
        boolean result = this.updateById(order);
        
        // 如果订单取消成功，释放房源库存
        if (result) {
            if (order.getPropertyId() != null && order.getCheckInDate() != null && order.getCheckOutDate() != null) {
                boolean released = releaseAvailability(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());
                if (!released) {
                    log.warn("订单取消后释放房源库存失败: orderId={}, propertyId={}", orderId, order.getPropertyId());
                }
            }
        }
        
        // 发送通知给用户
        if (result && order.getUserId() != null) {
            String message = "您的订单已取消。";
            notificationService.createNotification(order.getUserId(), "cancel", orderId, order.getPropertyId(), message);
        }
        
        return result;
    }

    @Override
    @Transactional
    public boolean refundOrder(Long orderId, Long userId, String reason) throws Exception {
        Order order = this.getById(orderId);
        if (order == null) {
            return false;
        }
        
        // 检查订单状态是否允许退款
        if (order.getStatus() != 1 && order.getStatus() != 2) { // 只有已支付和已确认状态的订单才能退款
            return false;
        }
        
        order.setStatus(5); // 5-已退款
        order.setUpdatedAt(LocalDateTime.now());
        
        boolean result = this.updateById(order);
        
        // 如果订单退款成功，释放房源库存
        if (result) {
            if (order.getPropertyId() != null && order.getCheckInDate() != null && order.getCheckOutDate() != null) {
                boolean released = releaseAvailability(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());
                if (!released) {
                    log.warn("订单退款后释放房源库存失败: orderId={}, propertyId={}", orderId, order.getPropertyId());
                }
            }
        }
        
        // 发送通知给用户
        if (result && order.getUserId() != null) {
            String message = "您的订单退款申请已处理。";
            notificationService.createNotification(order.getUserId(), "refund", orderId, order.getPropertyId(), message);
        }
        
        return result;
    }

    @Override
    public Map<String, Object> calculateOrderPrice(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate) {
        // 实现价格计算逻辑
        return null;
    }

    @Override
    public boolean checkAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate) {
        // 实现房态校验逻辑
        // 检查指定日期范围内是否还有可用房间
        try {
            // 获取日期范围内的房态日历
            // 注意：这里需要包含入住日期到退房日期前一天（即最后一天住宿），所以是 checkOutDate.minusDays(1)
            List<com.hotel.management.entity.PropertyAvailabilityCalendar> calendars = 
                propertyService.getAvailabilityCalendar(propertyId, checkInDate, checkOutDate.minusDays(1));
            
            // 如果没有设置房态日历，默认认为所有日期都可用
            if (calendars == null || calendars.isEmpty()) {
                return true;
            }
            
            // 检查每一天是否可用且有剩余房间
            // 例如：入住2023-01-01，退房2023-01-03，需要检查2023-01-01, 2023-01-02两天
            LocalDate currentDate = checkInDate;
            while (!currentDate.isAfter(checkOutDate.minusDays(1))) { // 包含入住日，不包含退房日
                boolean dateFound = false;
                for (com.hotel.management.entity.PropertyAvailabilityCalendar calendar : calendars) {
                    if (calendar.getDate().equals(currentDate)) {
                        dateFound = true;
                        // 检查该日期是否可用且有剩余房间
                        if (calendar.getAvailabilityStatus() != null && calendar.getAvailabilityStatus() == 0) { // 0-不可用
                            return false; // 日期不可用
                        }
                        if (calendar.getRemainingRooms() != null && calendar.getRemainingRooms() <= 0) { // 没有剩余房间
                            return false; // 没有可用房间
                        }
                        break;
                    }
                }
                            
                // 如果该日期在日历中没有记录，默认认为可用
                if (!dateFound) {
                    // 可以考虑根据业务需求决定默认行为
                    // 这里假设没有记录的日期是可用的
                }
                            
                currentDate = currentDate.plusDays(1);
            }
            
            return true;
        } catch (Exception e) {
            log.error("检查房源可用性失败: ", e);
            return false; // 发生异常时，认为不可用以防止超售
        }
    }

    @Override
    @Transactional
    public boolean lockAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate) {
        // 实现锁定房态库存逻辑
        try {
            // 遍历入住日期到退房日期（不包含退房当天）
            // 例如：入住2023-01-01，退房2023-01-03，需要锁定2023-01-01, 2023-01-02两天
            LocalDate currentDate = checkInDate;
            while (!currentDate.isAfter(checkOutDate.minusDays(1))) {
                // 检查是否已存在房态日历记录
                QueryWrapper<com.hotel.management.entity.PropertyAvailabilityCalendar> queryWrapper = 
                    new QueryWrapper<>();
                queryWrapper.eq("property_id", propertyId)
                           .eq("date", currentDate);
                
                com.hotel.management.entity.PropertyAvailabilityCalendar existingCalendar = 
                    availabilityCalendarMapper.selectOne(queryWrapper);
                
                if (existingCalendar != null) {
                    // 如果存在现有记录，减少剩余房间数
                    Integer remainingRooms = existingCalendar.getRemainingRooms();
                    if (remainingRooms == null) {
                        remainingRooms = 1; // 如果没有设置，默认为1
                    }
                    
                    if (remainingRooms <= 0) {
                        return false; // 没有房间可以锁定
                    }
                    
                    existingCalendar.setRemainingRooms(remainingRooms - 1);
                    availabilityCalendarMapper.updateById(existingCalendar); // 直接更新数据库
                } else {
                    // 如果不存在现有记录，创建新的日历记录，初始剩余房间数为0（表示已被预订）
                    com.hotel.management.entity.PropertyAvailabilityCalendar newCalendar = 
                        new com.hotel.management.entity.PropertyAvailabilityCalendar();
                    newCalendar.setPropertyId(propertyId);
                    newCalendar.setDate(currentDate);
                    newCalendar.setAvailabilityStatus(1); // 可用状态
                    newCalendar.setRemainingRooms(0); // 预订后剩余房间数为0
                    availabilityCalendarMapper.insert(newCalendar); // 直接插入数据库
                }
                
                currentDate = currentDate.plusDays(1);
            }
            
            return true;
        } catch (Exception e) {
            log.error("锁定房态库存失败: ", e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean releaseAvailability(Long propertyId, LocalDate checkInDate, LocalDate checkOutDate) {
        // 实现释放房态库存逻辑
        try {
            // 遍历入住日期到退房日期（不包含退房当天）
            // 例如：入住2023-01-01，退房2023-01-03，需要释放2023-01-01, 2023-01-02两天
            LocalDate currentDate = checkInDate;
            while (!currentDate.isAfter(checkOutDate.minusDays(1))) {
                // 检查是否已存在房态日历记录
                QueryWrapper<com.hotel.management.entity.PropertyAvailabilityCalendar> queryWrapper = 
                    new QueryWrapper<>();
                queryWrapper.eq("property_id", propertyId)
                           .eq("date", currentDate);
                
                com.hotel.management.entity.PropertyAvailabilityCalendar existingCalendar = 
                    availabilityCalendarMapper.selectOne(queryWrapper);
                
                if (existingCalendar != null) {
                    // 如果存在现有记录，增加剩余房间数
                    Integer remainingRooms = existingCalendar.getRemainingRooms();
                    if (remainingRooms == null) {
                        remainingRooms = 0; // 如果没有设置，默认为0
                    }
                    
                    existingCalendar.setRemainingRooms(remainingRooms + 1);
                    availabilityCalendarMapper.updateById(existingCalendar); // 直接更新数据库
                } else {
                    // 如果不存在现有记录，理论上不应该发生，但为了安全处理
                    // 创建一个默认的房态日历记录，设置为1个房间（相当于释放）
                    com.hotel.management.entity.PropertyAvailabilityCalendar newCalendar = 
                        new com.hotel.management.entity.PropertyAvailabilityCalendar();
                    newCalendar.setPropertyId(propertyId);
                    newCalendar.setDate(currentDate);
                    newCalendar.setAvailabilityStatus(1); // 默认可用
                    newCalendar.setRemainingRooms(1); // 释放1个房间
                    availabilityCalendarMapper.insert(newCalendar); // 直接插入数据库
                }
                
                currentDate = currentDate.plusDays(1);
            }
            
            return true;
        } catch (Exception e) {
            log.error("释放房态库存失败: ", e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean confirmOrder(Long orderId, Long operatorId, Integer operatorRole) throws Exception {
        Order order = this.getById(orderId);
        if (order == null) {
            return false;
        }
        
        // 检查当前状态是否允许确认
        if (order.getStatus() != 1) { // 只有已支付状态的订单才能确认
            return false;
        }
        
        order.setStatus(2); // 2-已确认
        order.setUpdatedAt(LocalDateTime.now());
        
        boolean result = this.updateById(order);
        
        // 发送通知给用户
        if (result && order.getUserId() != null) {
            String message = "您的订单已确认，房东已接受预订。";
            notificationService.createNotification(order.getUserId(), "confirm", orderId, order.getPropertyId(), message);
        }
        
        return result;
    }

    @Override
    @Transactional
    public boolean completeOrder(Long orderId, Long operatorId, Integer operatorRole) throws Exception {
        Order order = this.getById(orderId);
        if (order == null) {
            return false;
        }
        
        // 检查当前状态是否允许完成
        if (order.getStatus() != 2) { // 只有已确认状态的订单才能完成
            return false;
        }
        
        order.setStatus(4); // 4-已完成
        order.setUpdatedAt(LocalDateTime.now());
        
        boolean result = this.updateById(order);
        
        // 发送通知给用户
        if (result && order.getUserId() != null) {
            String message = "您的订单已完成，感谢您选择我们的民宿！";
            notificationService.createNotification(order.getUserId(), "complete", orderId, order.getPropertyId(), message);
        }
        
        return result;
    }

    @Override
    public List<Order> getOrdersByUserId(Long userId) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("created_at"); // 按创建时间倒序排列
        return orderMapper.selectList(wrapper);
    }
}