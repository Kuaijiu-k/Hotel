package com.hotel.management.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hotel.management.entity.SystemConfig;
import com.hotel.management.mapper.SystemConfigMapper;
import com.hotel.management.service.SystemConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统配置服务实现类
 */
@Service
public class SystemConfigServiceImpl extends ServiceImpl<SystemConfigMapper, SystemConfig> implements SystemConfigService {

    /**
     * 根据配置键获取配置
     */
    @Override
    public SystemConfig getByKey(String configKey) {
        QueryWrapper<SystemConfig> query = new QueryWrapper<>();
        query.eq("config_key", configKey);
        query.eq("status", 1); // 只查询启用的配置
        return this.getOne(query);
    }

    /**
     * 更新配置
     */
    @Override
    @Transactional
    public boolean updateConfig(String configKey, String configValue) {
        // 查询配置
        SystemConfig config = getByKey(configKey);
        if (config == null) {
            return false;
        }

        // 更新配置值和时间
        config.setConfigValue(configValue);
        config.setUpdatedAt(LocalDateTime.now());
        
        return this.updateById(config);
    }

    /**
     * 分页查询配置列表
     */
    @Override
    public IPage<SystemConfig> getConfigPage(Integer page, Integer pageSize, Integer configType, Integer status) {
        // 创建分页对象
        Page<SystemConfig> pageObj = new Page<>(page, pageSize);
        
        // 构建查询条件
        QueryWrapper<SystemConfig> query = new QueryWrapper<>();
        
        if (configType != null) {
            query.eq("config_type", configType);
        }
        
        if (status != null) {
            query.eq("status", status);
        }
        
        // 按更新时间倒序
        query.orderByDesc("updated_at");
        
        return this.page(pageObj, query);
    }

    /**
     * 批量更新配置
     */
    @Override
    @Transactional
    public boolean batchUpdateConfigs(List<SystemConfig> configs) {
        if (configs == null || configs.isEmpty()) {
            return false;
        }

        // 批量更新配置
        for (SystemConfig config : configs) {
            config.setUpdatedAt(LocalDateTime.now());
        }
        
        return this.updateBatchById(configs);
    }
}
