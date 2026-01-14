package com.hotel.management.controller;

import com.hotel.management.dto.AiChatRequest;
import com.hotel.management.dto.AiChatResponse;
import com.hotel.management.service.AiChatService;
import com.hotel.management.common.Result;
import com.hotel.management.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/**
 * AI聊天控制器
 * 提供智能客服相关接口
 */
@RestController
@RequestMapping("/api/ai")
@Slf4j
public class AiChatController {

    @Autowired
    private AiChatService aiChatService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    /**
     * AI聊天接口
     * @param request 包含用户消息的请求对象
     * @param httpRequest HttpServletRequest对象，用于获取用户信息
     * @return AI回复结果包装在Result中
     */
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request, HttpServletRequest httpRequest) {
        log.info("收到AI聊天请求: {}", request.getMessage());
        
        try {
            // 从请求头中获取JWT token
            String token = JwtUtils.getTokenFromRequest(httpRequest);
            if (token != null && JwtUtils.validateToken(token, jwtSecret)) {
                Claims claims = JwtUtils.parseJWT(token, jwtSecret);
                Long userId = Long.valueOf(claims.get("userId").toString());
                request.setUserId(userId); // 设置用户ID
            }
            
            AiChatResponse response = aiChatService.chat(request);
            
            if (response.isSuccess()) {
                return Result.success(response);
            } else {
                return Result.error(response.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("处理AI聊天请求时发生异常", e);
            return Result.error("AI服务暂时不可用，请稍后重试");
        }
    }
}