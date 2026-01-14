-- =====================================================
-- 民宿入住管理系统 - 数据库初始化脚本
-- 版本: v1.1.0
-- 更新时间: 2026-01
-- 数据库: MySQL 8.0+
-- 字符集: utf8mb4
-- =====================================================
-- 注意 / WARNING:
-- 本文件包含测试/演示用的用户密码（明文）
-- This file contains TEST/DEMO passwords in plain text
-- 生产环境请使用加密密码！
-- Use encrypted passwords in production!
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS hotel_management 
    DEFAULT CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;

USE hotel_management;

-- =====================================================
-- 第一部分：数据表结构定义
-- =====================================================

-- -----------------------------------------------------
-- 1. 用户表 (users)
-- 存储系统所有用户信息，包括管理员、房东、普通用户
-- -----------------------------------------------------
DROP TABLE IF EXISTS users;
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名（登录账号）',
    password VARCHAR(255) NOT NULL COMMENT '密码（明文存储，生产环境应加密）',
    name VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    identity_card VARCHAR(20) DEFAULT NULL COMMENT '身份证号',
    avatar VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    role INT DEFAULT 2 COMMENT '角色：1-管理员，2-普通用户，3-房东',
    status INT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -----------------------------------------------------
-- 2. 房源表 (properties)
-- 存储民宿房源信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS properties;
CREATE TABLE properties (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '房源ID',
    landlord_id BIGINT NOT NULL COMMENT '房东ID（关联users表）',
    name VARCHAR(100) NOT NULL COMMENT '房源名称',
    address VARCHAR(255) NOT NULL COMMENT '详细地址',
    city VARCHAR(50) DEFAULT NULL COMMENT '城市',
    district VARCHAR(50) DEFAULT NULL COMMENT '区域/区县',
    description TEXT COMMENT '房源描述',
    room_count INT DEFAULT 1 COMMENT '房间总数量',
    bedroom_count INT DEFAULT 1 COMMENT '卧室数量',
    bathroom_count INT DEFAULT 1 COMMENT '卫生间数量',
    capacity INT DEFAULT 2 COMMENT '最大容纳人数',
    base_price DECIMAL(10, 2) DEFAULT 0.00 COMMENT '基础价格（每晚）',
    cleaning_fee DECIMAL(10, 2) DEFAULT 0.00 COMMENT '清洁费',
    service_fee DECIMAL(10, 2) DEFAULT 0.00 COMMENT '服务费',
    min_stay INT DEFAULT 1 COMMENT '最少入住天数',
    max_stay INT DEFAULT 30 COMMENT '最多入住天数',
    facilities TEXT COMMENT '设施列表（JSON格式，如：["WiFi","空调","洗衣机"]）',
    images TEXT COMMENT '图片URL列表（JSON格式）',
    status INT DEFAULT 0 COMMENT '状态：0-待审核，1-已上线，2-已下线，3-审核失败',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (landlord_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房源表';

-- -----------------------------------------------------
-- 3. 房源价格日历表 (property_price_calendar)
-- 存储房源每日的自定义价格
-- -----------------------------------------------------
DROP TABLE IF EXISTS property_price_calendar;
CREATE TABLE property_price_calendar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '记录ID',
    property_id BIGINT NOT NULL COMMENT '房源ID',
    date DATE NOT NULL COMMENT '日期',
    price DECIMAL(10, 2) NOT NULL COMMENT '当日价格',
    price_type INT DEFAULT 1 COMMENT '价格类型：1-常规价，2-节假日价，3-特惠价',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_property_date (property_id, date),
    FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房源价格日历表';

-- -----------------------------------------------------
-- 4. 房态库存日历表 (property_availability_calendar)
-- 存储房源每日的可用状态和剩余库存
-- -----------------------------------------------------
DROP TABLE IF EXISTS property_availability_calendar;
CREATE TABLE property_availability_calendar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '记录ID',
    property_id BIGINT NOT NULL COMMENT '房源ID',
    date DATE NOT NULL COMMENT '日期',
    availability_status INT DEFAULT 1 COMMENT '可用状态：0-不可用/已关闭，1-可用',
    remaining_rooms INT DEFAULT 1 COMMENT '剩余可预订房间数',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_property_date (property_id, date),
    FOREIGN KEY (property_id) REFERENCES properties(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房态库存日历表';

-- -----------------------------------------------------
-- 5. 订单表 (orders)
-- 存储用户预订订单信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS orders;
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '订单ID',
    order_no VARCHAR(50) NOT NULL UNIQUE COMMENT '订单编号（格式：ORD+时间戳+随机数）',
    user_id BIGINT NOT NULL COMMENT '下单用户ID',
    property_id BIGINT NOT NULL COMMENT '房源ID',
    landlord_id BIGINT NOT NULL COMMENT '房东ID',
    check_in_date DATE NOT NULL COMMENT '入住日期',
    check_out_date DATE NOT NULL COMMENT '退房日期',
    total_nights INT NOT NULL COMMENT '入住总晚数',
    guest_count INT DEFAULT 1 COMMENT '入住人数',
    base_amount DECIMAL(10, 2) DEFAULT 0.00 COMMENT '房费金额（各日价格累加）',
    cleaning_fee DECIMAL(10, 2) DEFAULT 0.00 COMMENT '清洁费',
    service_fee DECIMAL(10, 2) DEFAULT 0.00 COMMENT '服务费',
    total_amount DECIMAL(10, 2) DEFAULT 0.00 COMMENT '订单总金额',
    status INT DEFAULT 0 COMMENT '订单状态：0-待支付，1-已支付待确认，2-已确认，3-已取消，4-已完成，5-已退款',
    guest_name VARCHAR(50) DEFAULT NULL COMMENT '入住人姓名',
    guest_phone VARCHAR(20) DEFAULT NULL COMMENT '入住人手机号',
    remark TEXT COMMENT '用户备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (property_id) REFERENCES properties(id),
    FOREIGN KEY (landlord_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- -----------------------------------------------------
-- 6. 订单状态日志表 (order_status_logs)
-- 记录订单状态变更历史
-- -----------------------------------------------------
DROP TABLE IF EXISTS order_status_logs;
CREATE TABLE order_status_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '日志ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    old_status INT DEFAULT NULL COMMENT '变更前状态',
    new_status INT NOT NULL COMMENT '变更后状态',
    operator_id BIGINT DEFAULT NULL COMMENT '操作人ID',
    operator_type INT DEFAULT 1 COMMENT '操作人类型：1-系统自动，2-用户操作，3-管理员操作',
    remark TEXT COMMENT '变更备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (operator_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态日志表';

-- -----------------------------------------------------
-- 7. 支付记录表 (payments)
-- 存储订单支付信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS payments;
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '支付记录ID',
    payment_no VARCHAR(50) NOT NULL UNIQUE COMMENT '支付流水号',
    order_id BIGINT NOT NULL COMMENT '关联订单ID',
    user_id BIGINT NOT NULL COMMENT '支付用户ID',
    amount DECIMAL(10, 2) NOT NULL COMMENT '支付金额',
    payment_method INT DEFAULT 1 COMMENT '支付方式：1-微信支付，2-支付宝，3-银行卡',
    payment_status INT DEFAULT 0 COMMENT '支付状态：0-待支付，1-支付成功，2-支付失败',
    transaction_id VARCHAR(100) DEFAULT NULL COMMENT '第三方交易流水号',
    payment_time DATETIME DEFAULT NULL COMMENT '支付成功时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- -----------------------------------------------------
-- 8. 退款记录表 (refunds)
-- 存储订单退款信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS refunds;
CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '退款记录ID',
    refund_no VARCHAR(50) NOT NULL UNIQUE COMMENT '退款流水号',
    order_id BIGINT NOT NULL COMMENT '关联订单ID',
    payment_id BIGINT NOT NULL COMMENT '关联支付记录ID',
    user_id BIGINT NOT NULL COMMENT '申请退款用户ID',
    amount DECIMAL(10, 2) NOT NULL COMMENT '退款金额',
    refund_status INT DEFAULT 0 COMMENT '退款状态：0-申请中，1-退款成功，2-退款失败/拒绝',
    reason TEXT COMMENT '退款原因',
    transaction_id VARCHAR(100) DEFAULT NULL COMMENT '第三方退款交易号',
    refund_time DATETIME DEFAULT NULL COMMENT '退款成功时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款记录表';

-- -----------------------------------------------------
-- 9. 评论表 (reviews)
-- 存储用户对房源的评价信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS reviews;
CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '评论ID',
    order_id BIGINT NOT NULL UNIQUE COMMENT '关联订单ID（一个订单只能评价一次）',
    user_id BIGINT NOT NULL COMMENT '评论用户ID',
    property_id BIGINT NOT NULL COMMENT '评论房源ID',
    rating INT NOT NULL COMMENT '评分（1-5星）',
    content TEXT COMMENT '评论内容',
    images TEXT COMMENT '评论图片（JSON格式）',
    reply_content TEXT COMMENT '房东回复内容',
    reply_time DATETIME DEFAULT NULL COMMENT '房东回复时间',
    status INT DEFAULT 0 COMMENT '状态：0-待审核，1-已发布，2-已隐藏，3-已删除',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (property_id) REFERENCES properties(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- -----------------------------------------------------
-- 10. 系统操作日志表 (audit_logs)
-- 记录重要系统操作，用于审计追踪
-- -----------------------------------------------------
DROP TABLE IF EXISTS audit_logs;
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '日志ID',
    operator_id BIGINT DEFAULT NULL COMMENT '操作人ID',
    operator_name VARCHAR(50) DEFAULT NULL COMMENT '操作人姓名',
    operation_type VARCHAR(50) NOT NULL COMMENT '操作类型（如：LOGIN, CREATE, UPDATE, DELETE）',
    operation_module VARCHAR(50) NOT NULL COMMENT '操作模块（如：USER, PROPERTY, ORDER）',
    operation_desc TEXT COMMENT '操作描述',
    request_params TEXT COMMENT '请求参数（JSON格式）',
    ip_address VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
    user_agent VARCHAR(255) DEFAULT NULL COMMENT '用户代理',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    FOREIGN KEY (operator_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作日志表';

-- -----------------------------------------------------
-- 11. 通知表 (notifications)
-- 存储系统向用户发送的通知信息
-- -----------------------------------------------------
DROP TABLE IF EXISTS `notifications`;
CREATE TABLE `notifications`  (
  `id` bigint(0) NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `user_id` bigint(0) NOT NULL COMMENT '接收通知的用户ID',
  `type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知类型',
  `order_id` bigint(0) NULL DEFAULT NULL COMMENT '关联订单ID',
  `property_id` bigint(0) NULL DEFAULT NULL COMMENT '关联房源ID',
  `message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '通知消息',
  `is_read` tinyint(0) NULL DEFAULT 0 COMMENT '是否已读',
  `created_at` datetime(0) NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_is_read`(`is_read`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 28 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
-- =====================================================
-- 第二部分：索引优化
-- =====================================================

-- 用户表索引
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_phone ON users(phone);
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_status ON users(status);

-- 房源表索引
CREATE INDEX idx_properties_landlord_id ON properties(landlord_id);
CREATE INDEX idx_properties_city ON properties(city);
CREATE INDEX idx_properties_status ON properties(status);
CREATE INDEX idx_properties_base_price ON properties(base_price);

-- 日历表索引
CREATE INDEX idx_price_calendar_property_date ON property_price_calendar(property_id, date);
CREATE INDEX idx_availability_calendar_property_date ON property_availability_calendar(property_id, date);

-- 订单表索引
CREATE INDEX idx_orders_order_no ON orders(order_no);
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_property_id ON orders(property_id);
CREATE INDEX idx_orders_landlord_id ON orders(landlord_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_check_in_date ON orders(check_in_date);
CREATE INDEX idx_orders_created_at ON orders(created_at);

-- 订单日志索引
CREATE INDEX idx_order_logs_order_id ON order_status_logs(order_id);

-- 支付表索引
CREATE INDEX idx_payments_order_id ON payments(order_id);
CREATE INDEX idx_payments_payment_no ON payments(payment_no);
CREATE INDEX idx_payments_status ON payments(payment_status);

-- 退款表索引
CREATE INDEX idx_refunds_order_id ON refunds(order_id);
CREATE INDEX idx_refunds_refund_no ON refunds(refund_no);
CREATE INDEX idx_refunds_status ON refunds(refund_status);

-- 评论表索引
CREATE INDEX idx_reviews_property_id ON reviews(property_id);
CREATE INDEX idx_reviews_user_id ON reviews(user_id);
CREATE INDEX idx_reviews_rating ON reviews(rating);
CREATE INDEX idx_reviews_status ON reviews(status);

-- 审计日志索引
CREATE INDEX idx_audit_logs_operator_id ON audit_logs(operator_id);
CREATE INDEX idx_audit_logs_operation_type ON audit_logs(operation_type);
CREATE INDEX idx_audit_logs_operation_module ON audit_logs(operation_module);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

-- -----------------------------------------------------
-- 12. 评论审核记录表 (review_audit_records)
-- 用于存储AI自动审核和人工审核的全过程记录
-- -----------------------------------------------------
DROP TABLE IF EXISTS review_audit_records;
CREATE TABLE review_audit_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    review_id BIGINT NOT NULL COMMENT '评论id',
    order_id BIGINT COMMENT '订单ID',
    user_id BIGINT COMMENT '评论用户ID',
    audit_type INT NOT NULL COMMENT '审核类型：1-AI自动审核，2-人工审核',
    audit_result INT NOT NULL COMMENT '审核结果：0-拒绝，1-通过，2-待人工复审',
    hit_rules TEXT COMMENT '命中的审核规则（JSON数组字符串）',
    risk_level INT COMMENT '风险等级：1-低，2-中，3-高',
    confidence DECIMAL(3,2) COMMENT 'AI审核置信度（0.00-1.00）',
    auditor_id BIGINT COMMENT '审核员ID（人工审核时记录）',
    auditor_role INT COMMENT '审核员角色',
    remark TEXT COMMENT '审核备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论审核记录表';

-- 评论审核记录表索引
CREATE INDEX idx_review_audit_review_id ON review_audit_records(review_id);
CREATE INDEX idx_review_audit_audit_type ON review_audit_records(audit_type);
CREATE INDEX idx_review_audit_audit_result ON review_audit_records(audit_result);
CREATE INDEX idx_review_audit_created_at ON review_audit_records(created_at);

-- =====================================================
-- 第三部分：初始数据
-- =====================================================

-- 管理员账号（拥有系统全部权限）
INSERT INTO users (username, password, name, phone, email, role, status) VALUES 
('admin', 'admin123', '系统管理员', '13800138000', 'admin@hotel.com', 1, 1);

-- 测试普通用户（可浏览预订房源）
INSERT INTO users (username, password, name, phone, email, role, status) VALUES 
('user1', 'password123', '张三', '13900139001', 'user1@hotel.com', 2, 1),
('user2', 'password123', '李四', '13900139002', 'user2@hotel.com', 2, 1);

-- 测试房东账号（可发布管理房源）
INSERT INTO users (username, password, name, phone, email, role, status) VALUES 
('landlord1', 'password123', '王房东', '13700137001', 'landlord1@hotel.com', 3, 1),
('landlord2', 'password123', '刘房东', '13700137002', 'landlord2@hotel.com', 3, 1);

-- =====================================================
-- 脚本执行完成
-- =====================================================
-- 默认账号信息:
-- +----------+------------+-------------+--------+
-- | 角色     | 用户名     | 密码        | 说明   |
-- +----------+------------+-------------+--------+
-- | 管理员   | admin      | admin123    | 全权限 |
-- | 普通用户 | user1      | password123 | 预订   |
-- | 普通用户 | user2      | password123 | 预订   |
-- | 房东     | landlord1  | password123 | 发布   |
-- | 房东     | landlord2  | password123 | 发布   |
-- +----------+------------+-------------+--------+
-- =====================================================
