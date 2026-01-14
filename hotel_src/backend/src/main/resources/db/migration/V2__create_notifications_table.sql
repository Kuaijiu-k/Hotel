-- 创建通知表
CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
  user_id BIGINT NOT NULL COMMENT '接收通知的用户ID',
  type VARCHAR(50) NOT NULL COMMENT '通知类型: payment/cancel/refund/confirm',
  order_id BIGINT COMMENT '关联订单ID',
  property_id BIGINT COMMENT '关联房源ID',
  message TEXT COMMENT '通知消息',
  is_read TINYINT DEFAULT 0 COMMENT '是否已读: 0未读 1已读',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_user_id (user_id),
  INDEX idx_is_read (is_read),
  INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知表';
