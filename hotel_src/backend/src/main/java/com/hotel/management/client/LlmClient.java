package com.hotel.management.client;

import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;

/**
 * 大语言模型客户端接口
 * 便于后续替换不同厂商的AI服务
 */
public interface LlmClient {
    /**
     * 发送消息并获取AI回复
     * @param request 包含用户消息的请求对象
     * @return AI回复结果
     */
    AiChatResponse sendMessage(AiChatRequest request);
}