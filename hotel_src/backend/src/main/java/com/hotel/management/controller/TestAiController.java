package com.hotel.management.controller;

import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;
import com.hotel.management.service.AiChatService;
import com.hotel.management.utils.UserIntentDetector;
import com.hotel.management.utils.AiDataProvider;
import com.hotel.management.utils.PromptBuilder;
import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import com.hotel.management.service.OrderService;
import com.hotel.management.service.PropertyService;
import com.hotel.management.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AI客服测试控制器
 * 用于验证AI客服与数据库联动功能
 */
@RestController
@RequestMapping("/api/test-ai")
public class TestAiController {

    @Autowired
    private AiChatService aiChatService;

    @Autowired
    private UserIntentDetector intentDetector;

    @Autowired
    private AiDataProvider dataProvider;

    @Autowired
    private PromptBuilder promptBuilder;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PropertyService propertyService;

    /**
     * 测试意图检测
     */
    @GetMapping("/test-intent")
    public Result<String> testIntent(@RequestParam String question) {
        UserIntentDetector.IntentType intentType = intentDetector.detectIntent(question);
        return Result.success(intentType.name(), "意图检测结果");
    }

    /**
     * 测试数据获取
     */
    @GetMapping("/test-data/{userId}/{intentType}")
    public Result<Map<String, Object>> testData(@PathVariable Long userId, @PathVariable String intentType) {
        UserIntentDetector.IntentType type = UserIntentDetector.IntentType.valueOf(intentType.toUpperCase());
        Map<String, Object> data = dataProvider.getDataByIntent(userId, type, "");
        return Result.success(data, "数据获取结果");
    }

    /**
     * 测试Prompt构建
     */
    @PostMapping("/test-prompt")
    public Result<String> testPrompt(@RequestBody TestPromptRequest request) {
        UserIntentDetector.IntentType intentType = UserIntentDetector.IntentType.valueOf(request.getIntentType().toUpperCase());
        String prompt = promptBuilder.buildPrompt(intentType, request.getData(), request.getQuestion());
        return Result.success(prompt, "Prompt构建结果");
    }

    /**
     * 测试AI聊天功能
     */
    @PostMapping("/test-chat")
    public Result<AiChatResponse> testChat(@RequestBody TestChatRequest request) {
        AiChatRequest aiRequest = new AiChatRequest();
        aiRequest.setMessage(request.getMessage());
        aiRequest.setUserId(request.getUserId());
        AiChatResponse response = aiChatService.chat(aiRequest);
        return Result.success(response, "AI聊天测试结果");
    }

    /**
     * 获取用户订单列表
     */
    @GetMapping("/user-orders/{userId}")
    public Result<List<Order>> getUserOrders(@PathVariable Long userId) {
        List<Order> orders = orderService.getOrdersByUserId(userId);
        return Result.success(orders, "用户订单列表");
    }

    /**
     * 获取所有房源
     */
    @GetMapping("/all-properties")
    public Result<List<Property>> getAllProperties() {
        List<Property> properties = propertyService.getAllProperties();
        return Result.success(properties, "所有房源列表");
    }

    /**
     * 测试请求类
     */
    public static class TestPromptRequest {
        private String intentType;
        private Map<String, Object> data;
        private String question;

        // getters and setters
        public String getIntentType() {
            return intentType;
        }

        public void setIntentType(String intentType) {
            this.intentType = intentType;
        }

        public Map<String, Object> getData() {
            return data;
        }

        public void setData(Map<String, Object> data) {
            this.data = data;
        }

        public String getQuestion() {
            return question;
        }

        public void setQuestion(String question) {
            this.question = question;
        }
    }

    public static class TestChatRequest {
        private String message;
        private Long userId;

        // getters and setters
        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }
    }
}