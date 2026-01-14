package com.hotel.management.client.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.management.client.LlmClient;
import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * 通义千问大语言模型客户端实现
 */
@Component
@Slf4j
public class QwenLlmClient implements LlmClient {

    @Value("${ai.qwen.api-key}")
    private String apiKey;

    @Value("${ai.qwen.base-url}")
    private String baseUrl;

    @Value("${ai.qwen.model}")
    private String model;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public AiChatResponse sendMessage(AiChatRequest request) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            String url = baseUrl + "/services/aigc/text-generation/generation";

            // 1️⃣ Header（⚠️ 关键）
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // 2️⃣ messages
            List<Map<String, String>> messages = new ArrayList<>();
            
            // 使用自定义系统提示词，如果为空则使用默认值
            String systemContent = request.getSystemPrompt() != null && !request.getSystemPrompt().trim().isEmpty() 
                ? request.getSystemPrompt() 
                : "你是民宿\"山居\"的智能客服，使用简体中文回答问题";
            
            messages.add(Map.of(
                    "role", "system",
                    "content", systemContent
            ));
            messages.add(Map.of(
                    "role", "user",
                    "content", request.getMessage()
            ));

            // 3️⃣ body（⚠️ DashScope 规范）
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("input", Map.of("messages", messages));

            HttpEntity<Map<String, Object>> requestEntity =
                    new HttpEntity<>(body, headers);

            // 4️⃣ 调用
            ResponseEntity<String> response =
                    restTemplate.postForEntity(url, requestEntity, String.class);

            log.info("DashScope HTTP 状态码：{}", response.getStatusCode());
            log.info("DashScope 原始返回：{}", response.getBody());

            // 5️⃣ 解析
            Map<String, Object> result =
                    objectMapper.readValue(response.getBody(), Map.class);

            if (!result.containsKey("output")) {
                log.error("DashScope 返回异常结果：{}", result);
                return AiChatResponse.error("AI服务返回异常");
            }

            Map<String, Object> output =
                    (Map<String, Object>) result.get("output");
            
            // 从 choices 数组中获取内容
            Object choicesObj = output.get("choices");
            if (choicesObj instanceof List) {
                List<?> choicesList = (List<?>) choicesObj;
                if (!choicesList.isEmpty()) {
                    Map<String, Object> firstChoice = (Map<String, Object>) choicesList.get(0);
                    Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                    Object content = message.get("content");
                    if (content != null) {
                        String reply = content.toString();
                        return AiChatResponse.success(reply);
                    }
                }
            }
            
            log.error("DashScope output 中无法解析 content 字段：{}", output);
            return AiChatResponse.error("AI未返回有效内容");

        } catch (Exception e) {
            // ⚠️ 一定要打印完整异常
            log.error("调用通义千问失败", e);
            return AiChatResponse.success("当前咨询人数较多，智能客服暂时无法提供服务。\n您可以稍后再试，或联系人工客服。", true);
        }
    }
}