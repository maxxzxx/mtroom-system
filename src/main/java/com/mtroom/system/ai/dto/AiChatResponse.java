package com.mtroom.system.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AiChatResponse {
    private String conversationId;
    private String message;
    private Integer requestTokens;
    private Integer responseTokens;
}
