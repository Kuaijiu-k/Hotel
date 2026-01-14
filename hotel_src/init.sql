-- =====================================================
-- 民宿入住管理系统 - 数据库初始化脚本（简化版）
-- Hotel Management System - Database Initialization Script
-- =====================================================
-- 注意 / WARNING:
-- 本文件包含测试/演示用的用户密码（明文）
-- This file contains TEST/DEMO passwords in plain text
-- 生产环境请使用加密密码！
-- Use encrypted passwords in production!
-- =====================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS hotel_management DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE hotel_management;

-- 创建用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    name VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    role INT DEFAULT 2 COMMENT '角色：1-管理员，2-普通用户',
    status INT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 创建民宿表
CREATE TABLE IF NOT EXISTS properties (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '民宿名称',
    address VARCHAR(255) NOT NULL COMMENT '地址',
    description TEXT COMMENT '描述',
    room_count INT DEFAULT 0 COMMENT '房间数量',
    capacity INT DEFAULT 0 COMMENT '容纳人数',
    price_per_night DECIMAL(10, 2) DEFAULT 0.00 COMMENT '每晚价格',
    facilities TEXT COMMENT '设施（JSON格式）',
    images TEXT COMMENT '图片（JSON格式）',
    status INT DEFAULT 1 COMMENT '状态：0-下架，1-上架',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='民宿表';

-- 创建订单表
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL UNIQUE COMMENT '订单编号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    property_id BIGINT NOT NULL COMMENT '民宿ID',
    check_in_date DATE NOT NULL COMMENT '入住日期',
    check_out_date DATE NOT NULL COMMENT '退房日期',
    guest_count INT DEFAULT 1 COMMENT '入住人数',
    total_price DECIMAL(10, 2) DEFAULT 0.00 COMMENT '总价格',
    status INT DEFAULT 0 COMMENT '状态：0-待支付，1-已支付，2-已取消，3-已完成',
    remark TEXT COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (property_id) REFERENCES properties(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 插入初始数据
-- 管理员用户
INSERT INTO users (username, password, name, phone, email, role, status)
VALUES ('admin', 'admin123', '管理员', '13800138000', 'admin@example.com', 1, 1);

-- 测试用户
INSERT INTO users (username, password, name, phone, email, role, status)
VALUES ('user1', 'password123', '测试用户', '13900139000', 'user1@example.com', 2, 1);

-- 插入示例民宿数据
INSERT INTO properties (name, address, description, room_count, capacity, price_per_night, facilities, images, status)
VALUES 
('阳光海景民宿', '北京市朝阳区海滨路123号', '靠近海边的舒适民宿，视野开阔，设施齐全', 5, 10, 588.00, '["wifi","空调","冰箱","洗衣机","电视","厨房"]', '["image1.jpg","image2.jpg","image3.jpg"]', 1),
('城市中心公寓', '上海市静安区南京西路456号', '位于市中心的现代化公寓，交通便利', 3, 6, 458.00, '["wifi","空调","冰箱","洗衣机","电视"]', '["image4.jpg","image5.jpg"]', 1),
('山景别墅', '杭州市西湖区灵隐路789号', '山脚下的独立别墅，环境优美，适合度假', 8, 16, 1288.00, '["wifi","空调","冰箱","洗衣机","电视","厨房","泳池","花园"]', '["image6.jpg","image7.jpg","image8.jpg"]', 1);

-- 插入示例订单数据
INSERT INTO orders (order_no, user_id, property_id, check_in_date, check_out_date, guest_count, total_price, status, remark)
VALUES 
('ORD20230801001', 2, 1, '2023-08-15', '2023-08-18', 2, 1764.00, 1, '需要提前打扫房间'),
('ORD20230801002', 2, 2, '2023-09-01', '2023-09-03', 4, 916.00, 0, NULL);

-- 创建索引
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_orders_order_no ON orders(order_no);
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_property_id ON orders(property_id);
CREATE INDEX idx_properties_status ON properties(status);