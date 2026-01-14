package com.hotel.management.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * 数据统计服务接口
 */
public interface StatisticsService {

    /**
     * 获取收入统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param propertyId 房源ID（可选）
     * @return 收入统计数据
     */
    Map<String, Object> getIncomeStatistics(LocalDate startDate, LocalDate endDate, Long propertyId);

    /**
     * 获取入住率统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param propertyId 房源ID（可选）
     * @return 入住率数据
     */
    Map<String, Object> getOccupancyRate(LocalDate startDate, LocalDate endDate, Long propertyId);

    /**
     * 获取订单量统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param propertyId 房源ID（可选）
     * @return 订单量统计数据
     */
    Map<String, Object> getOrderStatistics(LocalDate startDate, LocalDate endDate, Long propertyId);

    /**
     * 获取综合KPI数据
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return KPI数据
     */
    Map<String, Object> getKPIData(LocalDate startDate, LocalDate endDate);

    /**
     * 生成多维度报表
     * @param dimension 维度：time（时间）、property（房源）、user（用户）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 报表数据
     */
    Map<String, Object> generateReport(String dimension, LocalDate startDate, LocalDate endDate);

    /**
     * 获取房源评分统计
     * @param propertyId 房源ID
     * @return 评分统计
     */
    Map<String, Object> getPropertyRatingStatistics(Long propertyId);

    /**
     * 获取订单取消率统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param propertyId 房源ID（可选）
     * @return 取消率数据
     */
    Map<String, Object> getCancellationRate(LocalDate startDate, LocalDate endDate, Long propertyId);

    /**
     * 获取入住量趋势数据
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param granularity 粒度：day/month/year
     * @param propertyId 房源ID（可选）
     * @return 趋势数据
     */
    Map<String, Object> getOccupancyTrend(LocalDate startDate, LocalDate endDate, String granularity, Long propertyId);

    /**
     * 获取好评率统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param propertyId 房源ID（可选）
     * @return 好评率数据
     */
    Map<String, Object> getPositiveRatingRate(LocalDate startDate, LocalDate endDate, Long propertyId);
}
