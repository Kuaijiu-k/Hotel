package com.hotel.management.dto;

import lombok.Data;

/**
 * AI聊天响应DTO
 */
@Data
public class AiChatResponse {
    private String reply;
    private boolean success;
    private String errorMessage;
    
    public static AiChatResponse success(String reply) {
        AiChatResponse response = new AiChatResponse();
        response.setReply(reply);
        response.setSuccess(true);
        return response;
    }
    
    public static AiChatResponse success(String reply, boolean success) {
        AiChatResponse response = new AiChatResponse();
        response.setReply(reply);
        response.setSuccess(success);
        return response;
    }
    
    public static AiChatResponse error(String errorMessage) {
        AiChatResponse response = new AiChatResponse();
        response.setErrorMessage(errorMessage);
        response.setSuccess(false);
        return response;
    }
}