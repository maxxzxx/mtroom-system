-- AI 助手对话表
CREATE TABLE IF NOT EXISTS ai_chat (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    conversation_id VARCHAR(50) NOT NULL COMMENT '对话ID',
    user_message LONGTEXT NOT NULL COMMENT '用户消息',
    ai_response LONGTEXT COMMENT 'AI响应',
    request_tokens INT DEFAULT 0 COMMENT '请求token数',
    response_tokens INT DEFAULT 0 COMMENT '响应token数',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_ai_chat_user_id (user_id),
    KEY idx_ai_chat_conversation_id (conversation_id),
    KEY idx_ai_chat_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI助手对话记录表';

-- AI 配置表
CREATE TABLE IF NOT EXISTS ai_config (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    config_key VARCHAR(50) NOT NULL UNIQUE COMMENT '配置键',
    config_value VARCHAR(500) NOT NULL COMMENT '配置值',
    description VARCHAR(200) COMMENT '描述',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI配置表';

-- 插入默认配置
INSERT INTO ai_config (config_key, config_value, description) VALUES
('qwen_api_key', 'your-api-key-here', '通义千问 API Key'),
('qwen_model', 'qwen-turbo', '使用的模型名称'),
('qwen_api_url', 'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation', '通义千问 API URL'),
('max_history', '10', '保存的最大历史记录条数')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;
