-- 更新评论表，添加详细评分字段
-- 注意：如果字段已存在会报错，需要手动检查

ALTER TABLE reviews 
ADD COLUMN overall_rating DECIMAL(3,1) DEFAULT NULL COMMENT '综合评分（0-10分）' AFTER property_id,
ADD COLUMN service_rating DECIMAL(3,1) DEFAULT NULL COMMENT '服务评分（0-10分）' AFTER overall_rating,
ADD COLUMN cleanliness_rating DECIMAL(3,1) DEFAULT NULL COMMENT '清洁评分（0-10分）' AFTER service_rating,
ADD COLUMN facilities_rating DECIMAL(3,1) DEFAULT NULL COMMENT '设施评分（0-10分）' AFTER cleanliness_rating,
ADD COLUMN location_rating DECIMAL(3,1) DEFAULT NULL COMMENT '位置评分（0-10分）' AFTER facilities_rating,
ADD COLUMN comment TEXT COMMENT '评论内容' AFTER rating,
MODIFY COLUMN rating INT DEFAULT NULL COMMENT '星级评分（1-5分，兼容旧字段）',
MODIFY COLUMN status INT DEFAULT 1 COMMENT '状态：0-待审核，1-已发布，2-已隐藏';

