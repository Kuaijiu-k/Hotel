package com.hotel.management.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hotel.management.entity.SystemConfig;

import java.util.List;

/**
 * 系统配置服务接口
 */
public interface SystemConfigService extends IService<SystemConfig> {

    /**
     * 根据配置键获取配置
     */
    SystemConfig getByKey(String configKey);

    /**
     * 更新配置
     */
    boolean updateConfig(String configKey, String configValue);

    /**
     * 分页查询配置列表
     */
    IPage<SystemConfig> getConfigPage(Integer page, Integer pageSize, Integer configType, Integer status);

    /**
     * 批量更新配置
     */
    boolean batchUpdateConfigs(List<SystemConfig> configs);
}
