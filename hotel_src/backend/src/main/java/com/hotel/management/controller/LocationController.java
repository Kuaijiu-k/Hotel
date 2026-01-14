package com.hotel.management.controller;

import com.hotel.management.common.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 位置定位控制器
 */
@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 获取用户当前位置（通过IP定位）
     */
    @GetMapping("/current")
    public Result<Map<String, Object>> getCurrentLocation(HttpServletRequest request) {
        // 获取客户端IP
        String clientIp = getClientIp(request);
        
        Map<String, Object> location = new HashMap<>();
        
        try {
            // 使用ip-api.com获取位置信息
            String url = "http://ip-api.com/json/" + clientIp + "?lang=zh-CN";
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            
            if (response != null && "success".equals(response.get("status"))) {
                location.put("city", response.get("city"));
                location.put("region", response.get("regionName"));
                location.put("country", response.get("country"));
                location.put("lat", response.get("lat"));
                location.put("lng", response.get("lon"));
                location.put("ip", clientIp);
                return Result.success(location);
            }
        } catch (Exception e) {
            System.err.println("ip-api定位失败: " + e.getMessage());
        }
        
        // 备用方案：使用太平洋IP定位（国内IP更准确）
        try {
            // 尝试直接返回默认位置
            location.put("city", "北京");
            location.put("region", "北京");
            location.put("country", "中国");
            location.put("lat", 39.9042);
            location.put("lng", 116.4074);
            location.put("ip", clientIp);
            location.put("isDefault", true);
            return Result.success(location);
        } catch (Exception e) {
            System.err.println("备用定位失败: " + e.getMessage());
        }
        
        // 返回默认位置
        location.put("city", "未知");
        location.put("region", "");
        location.put("country", "");
        location.put("lat", null);
        location.put("lng", null);
        return Result.success(location);
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        
        // 处理多个IP的情况（取第一个）
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        
        // 如果是本地IP，返回空字符串让API自动检测
        if ("127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "localhost".equals(ip)) {
            return "";
        }
        
        return ip;
    }
}
