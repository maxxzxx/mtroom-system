package com.mtroom.system.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mtroom.system.ai.dto.AiChatRequest;
import com.mtroom.system.ai.dto.AiChatResponse;
import com.mtroom.system.ai.entity.AiChat;
import com.mtroom.system.ai.entity.AiConfig;
import com.mtroom.system.ai.mapper.AiChatMapper;
import com.mtroom.system.ai.mapper.AiConfigMapper;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AiService {

    private static final Logger logger = LoggerFactory.getLogger(AiService.class);

    private final AiChatMapper aiChatMapper;
    private final AiConfigMapper aiConfigMapper;
    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper;

    public AiService(AiChatMapper aiChatMapper, AiConfigMapper aiConfigMapper) {
        this.aiChatMapper = aiChatMapper;
        this.aiConfigMapper = aiConfigMapper;
        this.okHttpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 发送消息给 AI 并获取响应
     */
    @Transactional
    public AiChatResponse chat(Long userId, AiChatRequest req) {
        try {
            // 生成或使用现有的会话ID
            String conversationId = req.getConversationId();
            if (conversationId == null || conversationId.isBlank()) {
                conversationId = UUID.randomUUID().toString();
            }

            // 获取历史记录用于上下文
            List<AiChat> history = getConversationHistory(userId, conversationId);

            // 构建消息列表
            ArrayNode messages = objectMapper.createArrayNode();
            for (AiChat chat : history) {
                ObjectNode userMsg = objectMapper.createObjectNode();
                userMsg.put("role", "user");
                userMsg.put("content", chat.getUserMessage());
                messages.add(userMsg);

                if (chat.getAiResponse() != null && !chat.getAiResponse().isEmpty()) {
                    ObjectNode assistantMsg = objectMapper.createObjectNode();
                    assistantMsg.put("role", "assistant");
                    assistantMsg.put("content", chat.getAiResponse());
                    messages.add(assistantMsg);
                }
            }

            // 添加当前消息
            ObjectNode currentMsg = objectMapper.createObjectNode();
            currentMsg.put("role", "user");
            currentMsg.put("content", req.getMessage());
            messages.add(currentMsg);

            // 调用 Qwen API
            String apiKey = getConfigValue("qwen_api_key");
            String model = getConfigValue("qwen_model");
            String apiUrl = getConfigValue("qwen_api_url");

            if (apiKey == null || apiKey.equals("your-api-key-here")) {
                throw new BizException(ErrorCode.SYSTEM_ERROR.getCode(), "AI API 密钥未配置");
            }

            JsonNode response = callQwenApi(apiUrl, apiKey, model, messages);
            String aiMessage = parseQwenResponse(response);

            // 保存对话记录
            AiChat chat = new AiChat();
            chat.setUserId(userId);
            chat.setConversationId(conversationId);
            chat.setUserMessage(req.getMessage());
            chat.setAiResponse(aiMessage);
            
            // 提取 Token 使用情况（尝试多种格式）
            Integer requestTokens = null;
            Integer responseTokens = null;
            
            JsonNode usage = response.get("usage");
            if (usage == null) {
                // 尝试在 output 中查找 usage
                JsonNode output = response.get("output");
                if (output != null) {
                    usage = output.get("usage");
                }
            }
            
            if (usage != null) {
                JsonNode inputTokens = usage.get("input_tokens");
                if (inputTokens == null) {
                    inputTokens = usage.get("inputTokens");
                }
                JsonNode outputTokens = usage.get("output_tokens");
                if (outputTokens == null) {
                    outputTokens = usage.get("outputTokens");
                }
                
                if (inputTokens != null && !inputTokens.isNull()) {
                    requestTokens = inputTokens.asInt();
                }
                if (outputTokens != null && !outputTokens.isNull()) {
                    responseTokens = outputTokens.asInt();
                }
            }
            
            if (requestTokens != null) {
                chat.setRequestTokens(requestTokens);
            }
            if (responseTokens != null) {
                chat.setResponseTokens(responseTokens);
            }
            chat.setCreatedAt(LocalDateTime.now());
            aiChatMapper.insert(chat);

            return new AiChatResponse(conversationId, aiMessage, 
                    requestTokens != null ? requestTokens : 0,
                    responseTokens != null ? responseTokens : 0);

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            logger.error("AI 服务异常", e);
            throw new BizException(ErrorCode.SYSTEM_ERROR.getCode(), "AI 服务异常：" + e.getMessage());
        }
    }

    /**
     * 获取对话历史
     */
    public List<AiChat> getConversationHistory(Long userId, String conversationId) {
        int maxHistory = getMaxHistory();
        LambdaQueryWrapper<AiChat> qw = new LambdaQueryWrapper<AiChat>()
                .eq(AiChat::getUserId, userId)
                .eq(AiChat::getConversationId, conversationId)
                .orderByAsc(AiChat::getCreatedAt)
                .last("LIMIT " + maxHistory);

        return aiChatMapper.selectList(qw);
    }

    /**
     * 获取用户的所有对话列表（分页）
     */
    public Page<AiChat> getUserChats(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<AiChat> qw = new LambdaQueryWrapper<AiChat>()
                .eq(AiChat::getUserId, userId)
                .orderByDesc(AiChat::getCreatedAt);

        return aiChatMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    /**
     * 调用 Qwen API
     */
    private JsonNode callQwenApi(String apiUrl, String apiKey, String model, ArrayNode messages) throws IOException {
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.set("messages", messages);

        String requestBodyStr = objectMapper.writeValueAsString(requestBody);
        RequestBody body = RequestBody.create(
                requestBodyStr,
                MediaType.get("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(apiUrl)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(body)
                .build();

        logger.debug("调用 Qwen API，模型: {}，URL: {}", model, apiUrl);
        Response response = okHttpClient.newCall(request).execute();
        String responseBody = response.body() != null ? response.body().string() : "";
        
        if (!response.isSuccessful()) {
            logger.error("Qwen API 请求失败，状态码: {}，响应内容: {}", response.code(), responseBody);
            throw new IOException("Qwen API 请求失败: " + response.code() + " " + responseBody);
        }

        logger.debug("Qwen API 响应成功，内容长度: {}", responseBody.length());
        return objectMapper.readTree(responseBody);
    }

    /**
     * 解析 Qwen API 响应
     */
    private String parseQwenResponse(JsonNode response) {
        logger.debug("Qwen API 响应内容: {}", response.toString());
        
        // 尝试多种响应格式
        
        // 格式1: output.choices[0].message.content
        JsonNode output = response.get("output");
        if (output != null) {
            JsonNode choices = output.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                JsonNode choice = choices.get(0);
                JsonNode message = choice.get("message");
                if (message != null) {
                    JsonNode content = message.get("content");
                    if (content != null && !content.isNull()) {
                        return content.asText();
                    }
                }
            }
        }
        
        // 格式2: choices[0].message.content (直接在根节点)
        JsonNode choices = response.get("choices");
        if (choices != null && choices.isArray() && choices.size() > 0) {
            JsonNode choice = choices.get(0);
            JsonNode message = choice.get("message");
            if (message != null) {
                JsonNode content = message.get("content");
                if (content != null && !content.isNull()) {
                    return content.asText();
                }
            }
        }
        
        // 格式3: text 字段
        JsonNode text = response.get("text");
        if (text != null && !text.isNull()) {
            return text.asText();
        }
        
        // 格式4: result 字段
        JsonNode result = response.get("result");
        if (result != null && !result.isNull()) {
            if (result.isObject()) {
                JsonNode content = result.get("content");
                if (content != null && !content.isNull()) {
                    return content.asText();
                }
            } else {
                return result.asText();
            }
        }
        
        logger.error("无法从响应中提取文本内容，响应结构: {}", response.toString());
        throw new BizException(ErrorCode.SYSTEM_ERROR.getCode(), "无法解析 AI 响应");
    }

    /**
     * 获取配置值
     */
    private String getConfigValue(String key) {
        String value = aiConfigMapper.getConfigValue(key);
        if (value == null) {
            // 返回默认值
            return switch (key) {
                case "qwen_model" -> "qwen-turbo";
                case "qwen_api_url" -> "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";
                case "max_history" -> "10";
                default -> null;
            };
        }
        return value;
    }

    /**
     * 获取最大历史记录数
     */
    private int getMaxHistory() {
        String value = getConfigValue("max_history");
        return value != null ? Integer.parseInt(value) : 10;
    }

    /**
     * 删除对话
     */
    @Transactional
    public void deleteConversation(Long userId, String conversationId) {
        LambdaQueryWrapper<AiChat> qw = new LambdaQueryWrapper<AiChat>()
                .eq(AiChat::getUserId, userId)
                .eq(AiChat::getConversationId, conversationId);

        aiChatMapper.delete(qw);
    }

    /**
     * 清空所有对话
     */
    @Transactional
    public void clearAllChats(Long userId) {
        LambdaQueryWrapper<AiChat> qw = new LambdaQueryWrapper<AiChat>()
                .eq(AiChat::getUserId, userId);

        aiChatMapper.delete(qw);
    }
}
