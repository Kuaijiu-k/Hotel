/**
 * 退款相关API
 */
import request from '@/utils/request'

/**
 * 申请退款
 */
export const applyRefund = (data) => {
  return request({
    url: '/refunds',
    method: 'post',
    data
  })
}

/**
 * 处理退款（管理员）
 */
export const processRefund = (id, data) => {
  return request({
    url: `/refunds/${id}`,
    method: 'put',
    data
  })
}

/**
 * 根据订单ID查询退款记录
 */
export const getRefundByOrderId = (orderId) => {
  return request({
    url: `/refunds/order/${orderId}`,
    method: 'get'
  })
}
