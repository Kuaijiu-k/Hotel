-- 系统配置表
CREATE TABLE IF NOT EXISTS `system_configs` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(100) NOT NULL COMMENT '配置键',
  `config_value` text COMMENT '配置值',
  `description` varchar(255) DEFAULT NULL COMMENT '配置描述',
  `config_type` int DEFAULT '2' COMMENT '配置类型：1-系统配置，2-业务配置',
  `status` int DEFAULT '1' COMMENT '是否启用：0-禁用，1-启用',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`),
  KEY `idx_config_type` (`config_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数配置表';

-- 插入默认系统配置
INSERT INTO `system_configs` (`config_key`, `config_value`, `description`, `config_type`, `status`) VALUES
('system.name', '民宿管理系统', '系统名称', 1, 1),
('system.version', '1.0.0', '系统版本', 1, 1),
('system.maintenance_mode', 'false', '维护模式', 1, 1),
('order.auto_cancel_hours', '24', '订单自动取消时间（小时）', 2, 1),
('order.refund_days', '7', '退款天数限制', 2, 1),
('payment.timeout_minutes', '30', '支付超时时间（分钟）', 2, 1),
('review.min_days_after_checkout', '1', '退房后多少天才能评论', 2, 1),
('log.retention_days', '90', '日志保留天数', 1, 1);

-- 操作日志表已存在，如果需要可以运行：
-- CREATE TABLE IF NOT EXISTS `audit_logs` (
--   `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
--   `operator_id` bigint DEFAULT NULL COMMENT '操作人ID',
--   `operator_name` varchar(100) DEFAULT NULL COMMENT '操作人姓名',
--   `operation_type` varchar(50) DEFAULT NULL COMMENT '操作类型',
--   `operation_module` varchar(50) DEFAULT NULL COMMENT '操作模块',
--   `operation_desc` varchar(255) DEFAULT NULL COMMENT '操作描述',
--   `request_params` text COMMENT '请求参数（JSON格式）',
--   `ip_address` varchar(50) DEFAULT NULL COMMENT 'IP地址',
--   `user_agent` text COMMENT '用户代理',
--   `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
--   PRIMARY KEY (`id`),
--   KEY `idx_operator_id` (`operator_id`),
--   KEY `idx_operation_type` (`operation_type`),
--   KEY `idx_operation_module` (`operation_module`),
--   KEY `idx_created_at` (`created_at`)
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作日志表';
