/**
 * 房源管理API
 */
import request from '@/utils/request'

/**
 * 获取房源列表（分页）
 */
export const getPropertyList = (params) => {
  return request({
    url: '/properties',
    method: 'get',
    params
  })
}

/**
 * 获取房源详情
 */
export const getPropertyDetail = (id) => {
  return request({
    url: `/properties/${id}`,
    method: 'get'
  })
}

/**
 * 创建房源
 */
export const createProperty = (data) => {
  return request({
    url: '/properties',
    method: 'post',
    data
  })
}

/**
 * 更新房源
 */
export const updateProperty = (id, data) => {
  return request({
    url: `/properties/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除房源
 */
export const deleteProperty = (id) => {
  return request({
    url: `/properties/${id}`,
    method: 'delete'
  })
}

/**
 * 获取价格日历
 */
export const getPriceCalendar = (id, params) => {
  return request({
    url: `/properties/${id}/prices`,
    method: 'get',
    params
  })
}

/**
 * 批量设置价格
 */
export const batchSetPrices = (id, data) => {
  return request({
    url: `/properties/${id}/prices`,
    method: 'post',
    data
  })
}

/**
 * 获取房态日历
 */
export const getAvailabilityCalendar = (id, params) => {
  return request({
    url: `/properties/${id}/availability`,
    method: 'get',
    params
  })
}

/**
 * 批量设置房态
 */
export const batchSetAvailability = (id, data) => {
  return request({
    url: `/properties/${id}/availability`,
    method: 'post',
    data
  })
}

/**
 * 管理员：查询所有房源
 */
export const adminGetPropertyList = (params) => {
  return request({
    url: '/admin/properties',
    method: 'get',
    params
  })
}

/**
 * 管理员：审核房源状态
 */
export const adminUpdatePropertyStatus = (id, status) => {
  return request({
    url: `/admin/properties/${id}/status`,
    method: 'put',
    data: { status }
  })
}

/**
 * 获取城市列表
 */
export const getCityList = () => {
  return Promise.resolve({
    code: 200,
    data: ['北京', '上海', '广州', '深圳', '杭州', '成都', '重庆', '西安']
  })
}

/**
 * 获取热门民宿（按评分排序）
 */
export const getHotProperties = (params) => {
  return request({
    url: '/properties/hot',
    method: 'get',
    params
  })
}

/**
 * 获取附近民宿（根据用户位置）
 */
export const getNearbyProperties = (params) => {
  return request({
    url: '/properties/nearby',
    method: 'get',
    params
  })
}
