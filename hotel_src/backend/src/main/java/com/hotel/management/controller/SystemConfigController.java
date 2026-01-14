package com.hotel.management.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hotel.management.common.Result;
import com.hotel.management.entity.SystemConfig;
import com.hotel.management.service.SystemConfigService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统配置管理控制器
 */
@RestController
@RequestMapping("/api/system/configs")
public class SystemConfigController {

    @Autowired
    private SystemConfigService systemConfigService;

    /**
     * 分页查询系统配置列表
     */
    @GetMapping
    public Result<IPage<SystemConfig>> getConfigList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer configType,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 分页查询配置列表
        IPage<SystemConfig> configPage = systemConfigService.getConfigPage(page, pageSize, configType, status);
        return Result.success(configPage);
    }

    /**
     * 根据配置键获取配置
     */
    @GetMapping("/key/{configKey}")
    public Result<SystemConfig> getConfigByKey(@PathVariable String configKey) {
        // 查询配置
        SystemConfig config = systemConfigService.getByKey(configKey);
        
        if (config == null) {
            return Result.error("配置不存在");
        }
        
        return Result.success(config);
    }

    /**
     * 获取配置详情
     */
    @GetMapping("/{id}")
    public Result<SystemConfig> getConfigById(
            @PathVariable Long id,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 查询配置
        SystemConfig config = systemConfigService.getById(id);
        if (config == null) {
            return Result.error("配置不存在");
        }

        return Result.success(config);
    }

    /**
     * 创建系统配置
     */
    @PostMapping
    public Result<SystemConfig> createConfig(
            @RequestBody SystemConfig config,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 设置创建时间和更新时间
        config.setCreatedAt(LocalDateTime.now());
        config.setUpdatedAt(LocalDateTime.now());

        // 保存配置
        boolean success = systemConfigService.save(config);
        if (!success) {
            return Result.error("创建配置失败");
        }

        return Result.success(config, "创建配置成功");
    }

    /**
     * 更新系统配置
     */
    @PutMapping("/{id}")
    public Result<SystemConfig> updateConfig(
            @PathVariable Long id,
            @RequestBody SystemConfig config,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 设置ID和更新时间
        config.setId(id);
        config.setUpdatedAt(LocalDateTime.now());

        // 更新配置
        boolean success = systemConfigService.updateById(config);
        if (!success) {
            return Result.error("更新配置失败");
        }

        return Result.success(config, "更新配置成功");
    }

    /**
     * 更新配置值（快捷方式）
     */
    @PutMapping("/value")
    public Result<String> updateConfigValue(
            @RequestParam String configKey,
            @RequestParam String configValue,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 更新配置值
        boolean success = systemConfigService.updateConfig(configKey, configValue);
        if (!success) {
            return Result.error("更新配置失败");
        }

        return Result.success(null, "更新配置成功");
    }

    /**
     * 批量更新配置
     */
    @PutMapping("/batch")
    public Result<String> batchUpdateConfigs(
            @RequestBody List<SystemConfig> configs,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 批量更新配置
        boolean success = systemConfigService.batchUpdateConfigs(configs);
        if (!success) {
            return Result.error("批量更新配置失败");
        }

        return Result.success(null, "批量更新配置成功");
    }

    /**
     * 删除系统配置
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteConfig(
            @PathVariable Long id,
            HttpServletRequest request) {

        // 验证Token
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error(401, "未登录或登录已过期");
        }

        // 删除配置
        boolean success = systemConfigService.removeById(id);
        if (!success) {
            return Result.error("删除配置失败");
        }

        return Result.success(null, "删除配置成功");
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 从请求中解析用户ID（使用mock token）
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        // 从Authorization头获取token
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }

        // 提取token
        String token = authorizationHeader.substring(7); // 去除"Bearer "前缀

        try {
            // 解析mock token格式："mock-token-{userId}-{timestamp}"
            String[] tokenParts = token.split("-");
            if (tokenParts.length < 3 || !tokenParts[0].equals("mock") || !tokenParts[1].equals("token")) {
                return null;
            }

            // 提取userId
            String userIdStr = tokenParts[2];
            return Long.parseLong(userIdStr);
        } catch (NumberFormatException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
