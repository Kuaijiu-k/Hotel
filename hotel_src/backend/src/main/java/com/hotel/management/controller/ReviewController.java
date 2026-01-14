package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hotel.management.common.Result;
import com.hotel.management.dto.ReviewAuditDTO;
import com.hotel.management.entity.Review;
import com.hotel.management.entity.User;
import com.hotel.management.service.ReviewService;
import com.hotel.management.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 评论控制器
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private UserService userService;

    /**
     * 获取房源评论列表（分页）
     */
    @GetMapping("/property/{propertyId}")
    public Result<IPage<Review>> getPropertyReviews(
            @PathVariable Long propertyId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "5") Integer pageSize) {
        IPage<Review> reviews = reviewService.getPropertyReviews(propertyId, page, pageSize);
        return Result.success(reviews);
    }

    /**
     * 获取单个评论详情
     */
    @GetMapping("/{reviewId}")
    public Result<Review> getReviewDetail(@PathVariable Long reviewId) {
        Review review = reviewService.getReviewWithUserInfo(reviewId);
        if (review == null) {
            return Result.error("评论不存在");
        }
        return Result.success(review);
    }

    /**
     * 根据订单ID获取评论
     */
    @GetMapping("/order/{orderId}")
    public Result<Review> getReviewByOrderId(@PathVariable Long orderId) {
        Review review = reviewService.getReviewByOrderIdWithUserInfo(orderId);
        if (review == null) {
            return Result.error("该订单暂无评论");
        }
        return Result.success(review);
    }

    /**
     * 创建评论（完整版 - 带AI审核和通知）
     */
    @PostMapping
    public Result createReview(@RequestBody Review review, HttpServletRequest request) {
        // 1. 获取当前登录用户ID
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 2. 调用完整版的createReview方法（包含AI审核 + 审核记录 + 房东通知）
        try {
            Review createdReview = reviewService.createReview(review, userId);
            
            // 3. 根据评论状态返回不同提示
            if (createdReview.getStatus() == 1) {
                return Result.success("评论发布成功");
            } else {
                return Result.success("评论已提交，正在等待审核");
            }
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取房源评分统计
     */
    @GetMapping("/property/{propertyId}/statistics")
    public Result<Map<String, Object>> getPropertyRatingStatistics(@PathVariable Long propertyId) {
        Map<String, Object> statistics = reviewService.getPropertyRatingStatistics(propertyId);
        return Result.success(statistics);
    }

    /**
     * 检查用户是否可以评论订单
     */
    @GetMapping("/check/{orderId}")
    public Result<Map<String, Object>> checkReviewEligibility(
            @PathVariable Long orderId,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        Map<String, Object> result = reviewService.checkReviewEligibility(orderId, userId);
        return Result.success(result);
    }

    /**
     * 房东回复评论
     */
    @PostMapping("/{reviewId}/reply")
    public Result replyReview(
            @PathVariable Long reviewId,
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        String replyContent = params.get("replyContent");
        try {
            boolean success = reviewService.replyReview(reviewId, userId, replyContent);
            return success ? Result.success("回复成功") : Result.error("回复失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核评论（管理员 - 旧版）
     */
    @PutMapping("/{reviewId}/audit")
    public Result auditReview(
            @PathVariable Long reviewId,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        Integer status = (Integer) params.get("status");
        String reason = (String) params.get("reason");
        
        boolean success = reviewService.auditReview(reviewId, status, reason);
        return success ? Result.success("审核成功") : Result.error("审核失败");
    }

    /**
     * 管理员人工审核评论（新版 - 带审核记录）
     * 
     * @param reviewId 评论ID
     * @param dto      审核参数（auditResult, remark）
     * @param request  HTTP请求
     * @return 审核结果
     */
    @PutMapping("/{reviewId}/audit/admin")
    public Result auditReviewByAdmin(
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewAuditDTO dto,
            HttpServletRequest request) {
        
        // 1. 获取当前登录用户ID
        Long auditorId = getUserIdFromToken(request);
        if (auditorId == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        
        // 2. 获取审核员角色
        User auditor = userService.getById(auditorId);
        if (auditor == null) {
            return Result.error(401, "用户不存在");
        }
        
        // 3. 校验是否为管理员（role = 1）
        if (auditor.getRole() != 1) {
            return Result.error(403, "无权进行审核操作，仅管理员可操作");
        }
        
        // 4. 调用Service执行审核
        try {
            boolean success = reviewService.auditReviewByAdmin(
                    reviewId,
                    dto.getAuditResult(),
                    dto.getRemark(),
                    auditorId,
                    auditor.getRole()
            );
            return success ? Result.success("审核成功") : Result.error("审核失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取待审核评论列表（管理员）
     */
    @GetMapping("/pending")
    public Result<IPage<Review>> getPendingReviews(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        IPage<Review> reviews = reviewService.getPendingReviews(page, pageSize);
        return Result.success(reviews);
    }

    /**
     * 获取用户的评论列表（我的评论）
     */
    @GetMapping("/my")
    public Result<IPage<Review>> getMyReviews(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        IPage<Review> reviews = reviewService.getMyReviews(userId, page, pageSize);
        return Result.success(reviews);
    }

    /**
     * 用户修改自己的评论（支持修改内容和图片）
     */
    @PutMapping("/{reviewId}/user")
    public Result updateReviewByUser(
            @PathVariable Long reviewId,
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        String comment = params.get("comment");
        if (comment == null || comment.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }
        
        // 获取图片参数（可为null）
        String images = params.get("images");

        try {
            boolean success = reviewService.updateReviewByUser(reviewId, userId, comment, images);
            if (success) {
                // 查询修改后的评论状态
                Review review = reviewService.getById(reviewId);
                if (review != null && review.getStatus() == 1) {
                    return Result.success("修改成功");
                } else {
                    return Result.success("修改成功，正在等待审核");
                }
            } else {
                return Result.error("修改失败");
            }
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量删除评论（软删除）
     */
    @DeleteMapping("/batch")
    public Result batchDeleteReviews(
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        @SuppressWarnings("unchecked")
        java.util.List<Integer> ids = (java.util.List<Integer>) params.get("ids");
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的评论");
        }

        // 转Long类型
        java.util.List<Long> reviewIds = ids.stream()
                .map(id -> Long.valueOf(id))
                .collect(java.util.stream.Collectors.toList());

        try {
            int count = reviewService.batchDeleteByUser(reviewIds, userId);
            return Result.success("成功删除" + count + "条评论");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量修改评论
     */
    @PutMapping("/batch")
    public Result batchUpdateReviews(
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> reviewMaps = 
                (java.util.List<Map<String, Object>>) params.get("reviews");
        if (reviewMaps == null || reviewMaps.isEmpty()) {
            return Result.error("请选择要修改的评论");
        }

        // 转换为Review对象
        java.util.List<com.hotel.management.entity.Review> reviews = reviewMaps.stream()
                .map(map -> {
                    com.hotel.management.entity.Review review = new com.hotel.management.entity.Review();
                    review.setId(Long.valueOf(map.get("id").toString()));
                    review.setComment((String) map.get("comment"));
                    return review;
                })
                .collect(java.util.stream.Collectors.toList());

        try {
            int count = reviewService.batchUpdateByUser(reviews, userId);
            return Result.success("成功修改" + count + "条评论");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从Token中获取用户ID（解析mock token）
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        // 从Authorization头获取token
        String authorizationHeader = request.getHeader("Authorization");
        System.out.println("ReviewController - Authorization头: " + authorizationHeader);
        
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            System.out.println("ReviewController - Authorization头为空或不以Bearer开头");
            return null;
        }
        
        // 提取token
        String token = authorizationHeader.substring(7); // 去除"Bearer "前缀
        System.out.println("ReviewController - 提取的token: " + token);
        
        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            System.out.println("ReviewController - token分割后长度: " + tokenParts.length);
            if (tokenParts.length > 0) {
                System.out.println("ReviewController - tokenParts[0]: " + tokenParts[0]);
            }
            if (tokenParts.length > 1) {
                System.out.println("ReviewController - tokenParts[1]: " + tokenParts[1]);
            }
            if (tokenParts.length > 2) {
                System.out.println("ReviewController - tokenParts[2]: " + tokenParts[2]);
            }
            
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                System.out.println("ReviewController - token格式不正确");
                return null;
            }
            
            // 提取userId
            String userIdStr = tokenParts[2];
            Long userId = Long.parseLong(userIdStr);
            System.out.println("ReviewController - 解析出的userId: " + userId);
            return userId;
        } catch (NumberFormatException e) {
            System.out.println("ReviewController - NumberFormatException: " + e.getMessage());
            return null;
        } catch (Exception e) {
            System.out.println("ReviewController - Exception: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
