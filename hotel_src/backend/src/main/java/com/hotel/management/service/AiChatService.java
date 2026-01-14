package com.hotel.management.service;

import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;

/**
 * AI聊天服务接口
 */
public interface AiChatService {
    /**
     * 处理AI聊天请求
     * @param request 包含用户消息的请求对象
     * @return AI回复结果
     */
    AiChatResponse chat(AiChatRequest request);
}