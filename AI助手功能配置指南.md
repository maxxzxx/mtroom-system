# AI 助手功能配置指南

## 概述
本系统已集成通义千问 AI 助手功能。用户可以在系统页面右下角通过浮窗与 AI 助手交互，获取关于会议室预约、系统使用等方面的帮助。

## 功能特性
- **实时对话**：支持即时消息交互
- **对话历史**：保留对话上下文，提供更好的回答质量
- **多会话支持**：支持多个独立的对话会话
- **Token 统计**：记录消息的 Token 使用情况

## 后端配置

### 1. 数据库表初始化
执行以下 SQL 脚本初始化数据库表：

```bash
mysql -u root -p12345678 mtroom_system < 数据库变更-AI助手功能.sql
```

或在 MySQL 客户端中执行：
```sql
SOURCE /Users/maxxzxx/mtroom-system/数据库变更-AI助手功能.sql;
```

### 2. 配置 API 密钥

#### 方式一：直接在数据库中配置（推荐（）
登录 MySQL 数据库，更新 `ai_config` 表中的 API 密钥：

```sql
UPDATE ai_config 
SET config_value = 'your-api-key-here' 
WHERE config_key = 'qwen_api_key';
```

**获取 API 密钥步骤**：
1. 访问 [阿里云控制台](https://dashscope.aliyuncs.com/api-key)
2. 创建或查看您的 API Key
3. 复制并保存 API Key

#### 方式二：修改 SQL 脚本后重新导入
编辑 `数据库变更-AI助手功能.sql` 文件，将以下行中的 `your-api-key-here` 替换为真实的 API Key：

```sql
INSERT INTO ai_config (config_key, config_value, description) VALUES
('qwen_api_key', 'your-real-api-key-here', '通义千问 API Key'),
```

### 3. 配置项说明

| 配置键 | 默认值 | 说明 |
|------|-------|------|
| `qwen_api_key` | your-api-key-here | 通义千问 API Key（必填） |
| `qwen_model` | qwen-turbo | 使用的模型名称 |
| `qwen_api_url` | https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation | API 端点 URL |
| `max_history` | 10 | 保存的最大历史记录条数 |

### 4. 后端依赖
系统已自动添加以下依赖：
- **okhttp3** (4.11.0)：HTTP 客户端库，用于调用 Qwen API
- **Jackson**：JSON 处理库（Spring 自带）

## 前端集成

### AI 助手组件位置
- 文件路径：`frontend/src/components/AiAssistant.vue`
- 已自动集成到：`frontend/src/views/Layout.vue`

### 用户界面
- **访问方式**：在系统任何页面右下角点击紫色 AI 助手按钮
- **功能**：
  - 点击按钮打开对话面板
  - 输入问题并按 `Ctrl+Enter` 或点击"发送"按钮
  - 查看 AI 的实时回应
  - 维持对话上下文（历史消息）

## API 端点

### 1. 查询 API 端点
**POST** `/api/v1/ai/chat`
- 发送消息给 AI 并获取响应
- 请求体：
  ```json
  {
    "message": "我想预约会议室",
    "conversationId": "conv_xxx" // 可选，不提供则自动生成
  }
  ```
- 响应：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": {
      "conversationId": "conv_xxx",
      "message": "您好，我是 AI 助手...",
      "requestTokens": 100,
      "responseTokens": 150
    }
  }
  ```

### 2. 获取对话历史
**GET** `/api/v1/ai/conversations/{conversationId}`
- 获取指定对话 ID 的历史记录
- 响应：对话消息列表

### 3. 获取用户所有对话
**GET** `/api/v1/ai/chats?pageNum=1&pageSize=10`
- 获取当前用户的所有对话（分页）
- 响应：分页的对话记录

### 4. 删除对话
**DELETE** `/api/v1/ai/conversations/{conversationId}`
- 删除指定对话会话

### 5. 清空所有对话
**DELETE** `/api/v1/ai/chats/all`
- 清空当前用户的所有对话历史

## 测试方式

### 步骤 1：启动后端服务
```bash
cd /Users/maxxzxx/mtroom-system
mvn spring-boot:run
```

### 步骤 2：启动前端开发服务器
```bash
cd /Users/maxxzxx/mtroom-system/frontend
npm run dev
```

### 步骤 3：在浏览器中测试
1. 访问 `http://localhost:5173`
2. 登录系统
3. 在任何页面右下角找到紫色 AI 助手按钮
4. 点击按钮打开对话面板
5. 输入问题测试该功能

