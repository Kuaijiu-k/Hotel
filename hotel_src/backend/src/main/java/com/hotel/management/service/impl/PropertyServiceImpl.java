package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.PropertyAvailabilityCalendar;
import com.hotel.management.entity.PropertyPriceCalendar;
import com.hotel.management.mapper.PropertyMapper;
import com.hotel.management.service.PropertyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 房源服务实现类
 */
@Service
@Slf4j
public class PropertyServiceImpl extends com.baomidou.mybatisplus.extension.service.impl.ServiceImpl<PropertyMapper, Property> implements PropertyService {

    @Autowired
    private PropertyMapper propertyMapper;
    
    @Autowired
    private com.hotel.management.mapper.PropertyAvailabilityCalendarMapper availabilityCalendarMapper;
    
    @Autowired
    private com.hotel.management.mapper.PropertyPriceCalendarMapper priceCalendarMapper;
    
    @Autowired
    private com.hotel.management.mapper.OrderMapper orderMapper;

    @Override
    public IPage<Property> getPropertyPage(Integer page, Integer pageSize, String name, String city, Integer status, Long landlordId, Integer minCapacity, BigDecimal minPrice, BigDecimal maxPrice) {
        Page<Property> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Property> queryWrapper = new QueryWrapper<>();
        
        if (name != null && !name.trim().isEmpty()) {
            queryWrapper.like("name", name);
        }
        if (city != null && !city.trim().isEmpty()) {
            queryWrapper.eq("city", city);
        }
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        if (landlordId != null) {
            queryWrapper.eq("landlord_id", landlordId);
        }
        if (minCapacity != null) {
            queryWrapper.ge("capacity", minCapacity);
        }
        if (minPrice != null) {
            queryWrapper.ge("base_price", minPrice);
        }
        if (maxPrice != null) {
            queryWrapper.le("base_price", maxPrice);
        }
        
        queryWrapper.orderByDesc("created_at");
        return this.page(pageParam, queryWrapper);
    }

    @Override
    public List<PropertyPriceCalendar> getPriceCalendar(Long propertyId, LocalDate startDate, LocalDate endDate) {
        // TODO: 实现价格日历查询逻辑
        return null;
    }

    @Override
    public boolean batchSetPrices(Long propertyId, List<PropertyPriceCalendar> priceList) {
        // TODO: 实现批量设置价格逻辑
        return false;
    }

    @Override
    public List<PropertyAvailabilityCalendar> getAvailabilityCalendar(Long propertyId, LocalDate startDate, LocalDate endDate) {
        QueryWrapper<PropertyAvailabilityCalendar> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("property_id", propertyId)
                   .ge("date", startDate)
                   .le("date", endDate)
                   .orderByAsc("date");
        
        List<PropertyAvailabilityCalendar> calendars = availabilityCalendarMapper.selectList(queryWrapper);
        
        // 创建一个从日期到日历记录的映射，便于后续处理
        Map<LocalDate, PropertyAvailabilityCalendar> calendarMap = new HashMap<>();
        for (PropertyAvailabilityCalendar calendar : calendars) {
            calendarMap.put(calendar.getDate(), calendar);
        }
        
        // 遍历查询日期范围内的每一天，确保每个日期都有对应的日历记录
        List<PropertyAvailabilityCalendar> result = new ArrayList<>();
        LocalDate currentDate = startDate;
        while (!currentDate.isAfter(endDate)) {
            PropertyAvailabilityCalendar calendar = calendarMap.get(currentDate);
            if (calendar == null) {
                // 如果没有预设的日历记录，创建一个默认记录
                calendar = new PropertyAvailabilityCalendar();
                calendar.setPropertyId(propertyId);
                calendar.setDate(currentDate);
                calendar.setAvailabilityStatus(1); // 默认可用
                calendar.setRemainingRooms(1); // 默认剩余1间
            }
            result.add(calendar);
            currentDate = currentDate.plusDays(1);
        }
        
        return result;
    }

    @Override
    public boolean batchSetAvailability(Long propertyId, List<PropertyAvailabilityCalendar> availabilityList) {
        if (availabilityList == null || availabilityList.isEmpty()) {
            return true;
        }
        
        for (PropertyAvailabilityCalendar calendar : availabilityList) {
            calendar.setPropertyId(propertyId);
            // 检查是否存在，如果存在则更新，否则插入
            QueryWrapper<PropertyAvailabilityCalendar> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("property_id", propertyId)
                       .eq("date", calendar.getDate());
            
            PropertyAvailabilityCalendar existing = availabilityCalendarMapper.selectOne(queryWrapper);
            if (existing != null) {
                calendar.setId(existing.getId());
                availabilityCalendarMapper.updateById(calendar);
            } else {
                availabilityCalendarMapper.insert(calendar);
            }
        }
        
        return true;
    }

