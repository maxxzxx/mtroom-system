package com.mtroom.system.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_chat")
public class AiChat {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String conversationId;
    private String userMessage;
    private String aiResponse;
    private Integer requestTokens;
    private Integer responseTokens;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
