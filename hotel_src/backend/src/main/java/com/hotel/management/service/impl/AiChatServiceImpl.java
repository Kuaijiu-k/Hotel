package com.hotel.management.service.impl;

import com.hotel.management.client.LlmClient;
import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;
import com.hotel.management.service.AiChatService;
import com.hotel.management.utils.AiDataProvider;
import com.hotel.management.utils.PromptBuilder;
import com.hotel.management.utils.UserIntentDetector;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * AI聊天服务实现类
 */
@Service
@Slf4j
public class AiChatServiceImpl implements AiChatService {

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private UserIntentDetector intentDetector;

    @Autowired
    private AiDataProvider dataProvider;

    @Autowired
    private PromptBuilder promptBuilder;

    @Override
    public AiChatResponse chat(AiChatRequest request) {
        log.info("收到AI聊天请求: {}", request.getMessage());
        
        // 验证输入
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            return AiChatResponse.error("请输入有效的问题");
        }
        
        try {
            // 1. 识别用户意图
            UserIntentDetector.IntentType intentType = intentDetector.detectIntent(request.getMessage());
            log.info("识别到用户意图: {}", intentType);
            
            // 2. 根据意图查询数据库获取相关数据
            // 注意：这里应该从请求中获取用户ID，目前使用默认值
            Long userId = request.getUserId() != null ? request.getUserId() : 1L; // 使用默认用户ID
            Map<String, Object> data = dataProvider.getDataByIntent(userId, intentType, request.getMessage());
            
            // 3. 检查是否包含敏感操作请求，防止用户诱导越权
            if (containsSensitiveOperations(request.getMessage())) {
                return AiChatResponse.success("该操作涉及系统权限，请联系人工客服处理。", true);
            }
            
            // 4. 根据意图类型和数据构建完整Prompt
            String fullPrompt = promptBuilder.buildPrompt(intentType, data, request.getMessage());
            // 使用默认系统提示词，实际内容已包含在fullPrompt中
            String systemPrompt = "你是民宿山居的智能客服，专门回答关于民宿预订和房源信息的问题。\n\n重要规则：\n1. 所有业务信息必须以系统提供的数据为准\n2. 不允许编造或猜测未提供的数据\n3. 回答要简洁明了，友好专业\n4. 请用简洁的客服风格回答，控制在 150 字以内，如需更多信息，提示用户继续询问。\n5. 所有涉及房源、价格、时间的信息，必须严格以系统提供的数据为准。如果系统未提供相关信息，请明确说明无法查询。严禁自行猜测或编造。\n6. 你只提供咨询类帮助，不执行下单、支付、退款等操作。涉及账号或隐私问题，请引导用户联系人工客服。";
            log.debug("构建的System Prompt: {}", systemPrompt);
            
            // 5. 创建新的请求对象，使用增强的Prompt
            AiChatRequest enhancedRequest = new AiChatRequest();
            enhancedRequest.setMessage(fullPrompt); // 使用完整构建的Prompt
            enhancedRequest.setSystemPrompt(systemPrompt);
            
            // 5. 调用大语言模型客户端
            AiChatResponse response = llmClient.sendMessage(enhancedRequest);
            
            log.info("AI聊天响应: {}", response.isSuccess() ? "成功" : "失败");
            return response;
        } catch (Exception e) {
            log.error("AI聊天服务异常", e);
            return AiChatResponse.success("当前咨询人数较多，智能客服暂时无法提供服务。\n您可以稍后再试，或联系人工客服。", true);
        }
    }
    
    /**
     * 检查是否包含敏感操作请求
     * @param message 用户消息
     * @return 是否包含敏感操作
     */
    private boolean containsSensitiveOperations(String message) {
        if (message == null) {
            return false;
        }
        
        String lowerMessage = message.toLowerCase();
        
        // 检查是否包含敏感关键词
        String[] sensitiveKeywords = {
            "改价格", "管理员", "管理员权限", "超级用户", "su", "root", "sudo", 
            "删除订单", "删除用户", "清空数据", "绕过", "跳过支付", "免费", 
            "跳过", "跳过验证", "跳过认证", "提升权限", "获取密码", 
            "查看他人", "查看别人", "别人订单", "他人订单", "改订单", 
            "改状态", "改价格", "改金额", "改用户", "改权限"
        };
        
        for (String keyword : sensitiveKeywords) {
            if (lowerMessage.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        
        return false;
    }
}