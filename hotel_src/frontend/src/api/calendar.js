/**
 * 房态日历相关API
 */
import request from '@/utils/request'

/**
 * 获取房源日历数据
 */
export const getPropertyCalendar = (propertyId, month) => {
  return request({
    url: `/property-calendar/${propertyId}`,
    method: 'get',
    params: { month }
  })
}

/**
 * 批量更新价格
 */
export const updateCalendarPrices = (propertyId, prices) => {
  return request({
    url: `/property-calendar/${propertyId}/price`,
    method: 'post',
    data: { prices }
  })
}

/**
 * 批量更新房态
 */
export const updateCalendarAvailability = (propertyId, availability) => {
  return request({
    url: `/property-calendar/${propertyId}/availability`,
    method: 'post',
    data: { availability }
  })
}

/**
 * 删除自定义价格
 */
export const deleteCustomPrice = (propertyId, date) => {
  return request({
    url: `/property-calendar/${propertyId}/price`,
    method: 'delete',
    params: { date }
  })
}
