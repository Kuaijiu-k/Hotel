/**
 * AI客服API
 */
import request from '@/utils/request'

/**
 * 发送AI聊天消息
 */
export const sendAiChatMessage = (data) => {
  return request({
    url: '/ai/chat',
    method: 'post',
    data
  })
}

/**
 * 测试意图检测
 */
export const testIntentDetection = (question) => {
  return request({
    url: `/test-ai/test-intent?question=${encodeURIComponent(question)}`,
    method: 'get'
  })
}

/**
 * 获取用户订单列表
 */
export const getUserOrders = (userId) => {
  return request({
    url: `/test-ai/user-orders/${userId}`,
    method: 'get'
  })
}

/**
 * 获取所有房源
 */
export const getAllProperties = () => {
  return request({
    url: '/test-ai/all-properties',
    method: 'get'
  })
}