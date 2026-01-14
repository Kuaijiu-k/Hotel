package com.hotel.management.utils;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 用户意图检测器
 * 用于识别用户问题意图（基于关键词规则）
 */
@Component
public class UserIntentDetector {

    /**
     * 意图类型枚举
     */
    public enum IntentType {
        BOOKING_INFO,      // 预订信息查询
        PROPERTY_INFO,     // 房源信息查询
        GENERAL_QA         // 一般问答
    }

    /**
     * 识别用户问题意图
     *
     * @param question 用户问题
     * @return 意图类型
     */
    public IntentType detectIntent(String question) {
        if (question == null || question.trim().isEmpty()) {
            return IntentType.GENERAL_QA;
        }

        String lowerQuestion = question.toLowerCase();

        // 检查预订信息相关的关键词
        List<String> bookingKeywords = Arrays.asList(
            "入住", "退房", "订单", "预订", "房间", "时间", "check in", "check out", "入住房间", "退房时间", "入住时间"
        );

        // 检查房源信息相关的关键词
        List<String> propertyKeywords = Arrays.asList(
            "房源", "房间", "民宿", "住宿", "房屋", "酒店", "客栈", "旅馆", "住宿信息", "房间信息", "房源信息", 
            "地址", "位置", "简介", "名称", "设施", "价格", "描述", "基本信息", "详情", "介绍", "特色", "服务"
        );

        // 统计关键词出现次数
        int bookingKeywordCount = 0;
        for (String keyword : bookingKeywords) {
            if (lowerQuestion.contains(keyword.toLowerCase())) {
                bookingKeywordCount++;
            }
        }

        int propertyKeywordCount = 0;
        for (String keyword : propertyKeywords) {
            if (lowerQuestion.contains(keyword.toLowerCase())) {
                propertyKeywordCount++;
            }
        }

        // 根据关键词出现频率判断意图
        if (bookingKeywordCount > propertyKeywordCount && bookingKeywordCount > 0) {
            return IntentType.BOOKING_INFO;
        } else if (propertyKeywordCount > bookingKeywordCount && propertyKeywordCount > 0) {
            return IntentType.PROPERTY_INFO;
        } else {
            // 如果无法明确判断，检查是否有明显的预订信息关键词
            if (containsBookingRelatedWords(lowerQuestion)) {
                return IntentType.BOOKING_INFO;
            } else if (containsPropertyRelatedWords(lowerQuestion)) {
                return IntentType.PROPERTY_INFO;
            } else {
                return IntentType.GENERAL_QA;
            }
        }
    }

    /**
     * 检查是否包含预订相关信息关键词
     */
    private boolean containsBookingRelatedWords(String question) {
        List<String> bookingWords = Arrays.asList(
            "入住", "退房", "订单", "预订", "房间", "时间", "check in", "check out", "入住房间", "退房时间", "入住时间"
        );
        
        for (String word : bookingWords) {
            if (question.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查是否包含房源相关信息关键词
     */
    private boolean containsPropertyRelatedWords(String question) {
        List<String> propertyWords = Arrays.asList(
            "房源", "房间", "民宿", "住宿", "房屋", "酒店", "客栈", "旅馆", "住宿信息", "房间信息", "房源信息", 
            "地址", "位置", "简介", "名称", "设施", "价格", "描述", "基本信息", "详情", "介绍", "特色", "服务"
        );
        
        for (String word : propertyWords) {
            if (question.contains(word)) {
                return true;
            }
        }
        return false;
    }
}