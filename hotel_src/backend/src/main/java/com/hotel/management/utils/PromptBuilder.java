package com.hotel.management.utils;

import com.hotel.management.entity.Order;
import com.hotel.management.entity.Property;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Prompt构建器
 * 根据意图 + 数据 + 用户问题，构造 system + user Prompt
 */
@Component
public class PromptBuilder {

    /**
     * 根据意图类型、数据库查询结果和用户问题构建Prompt
     *
     * @param intentType 意图类型
     * @param data       数据库查询结果
     * @param question   用户原始问题
     * @return 构建好的用户Prompt字符串
     */
    public String buildPrompt(UserIntentDetector.IntentType intentType, Map<String, Object> data, String question) {
        // 这里我们构建一个完整的用户Prompt，包含上下文信息
        StringBuilder userPrompt = new StringBuilder();
        
        // 添加上下文信息
        userPrompt.append(buildSystemPrompt(intentType, data));
        
        // 添加用户的具体问题
        userPrompt.append("\n\n请根据以上信息，回答用户的问题：\n");
        userPrompt.append(question);
        userPrompt.append("\n\n请严格按照规则回答，只使用系统提供的数据，不要编造任何信息。");
        
        return userPrompt.toString();
    }

    /**
     * 构建系统提示词
     */
    private String buildSystemPrompt(UserIntentDetector.IntentType intentType, Map<String, Object> data) {
        StringBuilder systemPrompt = new StringBuilder();
        systemPrompt.append("你是民宿山居的智能客服，专门回答关于民宿预订和房源信息的问题。\n\n");
        systemPrompt.append("重要规则：\n");
        systemPrompt.append("1. 所有业务信息必须以系统提供的数据为准\n");
        systemPrompt.append("2. 不允许编造或猜测未提供的数据\n");
        systemPrompt.append("3. 回答要简洁明了，友好专业\n");
        systemPrompt.append("4. 请用简洁的客服风格回答，控制在 150 字以内，如需更多信息，提示用户继续询问。\n");
        systemPrompt.append("5. 所有涉及房源、价格、时间的信息，必须严格以系统提供的数据为准。如果系统未提供相关信息，请明确说明无法查询。严禁自行猜测或编造。\n");
        systemPrompt.append("6. 你只提供咨询类帮助，不执行下单、支付、退款等操作。涉及账号或隐私问题，请引导用户联系人工客服。\n");

        switch (intentType) {
            case BOOKING_INFO:
                systemPrompt.append("\n关于预订信息查询：\n");
                systemPrompt.append("- 只能回答用户自己的订单信息\n");
                systemPrompt.append("- 提供入住时间、退房时间、房源名称等信息\n");
                systemPrompt.append("- 如果用户查询他人订单信息，需礼貌拒绝\n");
                
                // 添加订单数据
                @SuppressWarnings("unchecked")
                List<Order> orders = (List<Order>) data.get("orders");
                if (orders != null && !orders.isEmpty()) {
                    systemPrompt.append("\n用户订单数据：\n");
                    for (Order order : orders) {
                        systemPrompt.append("- 订单号: ").append(order.getOrderNo()).append("\n");
                        systemPrompt.append("  房源: ").append(order.getPropertyName() != null ? order.getPropertyName() : "未知").append("\n");
                        systemPrompt.append("  入住时间: ").append(order.getCheckInDate()).append("\n");
                        systemPrompt.append("  退房时间: ").append(order.getCheckOutDate()).append("\n");
                        systemPrompt.append("  状态: ").append(getOrderStatusText(order.getStatus())).append("\n");
                        systemPrompt.append("  总金额: ").append(order.getTotalAmount()).append("\n");
                        systemPrompt.append("\n");
                    }
                } else {
                    systemPrompt.append("\n用户暂无订单信息\n");
                }
                break;

            case PROPERTY_INFO:
                systemPrompt.append("\n关于房源信息查询：\n");
                systemPrompt.append("- 提供房源名称、位置、简介、设施等信息\n");
                systemPrompt.append("- 如实回答房源的详细信息\n");
                
                // 添加房源数据
                @SuppressWarnings("unchecked")
                List<Property> properties = (List<Property>) data.get("properties");
                if (properties != null && !properties.isEmpty()) {
                    systemPrompt.append("\n房源数据：\n");
                    for (Property property : properties) {
                        systemPrompt.append("- 房源ID: ").append(property.getId()).append("\n");
                        systemPrompt.append("  名称: ").append(property.getName()).append("\n");
                        systemPrompt.append("  城市: ").append(property.getCity()).append("\n");
                        systemPrompt.append("  地址: ").append(property.getAddress()).append("\n");
                        systemPrompt.append("  简介: ").append(property.getDescription()).append("\n");
                        systemPrompt.append("  容纳人数: ").append(property.getCapacity()).append("\n");
                        systemPrompt.append("  基础价格: ").append(property.getBasePrice()).append("\n");
                        systemPrompt.append("  床室: ").append(property.getBedroomCount()).append("\n");
                        systemPrompt.append("  卫生间: ").append(property.getBathroomCount()).append("\n");
                        systemPrompt.append("  设施: ").append(property.getFacilities()).append("\n");
                        systemPrompt.append("  状态: ").append(getPropertyStatusText(property.getStatus())).append("\n");
                        systemPrompt.append("\n");
                    }
                } else {
                    systemPrompt.append("\n暂无房源信息\n");
                }
                break;

            default:
                systemPrompt.append("\n请根据用户提供的一般性问题进行回答\n");
                break;
        }

        return systemPrompt.toString();
    }

    /**
     * 构建用户提示词
     */
    private String buildUserPrompt(String question, Map<String, Object> data) {
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("请根据以上信息，回答用户的问题：\n");
        userPrompt.append(question).append("\n\n");
        userPrompt.append("请严格按照规则回答，只使用系统提供的数据，不要编造任何信息。");
        return userPrompt.toString();
    }

    /**
     * 获取订单状态文本
     */
    private String getOrderStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待支付";
            case 1: return "已支付";
            case 2: return "已确认";
            case 3: return "已取消";
            case 4: return "已完成";
            case 5: return "已退款";
            default: return "未知状态";
        }
    }

    /**
     * 获取房源状态文本
     */
    private String getPropertyStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待审核";
            case 1: return "已上线";
            case 2: return "已下线";
            case 3: return "审核失败";
            default: return "未知状态";
        }
    }
}