/**
 * 通知管理API
 */
import request from '@/utils/request'

/**
 * 获取未读通知数量
 */
export const getUnreadCount = () => {
  return request({
    url: '/notifications/unread-count',
    method: 'get'
  })
}

/**
 * 获取通知列表
 */
export const getNotifications = (limit = 20) => {
  return request({
    url: '/notifications',
    method: 'get',
    params: { limit }
  })
}

/**
 * 标记通知为已读
 */
export const markAsRead = (id) => {
  return request({
    url: `/notifications/${id}/read`,
    method: 'put'
  })
}

/**
 * 标记所有通知为已读
 */
export const markAllAsRead = () => {
  return request({
    url: '/notifications/read-all',
    method: 'put'
  })
}
