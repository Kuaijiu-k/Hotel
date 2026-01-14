import request from '@/utils/request'

/**
 * AI聊天接口
 * @param {Object} data - 聊天请求数据
 * @param {string} data.message - 用户输入的消息
 * @returns {Promise}
 */
export function aiChat(data) {
  return request({
    url: '/ai/chat',
    method: 'post',
    data
  })
}