### 测试问题示例
- "请问校园有哪些会议室？"
- "怎样预约会议室？"
- "我想查看我的预约"
- "帮我解释一下信用分系统"

## 生产环境注意事项

1. **API 密钥安全**
   - 不要在代码中硬编码 API 密钥
   - 在数据库中安全存储
   - 定期轮换 API 密钥

2. **调用限制**
   - 根据阿里云 API 的速率限制进行配置
   - 生产环境建议仅保留 5-10 条历史记录

3. **成本控制**
   - 定期清理过期的对话记录
   - 监控 API 调用的 Token 使用情况
   - 可在数据库中查看 `ai_chat` 表的统计

4. **备份与恢复**
   - 定期备份 `ai_chat` 和 `ai_config` 表
   - 根据需要导出对话记录

## 故障排查

### 问题 1：AI 回复"API 密钥未配置"
**解决方案**：
1. 检查 `ai_config` 表中是否有配置
2. 确保 `qwen_api_key` 的值不是 `your-api-key-here`
3. 重启后端服务

### 问题 2：网络超时，无法获取 AI 回复
**解决方案**：
1. 检查网络连接
2. 确认 API 端点是否正确
3. 检查 API Key 是否有效
4. 查看服务器日志获取详细错误信息

### 问题 3：前端显示"AI 响应失败"
**解决方案**：
1. 打开浏览器开发者工具（F12）
2. 查看 Network 选项卡中的请求错误
3. 检查后端服务是否正常运行
4. 查看后端日志以获取更多信息

## 文件清单

### 后端文件
- `src/main/java/com/mtroom/system/ai/entity/AiChat.java` - 对话记录实体
- `src/main/java/com/mtroom/system/ai/entity/AiConfig.java` - AI 配置实体
- `src/main/java/com/mtroom/system/ai/mapper/AiChatMapper.java` - 对话记录 Mapper
- `src/main/java/com/mtroom/system/ai/mapper/AiConfigMapper.java` - AI 配置 Mapper
- `src/main/java/com/mtroom/system/ai/service/AiService.java` - AI 服务实现
- `src/main/java/com/mtroom/system/ai/controller/AiController.java` - AI 控制器
- `src/main/java/com/mtroom/system/ai/dto/AiChatRequest.java` - 请求 DTO
- `src/main/java/com/mtroom/system/ai/dto/AiChatResponse.java` - 响应 DTO

### 前端文件
- `frontend/src/components/AiAssistant.vue` - AI 助手组件（浮窗 UI）
- `frontend/src/api/index.js` - AI API 集成（已更新）
- `frontend/src/views/Layout.vue` - 主布局（已集成 AI 组件）

### 数据库脚本
- `数据库变更-AI助手功能.sql` - 数据库初始化脚本

## 后续优化方向

1. **功能增强**
   - 添加对话搜索功能
   - 支持对话导出（PDF/JSON）
   - 添加对话评分反馈

2. **性能优化**
   - 实现消息流式传输（streaming response）
   - 添加前端消息缓存

3. **安全增强**
   - 实现 API 请求签名
   - 添加速率限制（Rate Limiting）
   - 支持 API Key 定期轮换

4. **用户体验**
   - 添加快速问题建议
   - 支持语音输入/输出
   - 多语言支持

## 联系与支持

如有问题或需要帮助，请查阅：
- 阿里云通义千问文档：https://dashscope.aliyuncs.com/
- 系统文档：见项目 README.md
