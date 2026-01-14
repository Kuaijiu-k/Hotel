package com.hotel.management.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.Review;

import java.util.Map;

/**
 * 评论服务接口
 */
public interface ReviewService extends IService<Review> {

    /**
     * 创建评论（检查是否已完成入住）
     */
    Review createReview(Review review, Long userId) throws Exception;

    /**
     * 创建评论（简化版）
     */
    boolean createReview(Review review);

    /**
     * 分页查询评论列表
     */
    IPage<Review> getReviewPage(Integer page, Integer pageSize, Long propertyId, Integer status);

    /**
     * 获取房源评论（分页）
     */
    IPage<Review> getPropertyReviews(Long propertyId, Integer page, Integer pageSize);

    /**
     * 获取房源评分统计
     */
    Map<String, Object> getPropertyRatingStatistics(Long propertyId);

    /**
     * 检查用户是否可以评论订单
     */
    Map<String, Object> checkReviewEligibility(Long orderId, Long userId);

    /**
     * 房东回复评论
     */
    boolean replyReview(Long reviewId, Long landlordId, String replyContent) throws Exception;

    /**
     * 管理员审核评论
     */
    boolean auditReview(Long reviewId, Integer status, String reason);

    /**
     * 管理员人工审核评论（完整版）
     * 
     * @param reviewId    评论ID
     * @param auditResult 审核结果：0-拒绝，1-通过
     * @param remark      审核备注（必填）
     * @param auditorId   审核员ID
     * @param auditorRole 审核员角色
     * @return 审核是否成功
     * @throws Exception 审核失败时抛出异常
     */
    boolean auditReviewByAdmin(Long reviewId, Integer auditResult, String remark,
                               Long auditorId, Integer auditorRole) throws Exception;

    /**
     * 获取待审核评论列表（管理员）
     */
    IPage<Review> getPendingReviews(Integer page, Integer pageSize);

    /**
     * 检查用户是否可以评论该订单
     */
    boolean canReview(Long orderId, Long userId);

    /**
     * 获取用户的评论列表（不包含已删除的）
     * 
     * @param userId   用户ID
     * @param page     页码
     * @param pageSize 每页数量
     * @return 评论分页列表
     */
    IPage<Review> getMyReviews(Long userId, Integer page, Integer pageSize);

    /**
     * 更新评论内容和图片（用户修改自己的评论）
     * 
     * @param reviewId 评论ID
     * @param userId   用户ID
     * @param comment  新的评论内容
     * @param images   新的图片JSON字符串（可为null表示不修改图片）
     * @return 是否成功
     * @throws Exception 无权修改时抛出异常
     */
    boolean updateReviewByUser(Long reviewId, Long userId, String comment, String images) throws Exception;

    /**
     * 批量软删除评论（用户删除自己的评论）
     * 
     * @param reviewIds 评论ID列表
     * @param userId    用户ID
     * @return 成功删除的数量
     * @throws Exception 无权删除时抛出异常
     */
    int batchDeleteByUser(java.util.List<Long> reviewIds, Long userId) throws Exception;

    /**
     * 批量修改评论（用户修改自己的评论）
     * 
     * @param reviews 评论列表（包含id和comment）
     * @param userId  用户ID
     * @return 成功修改的数量
     * @throws Exception 无权修改时抛出异常
     */
    int batchUpdateByUser(java.util.List<Review> reviews, Long userId) throws Exception;

    /**
     * 获取单个评论详情（带用户信息）
     */
    Review getReviewWithUserInfo(Long reviewId);

    /**
     * 根据订单ID获取评论（带用户信息）
     */
    Review getReviewByOrderIdWithUserInfo(Long orderId);
}
