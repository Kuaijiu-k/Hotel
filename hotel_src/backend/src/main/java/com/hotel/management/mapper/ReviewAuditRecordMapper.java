package com.hotel.management.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hotel.management.entity.ReviewAuditRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评论审核记录Mapper接口
 * 继承BaseMapper，支持基本的CRUD操作
 */
@Mapper
public interface ReviewAuditRecordMapper extends BaseMapper<ReviewAuditRecord> {
    // 使用MyBatis-Plus默认方法即可
    // 如需自定义SQL，后续可在XML中扩展
}
