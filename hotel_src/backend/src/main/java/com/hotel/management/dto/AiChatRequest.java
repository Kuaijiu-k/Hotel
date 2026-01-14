package com.hotel.management.dto;

import lombok.Data;

/**
 * AI聊天请求DTO
 */
@Data
public class AiChatRequest {
    private String message;
    private String systemPrompt; // 系统提示词
    private Long userId;
}