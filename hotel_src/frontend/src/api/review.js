/**
 * 评论相关API
 */
import request from '@/utils/request'

/**
 * 获取房源评论列表
 */
export const getPropertyReviews = (propertyId, params) => {
  return request({
    url: `/reviews/property/${propertyId}`,
    method: 'get',
    params
  })
}

/**
 * 创建评论
 */
export const createReview = (data) => {
  return request({
    url: '/reviews',
    method: 'post',
    data
  })
}

/**
 * 获取房源评分统计
 */
export const getPropertyRatingStatistics = (propertyId) => {
  return request({
    url: `/reviews/property/${propertyId}/statistics`,
    method: 'get'
  })
}

/**
 * 检查用户是否可以评论订单
 */
export const checkReviewEligibility = (orderId) => {
  return request({
    url: `/reviews/check/${orderId}`,
    method: 'get'
  })
}

/**
 * 获取单个评论详情
 */
export const getReviewDetail = (reviewId) => {
  return request({
    url: `/reviews/${reviewId}`,
    method: 'get'
  })
}

/**
 * 根据订单ID获取评论
 */
export const getReviewByOrderId = (orderId) => {
  return request({
    url: `/reviews/order/${orderId}`,
    method: 'get'
  })
}

/**
 * 房东回复评论
 */
export const replyReview = (reviewId, replyContent) => {
  return request({
    url: `/reviews/${reviewId}/reply`,
    method: 'post',
    data: { replyContent }
  })
}

/**
 * 管理员审核评论（旧版 - 不推荐）
 */
export const auditReview = (reviewId, status, reason) => {
  return request({
    url: `/reviews/${reviewId}/audit`,
    method: 'put',
    data: { status, reason }
  })
}

/**
 * 管理员人工审核评论（新版 - 带审核记录）
 * @param {number} reviewId - 评论ID
 * @param {number} auditResult - 审核结果：0-拒绝，1-通过
 * @param {string} remark - 审核备注（必填）
 */
export const auditReviewByAdmin = (reviewId, auditResult, remark) => {
  return request({
    url: `/reviews/${reviewId}/audit/admin`,
    method: 'put',
    data: { auditResult, remark }
  })
}

/**
 * 获取待审核评论列表（管理员）
 */
export const getPendingReviews = (params) => {
  return request({
    url: '/reviews/pending',
    method: 'get',
    params
  })
}

/**
 * 获取我的评论列表
 */
export const getMyReviews = (params) => {
  return request({
    url: '/reviews/my',
    method: 'get',
    params
  })
}

/**
 * 用户修改自己的评论
 * @param {number} reviewId - 评论ID
 * @param {string} comment - 新的评论内容
 * @param {string} images - 新的图片JSON字符串（可选）
 */
export const updateReviewByUser = (reviewId, comment, images = null) => {
  const data = { comment }
  if (images !== null) {
    data.images = images
  }
  return request({
    url: `/reviews/${reviewId}/user`,
    method: 'put',
    data
  })
}

/**
 * 批量删除评论（软删除）
 * @param {Array<number>} ids - 评论ID数组
 */
export const batchDeleteReviews = (ids) => {
  return request({
    url: '/reviews/batch',
    method: 'delete',
    data: { ids }
  })
}

/**
 * 批量修改评论
 * @param {Array<{id: number, comment: string}>} reviews - 评论数组
 */
export const batchUpdateReviews = (reviews) => {
  return request({
    url: '/reviews/batch',
    method: 'put',
    data: { reviews }
  })
}
