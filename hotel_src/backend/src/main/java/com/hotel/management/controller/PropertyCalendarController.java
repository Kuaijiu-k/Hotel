package com.hotel.management.controller;

import com.hotel.management.common.Result;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.PropertyAvailabilityCalendar;
import com.hotel.management.entity.PropertyPriceCalendar;
import com.hotel.management.entity.User;
import com.hotel.management.service.PropertyService;
import com.hotel.management.service.UserService;
import com.hotel.management.mapper.PropertyAvailabilityCalendarMapper;
import com.hotel.management.mapper.PropertyPriceCalendarMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 房态日历控制器
 */
@RestController
@RequestMapping("/api/property-calendar")
public class PropertyCalendarController {

    @Autowired
    private PropertyPriceCalendarMapper priceCalendarMapper;

    @Autowired
    private PropertyAvailabilityCalendarMapper availabilityCalendarMapper;

    @Autowired
    private PropertyService propertyService;

    @Autowired
    private UserService userService;

    /**
     * 获取房源日历数据（按月）
     */
    @GetMapping("/{propertyId}")
    public Result<Map<String, Object>> getPropertyCalendar(
            @PathVariable Long propertyId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") String month,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 权限校验
        User user = userService.getById(userId);
        Property property = propertyService.getById(propertyId);
        if (property == null) {
            return Result.error("房源不存在");
        }

        // 管理员可以查看任何房源的日历（但不能修改），房东只能查看自己的房源
        if (user.getRole() == 3 && !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权查看此房源日历");
        }

        // 解析月份
        String[] parts = month.split("-");
        int year = Integer.parseInt(parts[0]);
        int monthNum = Integer.parseInt(parts[1]);
        
        LocalDate startDate = LocalDate.of(year, monthNum, 1);
        LocalDate endDate = startDate.plusMonths(1).minusDays(1);

        // 查询价格日历
        QueryWrapper<PropertyPriceCalendar> priceQuery = new QueryWrapper<>();
        priceQuery.eq("property_id", propertyId)
                .between("date", startDate, endDate)
                .orderByAsc("date");
        List<PropertyPriceCalendar> priceList = priceCalendarMapper.selectList(priceQuery);

        // 查询房态日历
        QueryWrapper<PropertyAvailabilityCalendar> availQuery = new QueryWrapper<>();
        availQuery.eq("property_id", propertyId)
                .between("date", startDate, endDate)
                .orderByAsc("date");
        List<PropertyAvailabilityCalendar> availList = availabilityCalendarMapper.selectList(availQuery);

        // 构建日历数据
        Map<String, Object> calendarData = new HashMap<>();
        Map<String, BigDecimal> priceMap = new HashMap<>();
        Map<String, Integer> availMap = new HashMap<>();
        Map<String, Integer> roomsMap = new HashMap<>();

        for (PropertyPriceCalendar price : priceList) {
            priceMap.put(price.getDate().toString(), price.getPrice());
        }

        for (PropertyAvailabilityCalendar avail : availList) {
            availMap.put(avail.getDate().toString(), avail.getAvailabilityStatus() != null ? avail.getAvailabilityStatus() : 1);
            roomsMap.put(avail.getDate().toString(), avail.getRemainingRooms() != null ? avail.getRemainingRooms() : 1);
        }

        // 填充整个月的数据
        List<Map<String, Object>> days = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            Map<String, Object> dayData = new HashMap<>();
            String dateStr = date.toString();
            
            dayData.put("date", dateStr);
            dayData.put("price", priceMap.getOrDefault(dateStr, property.getBasePrice()));
            
            // 检查是否有订单占用了该日期的房间
            int remainingRooms = roomsMap.getOrDefault(dateStr, 1);
            int status = availMap.getOrDefault(dateStr, 1);
            
            // 如果剩余房间数为0，则认为不可预订
            if (remainingRooms <= 0) {
                status = 0; // 设置为不可预订状态
            }
            
            dayData.put("status", status);
            dayData.put("remainingRooms", remainingRooms);
            dayData.put("isCustomPrice", priceMap.containsKey(dateStr));
            
            days.add(dayData);
        }

        calendarData.put("propertyId", propertyId);
        calendarData.put("propertyName", property.getName());
        calendarData.put("basePrice", property.getBasePrice());
        calendarData.put("month", month);
        calendarData.put("days", days);

