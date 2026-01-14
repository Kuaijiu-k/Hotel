package com.hotel.management.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.PropertyAvailabilityCalendar;
import com.hotel.management.entity.PropertyPriceCalendar;

import java.time.LocalDate;
import java.util.List;

/**
 * 房源服务接口
 */
public interface PropertyService extends IService<Property> {
    /**
     * 分页查询房源列表
     * @param landlordId 房东ID（可选，用于过滤房东的房源）
     * @param minCapacity 最小容纳人数（可选，筛选容纳人数 >= 该值的房源）
     * @param minPrice 最低价格（可选）
     * @param maxPrice 最高价格（可选）
     */
    IPage<Property> getPropertyPage(Integer page, Integer pageSize, String name, String city, Integer status, Long landlordId, Integer minCapacity, java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice);

    /**
     * 获取价格日历
     */
    List<PropertyPriceCalendar> getPriceCalendar(Long propertyId, LocalDate startDate, LocalDate endDate);

    /**
     * 批量设置价格
     */
    boolean batchSetPrices(Long propertyId, List<PropertyPriceCalendar> priceList);

    /**
     * 获取房态日历
     */
    List<PropertyAvailabilityCalendar> getAvailabilityCalendar(Long propertyId, LocalDate startDate, LocalDate endDate);

    /**
     * 批量设置房态
     */
    boolean batchSetAvailability(Long propertyId, List<PropertyAvailabilityCalendar> availabilityList);

    /**
     * 获取热门民宿（按评分排序）
     */
    List<Property> getHotProperties(Integer limit, String city);

    /**
     * 获取附近民宿
     */
    List<Property> getNearbyProperties(Integer limit, String city);

    /**
     * 获取所有房源信息
     * @return 房源信息列表
     */
    List<Property> getAllProperties();

    /**
     * 根据房源ID获取房源信息
     * @param propertyId 房源ID
     * @return 房源信息
     */
    Property getPropertyById(Long propertyId);
    
    /**
     * 检查房源是否有未完成的订单
     * @param propertyId 房源ID
     * @return 是否有未完成订单
     */
    boolean hasUnfinishedOrders(Long propertyId);
    
    /**
     * 下线房源
     * @param propertyId 房源ID
     * @param operatorId 操作员ID
     * @param operatorRole 操作员角色
     * @return 操作结果
     */
    boolean offlineProperty(Long propertyId, Long operatorId, Integer operatorRole);
    
    /**
     * 删除房源及相关数据
     * @param propertyId 房源ID
     * @param operatorId 操作员ID
     * @param operatorRole 操作员角色
     * @return 删除结果
     */
    boolean deletePropertyWithRelatedData(Long propertyId, Long operatorId, Integer operatorRole);
}