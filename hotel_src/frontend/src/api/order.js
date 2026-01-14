/**
 * 订单管理API
 */
import request from '@/utils/request'

/**
 * 创建订单
 */
export const createOrder = (data) => {
  return request({
    url: '/orders',
    method: 'post',
    data
  })
}

/**
 * 获取订单列表（分页）
 */
export const getOrderList = (params) => {
  return request({
    url: '/orders',
    method: 'get',
    params
  })
}

/**
 * 获取订单详情
 */
export const getOrderDetail = (id) => {
  return request({
    url: `/orders/${id}`,
    method: 'get'
  })
}

/**
 * 更新订单状态
 */
export const updateOrderStatus = (id, data) => {
  return request({
    url: `/orders/${id}/status`,
    method: 'put',
    data
  })
}

/**
 * 取消订单
 */
export const cancelOrder = (id, data) => {
  return request({
    url: `/orders/${id}/cancel`,
    method: 'post',
    data
  })
}

/**
 * 申请退款
 */
export const refundOrder = (id, data) => {
  return request({
    url: `/orders/${id}/refund`,
    method: 'post',
    data
  })
}

/**
 * 计算订单价格
 */
export const calculatePrice = (params) => {
  return request({
    url: '/orders/calculate-price',
    method: 'get',
    params
  })
}

/**
 * 校验房态
 */
export const checkAvailability = (params) => {
  return request({
    url: '/orders/check-availability',
    method: 'get',
    params
  })
}

/**
 * 创建支付记录
 */
export const createPayment = (data) => {
  return request({
    url: '/payments',
    method: 'post',
    data
  })
}

/**
 * 支付回调
 */
export const paymentNotify = (id, data) => {
  return request({
    url: `/payments/${id}/notify`,
    method: 'post',
    data
  })
}

/**
 * 查询支付状态
 */
export const getPaymentStatus = (orderId) => {
  return request({
    url: `/payments/status/${orderId}`,
    method: 'get'
  })
}

/**
 * 获取订单统计数据
 */
export const getOrderStatistics = () => {
  return request({
    url: '/orders/statistics',
    method: 'get'
  })
}

/**
 * 确认订单（房东/管理员）
 */
export const confirmOrder = (id) => {
  return request({
    url: `/orders/${id}/confirm`,
    method: 'put'
  })
}

/**
 * 完成订单/退租（房东/管理员）
 */
export const completeOrder = (id) => {
  return request({
    url: `/orders/${id}/complete`,
    method: 'put'
  })
}