        return Result.success(calendarData);
    }

    /**
     * 批量更新日历价格
     */
    @PostMapping("/{propertyId}/price")
    public Result updatePrices(
            @PathVariable Long propertyId,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 权限校验
        User user = userService.getById(userId);
        Property property = propertyService.getById(propertyId);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 管理员不能修改房源日历，房东只能操作自己的房源
        if (user.getRole() == 1) { // 1-管理员
            return Result.error(403, "管理员不能修改房源日历");
        }
        
        if (user.getRole() == 3 && !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权修改此房源日历");
        }

        try {
            List<Map<String, Object>> priceUpdates = (List<Map<String, Object>>) params.get("prices");
            
            for (Map<String, Object> update : priceUpdates) {
                String dateStr = (String) update.get("date");
                Object priceObj = update.get("price");
                
                LocalDate date = LocalDate.parse(dateStr);
                BigDecimal price = null;
                
                if (priceObj instanceof Integer) {
                    price = BigDecimal.valueOf((Integer) priceObj);
                } else if (priceObj instanceof Double) {
                    price = BigDecimal.valueOf((Double) priceObj);
                } else if (priceObj instanceof String) {
                    price = new BigDecimal((String) priceObj);
                }

                if (price != null) {
                    // 检查是否已存在
                    QueryWrapper<PropertyPriceCalendar> query = new QueryWrapper<>();
                    query.eq("property_id", propertyId).eq("date", date);
                    PropertyPriceCalendar existing = priceCalendarMapper.selectOne(query);

                    if (existing != null) {
                        existing.setPrice(price);
                        existing.setUpdatedAt(LocalDateTime.now());
                        priceCalendarMapper.updateById(existing);
                    } else {
                        PropertyPriceCalendar newPrice = new PropertyPriceCalendar();
                        newPrice.setPropertyId(propertyId);
                        newPrice.setDate(date);
                        newPrice.setPrice(price);
                        newPrice.setCreatedAt(LocalDateTime.now());
                        newPrice.setUpdatedAt(LocalDateTime.now());
                        priceCalendarMapper.insert(newPrice);
                    }
                }
            }

            return Result.success("价格更新成功");
        } catch (Exception e) {
            return Result.error("价格更新失败: " + e.getMessage());
        }
    }

    /**
     * 批量更新房态状态
     */
    @PostMapping("/{propertyId}/availability")
    public Result updateAvailability(
            @PathVariable Long propertyId,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 权限校验
        User user = userService.getById(userId);
        Property property = propertyService.getById(propertyId);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 管理员不能修改房源日历，房东只能操作自己的房源
        if (user.getRole() == 1) { // 1-管理员
            return Result.error(403, "管理员不能修改房源日历");
        }
        
        if (user.getRole() == 3 && !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权修改此房源日历");
        }

        try {
            List<Map<String, Object>> availUpdates = (List<Map<String, Object>>) params.get("availability");
            
            for (Map<String, Object> update : availUpdates) {
                String dateStr = (String) update.get("date");
                Integer status = (Integer) update.get("status");
                Integer remainingRooms = update.get("remainingRooms") != null ? (Integer) update.get("remainingRooms") : (status == 1 ? 1 : 0);
                
                LocalDate date = LocalDate.parse(dateStr);

                // 检查是否已存在
                QueryWrapper<PropertyAvailabilityCalendar> query = new QueryWrapper<>();
                query.eq("property_id", propertyId).eq("date", date);
                PropertyAvailabilityCalendar existing = availabilityCalendarMapper.selectOne(query);

                if (existing != null) {
                    existing.setAvailabilityStatus(status);
                    existing.setRemainingRooms(remainingRooms);
                    existing.setUpdatedAt(LocalDateTime.now());
                    availabilityCalendarMapper.updateById(existing);
                } else {
                    PropertyAvailabilityCalendar newAvail = new PropertyAvailabilityCalendar();
                    newAvail.setPropertyId(propertyId);
                    newAvail.setDate(date);
                    newAvail.setAvailabilityStatus(status);
                    newAvail.setRemainingRooms(remainingRooms);
                    newAvail.setCreatedAt(LocalDateTime.now());
                    newAvail.setUpdatedAt(LocalDateTime.now());
                    availabilityCalendarMapper.insert(newAvail);
                }
            }

            return Result.success("房态更新成功");
        } catch (Exception e) {
            return Result.error("房态更新失败: " + e.getMessage());
        }
    }

    /**
     * 删除自定义价格（恢复基础价格）
     */
    @DeleteMapping("/{propertyId}/price")
    public Result deletePrice(
            @PathVariable Long propertyId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            HttpServletRequest request) {
        
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 权限校验
        User user = userService.getById(userId);
        Property property = propertyService.getById(propertyId);
        if (property == null) {
            return Result.error("房源不存在");
        }
        
        // 管理员不能修改房源日历，房东只能操作自己的房源
        if (user.getRole() == 1) { // 1-管理员
            return Result.error(403, "管理员不能修改房源日历");
        }
        
        if (user.getRole() == 3 && !property.getLandlordId().equals(userId)) { // 3-房东
            return Result.error(403, "无权修改此房源日历");
        }

        QueryWrapper<PropertyPriceCalendar> query = new QueryWrapper<>();
        query.eq("property_id", propertyId).eq("date", date);
        priceCalendarMapper.delete(query);

        return Result.success("已恢复基础价格");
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
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return null;
            }

            return Long.parseLong(tokenParts[2]);
        } catch (Exception e) {
            return null;
        }
    }
}
