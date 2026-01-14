package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.entity.Review;
import com.hotel.management.entity.User;
import com.hotel.management.mapper.OrderMapper;
import com.hotel.management.mapper.PropertyMapper;
import com.hotel.management.mapper.ReviewMapper;
import com.hotel.management.mapper.UserMapper;
import com.hotel.management.audit.RuleBasedReviewAuditor;
import com.hotel.management.service.NotificationService;
import com.hotel.management.service.ReviewAuditRecordService;
import com.hotel.management.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论服务实现类
 */
@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private PropertyMapper propertyMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private RuleBasedReviewAuditor reviewAuditor;

    @Autowired
    private ReviewAuditRecordService reviewAuditRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Review createReview(Review review, Long userId) throws Exception {
        // 1. 检查订单是否存在
        Order order = orderMapper.selectById(review.getOrderId());
        if (order == null) {
            throw new Exception("订单不存在");
        }
    
        // 2. 检查是否为订单的用户
        if (!order.getUserId().equals(userId)) {
            throw new Exception("无权评论该订单");
        }
    
        // 3. 检查订单是否已完成
        if (order.getStatus() != 4) {
            throw new Exception("只能评论已完成的订单");
        }
    
        // 4. 检查是否已经评论过
        QueryWrapper<Review> checkQuery = new QueryWrapper<>();
        checkQuery.eq("order_id", review.getOrderId());
        Review existingReview = this.getOne(checkQuery);
        if (existingReview != null) {
            throw new Exception("该订单已评论");
        }
    
        // 5. 先执行AI审核（在保存之前检查内容）
        RuleBasedReviewAuditor.AuditResult auditResult = reviewAuditor.audit(review);
            
        // 6. 如果AI审核拒绝（高风险），直接拒绝提交
        if (auditResult.getAuditResult() == 0) {
            // 拒绝提交，向用户返回违规提示
            String violationReason = auditResult.getRemark();
            throw new Exception("评论内容违规，无法提交。原因：" + violationReason);
        }
    
        // 7. 设置评论信息
        review.setUserId(userId);
        review.setPropertyId(order.getPropertyId());
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
            
        // 8. 根据审核结果设置状态
        // auditResult = 1 (通过) → status = 1 (已发布)
        // auditResult = 2 (待人工复审) → status = 0 (待审核)
        if (auditResult.getAuditResult() == 1) {
            review.setStatus(1); // 已发布
        } else {
            review.setStatus(0); // 待审核（需人工复审）
        }
    
        // 9. 保存评论
        this.save(review);
    
        // 10. 记录AI审核结果
        reviewAuditRecordService.recordAiAuditResult(
                review.getId(),                    // 评论id
                order.getId(),                     // 订单ID
                review.getUserId(),                // 用户ID
                auditResult.getAuditResult(),      // 审核结果
                auditResult.getHitRulesJson(),     // 命中规则JSON
                auditResult.getRiskLevel(),        // 风险等级
                auditResult.getConfidence(),       // 置信度
                auditResult.getRemark()            // 备注
        );
    
        // 11. 发送通知给房东：某某房源收到新评论（仅当审核通过时）
        if (review.getStatus() == 1) {
            sendNewReviewNotificationToLandlord(review, order);
        }
    
        return review;
    }
    
    /**
     * 获取评论提交结果消息（根据审核状态返回不同提示）
     */
    public String getReviewSubmitMessage(Review review) {
        if (review.getStatus() == 1) {
            return "评论发布成功";
        } else {
            return "评论已提交，正在等待审核";
        }
    }

    /**
     * 发送新评论通知给房东
     */
    private void sendNewReviewNotificationToLandlord(Review review, Order order) {
        try {
            // 获取房源信息
            Property property = propertyMapper.selectById(review.getPropertyId());
            if (property == null || property.getLandlordId() == null) {
                return;
            }

            // 获取评论用户信息
            User reviewer = userMapper.selectById(review.getUserId());
            String reviewerName = reviewer != null ? reviewer.getName() : "用户";

            // 构建通知消息
            String message = String.format("您的房源【%s】收到了%s的新评论，请查看并及时回复。", 
                    property.getName(), reviewerName);

            // 发送通知给房东
            notificationService.createNotification(
                    property.getLandlordId(),  // 房东ID
                    "NEW_REVIEW",              // 通知类型
                    order.getId(),             // 订单ID
                    property.getId(),          // 房源ID
                    message                    // 通知内容
            );
        } catch (Exception e) {
            // 记录日志，但不影响主要流程
            e.printStackTrace();
        }
    }

    @Override
    public IPage<Review> getReviewPage(Integer page, Integer pageSize, Long propertyId, Integer status) {
        Page<Review> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();

        // 按房源筛选
        if (propertyId != null) {
            queryWrapper.eq("property_id", propertyId);
        }

        // 按状态筛选
        if (status != null) {
            queryWrapper.eq("status", status);
        }

        // 按创建时间倒序
        queryWrapper.orderByDesc("created_at");

        return this.page(pageParam, queryWrapper);
    }

    @Override
    @Transactional
    public boolean replyReview(Long reviewId, Long landlordId, String replyContent) throws Exception {
        // 1. 检查评论是否存在
        Review review = this.getById(reviewId);
        if (review == null) {
            throw new Exception("评论不存在");
        }

        // 2. 检查是否为该房源的房东
        Property property = propertyMapper.selectById(review.getPropertyId());
        if (property == null || !property.getLandlordId().equals(landlordId)) {
            throw new Exception("无权回复该评论");
        }

        // 3. 更新回复内容
        review.setReplyContent(replyContent);
        review.setReplyTime(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());

        return this.updateById(review);
    }

    @Override
    @Transactional
    public boolean auditReview(Long reviewId, Integer status, String reason) {
        Review review = this.getById(reviewId);
        if (review == null) {
            return false;
        }

        review.setStatus(status);
        review.setUpdatedAt(LocalDateTime.now());

        return this.updateById(review);
    }

    /**
     * 管理员人工审核评论
     * 
     * 关键事务说明：
     * 1. 整个审核过程在同一个事务中完成
     * 2. 任何一步失败都会回滚所有操作
     * 3. 保证 reviews 表和 review_audit_records 表的数据一致性
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditReviewByAdmin(Long reviewId, Integer auditResult, String remark,
                                       Long auditorId, Integer auditorRole) throws Exception {
        // 1. 校验评论是否存在
        Review review = this.getById(reviewId);
        if (review == null) {
            throw new Exception("评论不存在");
        }
        
        // 2. 校验评论当前状态必须是待审核（status = 0）
        if (review.getStatus() != 0) {
            throw new Exception("该评论不在待审核状态，无法审核");
        }
        
        // 3. 根据审核结果更新 reviews.status
        // auditResult = 1 (通过) → status = 1 (已发布)
        // auditResult = 0 (拒绝) → status = 2 (已拒绝/隐藏)
        int newStatus = (auditResult == 1) ? 1 : 2;
        review.setStatus(newStatus);
        review.setUpdatedAt(LocalDateTime.now());
        boolean updateSuccess = this.updateById(review);
        if (!updateSuccess) {
            throw new Exception("更新评论状态失败");
        }
        
        // 4. 写入一条人工审核记录到 review_audit_records
        reviewAuditRecordService.recordHumanAuditResult(
                reviewId,           // 评论ID
                review.getOrderId(), // 订单ID
                review.getUserId(),  // 评论用户ID
                auditResult,         // 审核结果：0-拒绝，1-通过
                auditorId,           // 审核员ID
                auditorRole,         // 审核员角色
                remark               // 审核备注
        );
        
        // 5. 如果审核通过，发送通知给房东
        if (auditResult == 1) {
            Order order = orderMapper.selectById(review.getOrderId());
            if (order != null) {
                sendNewReviewNotificationToLandlord(review, order);
            }
        }
        
        // 6. 发送审核结果通知给评论用户
        sendAuditResultNotificationToUser(review, auditResult, remark);
        
        return true;
    }

    /**
     * 发送审核结果通知给评论用户
     */
    private void sendAuditResultNotificationToUser(Review review, Integer auditResult, String remark) {
        try {
            // 获取房源信息
            Property property = propertyMapper.selectById(review.getPropertyId());
            String propertyName = property != null ? property.getName() : "未知房源";
            
            // 根据审核结果构建通知消息
            String message;
            String notificationType;
            if (auditResult == 1) {
                message = String.format("您对房源【%s】的评论已通过审核并发布。", propertyName);
                notificationType = "REVIEW_APPROVED";
            } else {
                message = String.format("您对房源【%s】的评论已被拒绝。原因：%s", propertyName, remark);
                notificationType = "REVIEW_REJECTED";
            }
            
            // 发送通知给评论用户
            notificationService.createNotification(
                    review.getUserId(),       // 评论用户ID
                    notificationType,         // 通知类型
                    review.getOrderId(),      // 订单ID
                    review.getPropertyId(),   // 房源ID
                    message                   // 通知内容
            );
        } catch (Exception e) {
            // 记录日志，但不影响主要流程
            e.printStackTrace();
        }
    }

    @Override
    public boolean canReview(Long orderId, Long userId) {
        // 检查订单是否存在且已完成
        Order order = orderMapper.selectById(orderId);
        if (order == null || order.getStatus() != 4 || !order.getUserId().equals(userId)) {
            return false;
        }

        // 检查是否已经评论过
        QueryWrapper<Review> query = new QueryWrapper<>();
        query.eq("order_id", orderId);
        Review existingReview = this.getOne(query);

        return existingReview == null;
    }

    @Override
    @Transactional
    public boolean createReview(Review review) {
        review.setStatus(1); // 默认已发布
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
        return this.save(review);
    }

    @Override
    public IPage<Review> getPropertyReviews(Long propertyId, Integer page, Integer pageSize) {
        Page<Review> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("property_id", propertyId)
                .eq("status", 1) // 只查询已发布的评论
                .orderByDesc("created_at");
        
        IPage<Review> reviewPage = this.page(pageParam, queryWrapper);
        
        // 关联查询用户信息
        reviewPage.getRecords().forEach(review -> {
            if (review.getUserId() != null) {
                User user = userMapper.selectById(review.getUserId());
                if (user != null) {
                    review.setUserName(user.getName());
                    review.setUserAvatar(user.getAvatar());
                }
            }
        });
        
        return reviewPage;
    }

    @Override
    public Map<String, Object> getPropertyRatingStatistics(Long propertyId) {
        Map<String, Object> statistics = new HashMap<>();
        
        // 查询所有已发布的评论
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("property_id", propertyId).eq("status", 1);
        List<Review> reviews = this.list(queryWrapper);
        
        if (reviews.isEmpty()) {
            // 没有评论，返回默认值
            statistics.put("totalCount", 0);
            statistics.put("overallScore", 0);
            statistics.put("serviceScore", 0);
            statistics.put("cleanlinessScore", 0);
            statistics.put("facilitiesScore", 0);
            statistics.put("locationScore", 0);
            statistics.put("starRating", 0);
            return statistics;
        }
        
        // 计算平均分
        BigDecimal avgOverall = reviews.stream()
                .filter(r -> r.getOverallRating() != null)
                .map(Review::getOverallRating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal avgService = reviews.stream()
                .filter(r -> r.getServiceRating() != null)
                .map(Review::getServiceRating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal avgCleanliness = reviews.stream()
                .filter(r -> r.getCleanlinessRating() != null)
                .map(Review::getCleanlinessRating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal avgFacilities = reviews.stream()
                .filter(r -> r.getFacilitiesRating() != null)
                .map(Review::getFacilitiesRating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal avgLocation = reviews.stream()
                .filter(r -> r.getLocationRating() != null)
                .map(Review::getLocationRating)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(reviews.size()), 2, RoundingMode.HALF_UP);
        
        // 计算星级评分（5星制）
        double starRating = avgOverall.doubleValue() / 2.0;
        
        statistics.put("totalCount", reviews.size());
        statistics.put("overallScore", avgOverall.doubleValue());
        statistics.put("serviceScore", avgService.doubleValue());
        statistics.put("cleanlinessScore", avgCleanliness.doubleValue());
        statistics.put("facilitiesScore", avgFacilities.doubleValue());
        statistics.put("locationScore", avgLocation.doubleValue());
        statistics.put("starRating", starRating);
        
        return statistics;
    }

    @Override
    public Map<String, Object> checkReviewEligibility(Long orderId, Long userId) {
        Map<String, Object> result = new HashMap<>();
        
        // 检查订单是否存在
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            result.put("canReview", false);
            result.put("reason", "订单不存在");
            return result;
        }
        
        // 检查是否为订单用户
        if (!order.getUserId().equals(userId)) {
            result.put("canReview", false);
            result.put("reason", "无权评论此订单");
            return result;
        }
        
        // 检查订单状态是否为已完成
        if (order.getStatus() != 4) {
            result.put("canReview", false);
            result.put("reason", "只能评论已完成的订单");
            return result;
        }
        
        // 检查是否已评论
        QueryWrapper<Review> query = new QueryWrapper<>();
        query.eq("order_id", orderId);
        Review existingReview = this.getOne(query);
        if (existingReview != null) {
            result.put("canReview", false);
            result.put("reason", "该订单已评论");
            return result;
        }
        
        // 可以评论
        result.put("canReview", true);
        result.put("order", order);
        return result;
    }

    @Override
    public IPage<Review> getPendingReviews(Integer page, Integer pageSize) {
        Page<Review> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 0) // 0-待审核
                .orderByDesc("created_at");
        
        IPage<Review> reviewPage = this.page(pageParam, queryWrapper);
        
        // 关联查询用户和房源信息
        reviewPage.getRecords().forEach(review -> {
            if (review.getUserId() != null) {
                User user = userMapper.selectById(review.getUserId());
                if (user != null) {
                    review.setUserName(user.getName());
                    review.setUserAvatar(user.getAvatar());
                }
            }
            if (review.getPropertyId() != null) {
                Property property = propertyMapper.selectById(review.getPropertyId());
                if (property != null) {
                    review.setPropertyName(property.getName());
                }
            }
        });
        
        return reviewPage;
    }

    @Override
    public IPage<Review> getMyReviews(Long userId, Integer page, Integer pageSize) {
        Page<Review> pageParam = new Page<>(page, pageSize);
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();
        // 查询用户的评论，排除已删除的（status != 3）
        queryWrapper.eq("user_id", userId)
                .ne("status", Review.STATUS_DELETED)
                .orderByDesc("created_at");
        
        IPage<Review> reviewPage = this.page(pageParam, queryWrapper);
        
        // 关联查询房源信息
        reviewPage.getRecords().forEach(review -> {
            if (review.getPropertyId() != null) {
                Property property = propertyMapper.selectById(review.getPropertyId());
                if (property != null) {
                    review.setPropertyName(property.getName());
                }
            }
        });
        
        return reviewPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateReviewByUser(Long reviewId, Long userId, String comment, String images) throws Exception {
        // 1. 检查评论是否存在
        Review review = this.getById(reviewId);
        if (review == null) {
            throw new Exception("评论不存在");
        }
        
        // 2. 检查是否为该用户的评论
        if (!review.getUserId().equals(userId)) {
            throw new Exception("无权修改此评论");
        }
        
        // 3. 检查评论状态，已删除的不允许修改
        if (review.getStatus() == Review.STATUS_DELETED) {
            throw new Exception("该评论已删除，无法修改");
        }
        
        // 4. 更新评论内容（用于AI审核）
        review.setComment(comment);
        review.setContent(comment); // 兼容旧字段
        
        // 5. 更新图片（如果提供了新图片）
        if (images != null) {
            review.setImages(images);
        }
        
        // 6. 执行AI审核
        RuleBasedReviewAuditor.AuditResult auditResult = reviewAuditor.audit(review);
        
        // 7. 如果AI审核拒绝（高风险），拒绝修改
        if (auditResult.getAuditResult() == 0) {
            String violationReason = auditResult.getRemark();
            throw new Exception("评论内容违规，无法修改。原因：" + violationReason);
        }
        
        // 8. 根据审核结果设置状态
        // auditResult = 1 (通过) → status = 1 (已发布)
        // auditResult = 2 (待人工复审) → status = 0 (待审核)
        if (auditResult.getAuditResult() == 1) {
            review.setStatus(1); // 已发布
        } else {
            review.setStatus(0); // 待审核（需人工复审）
        }
        review.setUpdatedAt(LocalDateTime.now());
        
        // 9. 保存修改
        boolean updateSuccess = this.updateById(review);
        if (!updateSuccess) {
            throw new Exception("修改评论失败");
        }
        
        // 10. 记录AI审核结果
        reviewAuditRecordService.recordAiAuditResult(
                review.getId(),
                review.getOrderId(),
                review.getUserId(),
                auditResult.getAuditResult(),
                auditResult.getHitRulesJson(),
                auditResult.getRiskLevel(),
                auditResult.getConfidence(),
                "用户修改评论 - " + auditResult.getRemark()
        );
        
        // 11. 发送通知给房东：用户修改了评论（仅当审核通过时）
        if (review.getStatus() == 1) {
            System.out.println("[评论修改通知] 审核通过，准备发送通知给房东，reviewId=" + review.getId());
            sendReviewUpdatedNotificationToLandlord(review);
        } else {
            System.out.println("[评论修改通知] 审核未通过，不发送通知，status=" + review.getStatus());
        }
        
        return true;
    }
    
    /**
     * 发送评论修改通知给房东
     */
    private void sendReviewUpdatedNotificationToLandlord(Review review) {
        try {
            System.out.println("[评论修改通知] 开始发送通知...");
            
            // 获取房源信息
            Property property = propertyMapper.selectById(review.getPropertyId());
            if (property == null || property.getLandlordId() == null) {
                System.out.println("[评论修改通知] 房源不存在或房东ID为空，propertyId=" + review.getPropertyId());
                return;
            }

            // 获取评论用户信息
            User reviewer = userMapper.selectById(review.getUserId());
            String reviewerName = reviewer != null ? reviewer.getName() : "用户";

            // 获取订单信息
            Order order = orderMapper.selectById(review.getOrderId());
            Long orderId = order != null ? order.getId() : null;

            // 构建通知消息
            String message = String.format("%s修改了对房源【%s】的评论，请查看。", 
                    reviewerName, property.getName());

            System.out.println("[评论修改通知] 发送通知: landlordId=" + property.getLandlordId() + ", orderId=" + orderId + ", message=" + message);

            // 发送通知给房东
            notificationService.createNotification(
                    property.getLandlordId(),  // 房东ID
                    "REVIEW_UPDATED",          // 通知类型
                    orderId,                   // 订单ID
                    property.getId(),          // 房源ID
                    message                    // 通知内容
            );
            
            System.out.println("[评论修改通知] 通知发送成功");
        } catch (Exception e) {
            System.out.println("[评论修改通知] 发送失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    @Transactional
    public int batchDeleteByUser(java.util.List<Long> reviewIds, Long userId) throws Exception {
        if (reviewIds == null || reviewIds.isEmpty()) {
            return 0;
        }
        
        int successCount = 0;
        for (Long reviewId : reviewIds) {
            Review review = this.getById(reviewId);
            if (review == null) {
                continue;
            }
            
            // 检查是否为该用户的评论
            if (!review.getUserId().equals(userId)) {
                throw new Exception("无权删除评论(ID:" + reviewId + ")");
            }
            
            // 软删除：将状态设为已删除
            review.setStatus(Review.STATUS_DELETED);
            review.setUpdatedAt(LocalDateTime.now());
            if (this.updateById(review)) {
                successCount++;
                // 发送通知给房东
                sendReviewDeletedNotificationToLandlord(review);
            }
        }
        
        return successCount;
    }
    
    /**
     * 发送评论删除通知给房东
     */
    private void sendReviewDeletedNotificationToLandlord(Review review) {
        try {
            // 获取房源信息
            Property property = propertyMapper.selectById(review.getPropertyId());
            if (property == null || property.getLandlordId() == null) {
                return;
            }

            // 获取评论用户信息
            User reviewer = userMapper.selectById(review.getUserId());
            String reviewerName = reviewer != null ? reviewer.getName() : "用户";

            // 构建通知消息
            String message = String.format("%s删除了对房源【%s】的评论。", 
                    reviewerName, property.getName());

            // 发送通知给房东（删除通知不需要订单ID，因为评论已删除）
            notificationService.createNotification(
                    property.getLandlordId(),  // 房东ID
                    "REVIEW_DELETED",          // 通知类型
                    null,                      // 不需要订单ID
                    property.getId(),          // 房源ID
                    message                    // 通知内容
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    @Transactional
    public int batchUpdateByUser(java.util.List<Review> reviews, Long userId) throws Exception {
        if (reviews == null || reviews.isEmpty()) {
            return 0;
        }
        
        int successCount = 0;
        for (Review updateReview : reviews) {
            if (updateReview.getId() == null) {
                continue;
            }
            
            Review review = this.getById(updateReview.getId());
            if (review == null) {
                continue;
            }
            
            // 检查是否为该用户的评论
            if (!review.getUserId().equals(userId)) {
                throw new Exception("无权修改评论(ID:" + updateReview.getId() + ")");
            }
            
            // 检查评论状态
            if (review.getStatus() == Review.STATUS_DELETED) {
                continue; // 跳过已删除的
            }
            
            // 更新评论内容
            if (updateReview.getComment() != null) {
                review.setComment(updateReview.getComment());
                review.setContent(updateReview.getComment());
            }
            review.setUpdatedAt(LocalDateTime.now());
            
            if (this.updateById(review)) {
                successCount++;
            }
        }
        
        return successCount;
    }

    @Override
    public Review getReviewWithUserInfo(Long reviewId) {
        Review review = this.getById(reviewId);
        if (review == null) {
            return null;
        }
        
        // 关联用户信息
        if (review.getUserId() != null) {
            User user = userMapper.selectById(review.getUserId());
            if (user != null) {
                review.setUserName(user.getName());
                review.setUserAvatar(user.getAvatar());
            }
        }
        
        // 关联房源信息
        if (review.getPropertyId() != null) {
            Property property = propertyMapper.selectById(review.getPropertyId());
            if (property != null) {
                review.setPropertyName(property.getName());
            }
        }
        
        return review;
    }

    @Override
    public Review getReviewByOrderIdWithUserInfo(Long orderId) {
        QueryWrapper<Review> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", orderId);
        Review review = this.getOne(queryWrapper);
        
        if (review == null) {
            return null;
        }
        
        // 关联用户信息
        if (review.getUserId() != null) {
            User user = userMapper.selectById(review.getUserId());
            if (user != null) {
                review.setUserName(user.getName());
                review.setUserAvatar(user.getAvatar());
            }
        }
        
        // 关联房源信息
        if (review.getPropertyId() != null) {
            Property property = propertyMapper.selectById(review.getPropertyId());
            if (property != null) {
                review.setPropertyName(property.getName());
            }
        }
        
        return review;
    }
}
