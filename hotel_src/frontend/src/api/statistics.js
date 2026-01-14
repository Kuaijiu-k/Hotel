/**
 * 统计数据API
 */
import request from '@/utils/request'

/**
 * 获取收入统计
 */
export const getIncomeStatistics = (params) => {
  return request({
    url: '/statistics/income',
    method: 'get',
    params
  })
}

/**
 * 获取入住率统计
 */
export const getOccupancyRate = (params) => {
  return request({
    url: '/statistics/occupancy',
    method: 'get',
    params
  })
}

/**
 * 获取订单统计
 */
export const getOrderStatistics = (params) => {
  return request({
    url: '/statistics/orders',
    method: 'get',
    params
  })
}

/**
 * 获取综合KPI数据
 */
export const getKPIData = (params) => {
  return request({
    url: '/statistics/kpi',
    method: 'get',
    params
  })
}

/**
 * 获取订单取消率统计
 */
export const getCancellationRate = (params) => {
  return request({
    url: '/statistics/cancellation-rate',
    method: 'get',
    params
  })
}

/**
 * 获取入住量趋势数据
 */
export const getOccupancyTrend = (params) => {
  return request({
    url: '/statistics/occupancy-trend',
    method: 'get',
    params
  })
}

/**
 * 获取好评率统计
 */
export const getPositiveRatingRate = (params) => {
  return request({
    url: '/statistics/positive-rating-rate',
    method: 'get',
    params
  })
}

/**
 * 获取房源评分统计
 */
export const getPropertyRatingStatistics = (propertyId) => {
  return request({
    url: '/statistics/property-rating',
    method: 'get',
    params: { propertyId }
  })
}
