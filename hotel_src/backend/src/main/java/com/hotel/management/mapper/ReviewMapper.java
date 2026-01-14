package com.hotel.management.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hotel.management.entity.Review;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评论Mapper
 */
@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

}