    @Override
    public List<Property> getHotProperties(Integer limit, String city) {
        QueryWrapper<Property> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1); // 只查询已上线的房源
        if (city != null && !city.trim().isEmpty()) {
            queryWrapper.eq("city", city);
        }
        queryWrapper.orderByDesc("created_at"); // 按创建时间倒序排列，作为热门房源的简单实现
        
        if (limit != null) {
            queryWrapper.last("LIMIT " + limit);
        }
        
        return propertyMapper.selectList(queryWrapper);
    }

    @Override
    public List<Property> getNearbyProperties(Integer limit, String city) {
        QueryWrapper<Property> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1); // 只查询已上线的房源
        if (city != null && !city.trim().isEmpty()) {
            queryWrapper.eq("city", city);
        }
        queryWrapper.orderByDesc("created_at"); // 按创建时间倒序排列，作为附近房源的简单实现
        
        if (limit != null) {
            queryWrapper.last("LIMIT " + limit);
        }
        
        return propertyMapper.selectList(queryWrapper);
    }

    @Override
    public List<Property> getAllProperties() {
        QueryWrapper<Property> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("created_at"); // 按创建时间倒序排列
        return propertyMapper.selectList(wrapper);
    }

    @Override
    public Property getPropertyById(Long propertyId) {
        return propertyMapper.selectById(propertyId);
    }
    
    @Override
    public boolean hasUnfinishedOrders(Long propertyId) {
        // 未完成的订单包括：待支付(0)、已支付(1)、已确认(2)状态的订单
        // 已取消(3)、已完成(4)、已退款(5)的订单不算未完成
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.hotel.management.entity.Order> queryWrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        queryWrapper.eq("property_id", propertyId)
                   .in("status", 0, 1, 2); // 0-待支付，1-已支付，2-已确认
        
        long unfinishedOrderCount = orderMapper.selectCount(queryWrapper);
        return unfinishedOrderCount > 0;
    }
    
    @Override
    public boolean offlineProperty(Long propertyId, Long operatorId, Integer operatorRole) {
        Property property = this.getById(propertyId);
        if (property == null) {
            return false;
        }
        
        // 检查权限：管理员可以下线任何房源，房东只能下线自己的房源
        if (operatorRole != 1 && !property.getLandlordId().equals(operatorId)) { // 1-管理员，3-房东
            return false;
        }
        
        // 检查是否有未完成的订单
        if (hasUnfinishedOrders(propertyId)) {
            return false; // 存在未完成订单，不能下线
        }
        
        // 更新房源状态为已下线（2）
        property.setStatus(2); // 2-已下线
        property.setUpdatedAt(java.time.LocalDateTime.now());
        
        return this.updateById(property);
    }
    
    @Override
    public boolean deletePropertyWithRelatedData(Long propertyId, Long operatorId, Integer operatorRole) {
        Property property = this.getById(propertyId);
        if (property == null) {
            return false;
        }
        
        // 检查权限：管理员可以删除任何房源，房东只能删除自己的房源
        if (operatorRole != 1 && !property.getLandlordId().equals(operatorId)) { // 1-管理员，3-房东
            return false;
        }
        
        // 检查房源是否已下线
        if (property.getStatus() != 2) { // 2-已下线
            return false; // 房源未下线，不能删除
        }
        
        try {
            // 删除房源相关的日历数据
            deletePropertyCalendars(propertyId);
            
            // 删除房源
            return this.removeById(propertyId);
        } catch (Exception e) {
            log.error("删除房源失败: ", e);
            return false;
        }
    }
    
    /**
     * 删除房源相关的日历数据
     */
    private void deletePropertyCalendars(Long propertyId) {
        // 删除价格日历
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<PropertyPriceCalendar> priceQuery = 
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        priceQuery.eq("property_id", propertyId);
        priceCalendarMapper.delete(priceQuery);
        
        // 删除房态日历
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<PropertyAvailabilityCalendar> availQuery = 
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        availQuery.eq("property_id", propertyId);
        availabilityCalendarMapper.delete(availQuery);
    }
}