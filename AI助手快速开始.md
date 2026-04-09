# AI 助手功能快速开始指南

## 五分钟快速配置

### 1️⃣ 初始化数据库（1 分钟）
```bash
# 在 MySQL 中执行以下脚本
mysql -u root -p12345678 mtroom_system < 数据库变更-AI助手功能.sql
```

### 2️⃣ 获取 API 密钥（1 分钟）
1. 访问 [阿里云 DashScope 控制台](https://dashscope.aliyuncs.com/api-key)
2. 注册/登录阿里云账号
3. 创建 API Key 或使用现有的
4. 复制 API Key

### 3️⃣ 配置 API 密钥（1 分钟）
在 MySQL 中执行：
```sql
UPDATE ai_config 
SET config_value = '你的API_KEY' 
WHERE config_key = 'qwen_api_key';
```

### 4️⃣ 启动服务（2 分钟）

**终端 1 - 启动后端**：
```bash
cd /Users/maxxzxx/mtroom-system
mvn spring-boot:run
```

**终端 2 - 启动前端**（在后端启动后）：
```bash
cd /Users/maxxzxx/mtroom-system/frontend
npm run dev
```

### ✅ 完成
访问 `http://localhost:5173`，登录后在右下角看到紫色 AI 助手按钮即可使用！

---

## 核心特性

| 特性 | 说明 |
|------|------|
| 🤖 AI 对话 | 使用通义千问 3.5 0.8B 模型提供智能回答 |
| 💬 多轮对话 | 保留对话历史，提供更好的上下文理解 |
| 🔐 用户隔离 | 每个用户独立的对话历史 |
| 📊 Token 统计 | 自动记录请求和回复的 Token 使用情况 |
| 🌙 浮窗设计 | 不打扰主界面，随时可用 |

---

## 文件清单

### 新增后端文件
```
src/main/java/com/mtroom/system/ai/
├── entity/
│   ├── AiChat.java          # 对话记录实体
│   └── AiConfig.java        # AI 配置实体
├── mapper/
│   ├── AiChatMapper.java    # 对话 Mapper
│   └── AiConfigMapper.java  # 配置 Mapper
├── service/
│   └── AiService.java       # AI 服务（核心逻辑）
├── controller/
│   └── AiController.java    # API 控制器
└── dto/
    ├── AiChatRequest.java   # 请求对象
    └── AiChatResponse.java  # 响应对象
```

### 新增前端文件
```
frontend/src/
├── components/
│   └── AiAssistant.vue      # AI 浮窗组件
└── api/
    └── index.js             # AI API 集成（已扩展）
```

### 修改的文件
- `pom.xml` - 添加 okhttp3 依赖
- `frontend/src/views/Layout.vue` - 集成 AI 组件
- `frontend/src/api/index.js` - 添加 AI API 方法

### 数据库脚本
- `数据库变更-AI助手功能.sql` - 初始化表和配置

---

## 测试场景

### 场景 1：初级用户
```
用户：我想预约会议室，但不知道怎么操作
AI：您好，预约会议室很简单。请按以下步骤：
    1. 点击左侧菜单的"预约会议室"
    2. 选择会议室和时间...
```

### 场景 2：新系统用户
```
用户：信用分系统是什么？
AI：信用分系统用于管理用户的预约质量。初始分数为 5 分...
```

### 场景 3：获取帮助
```
用户：我被拉黑了怎么办？
AI：如果您被拉黑，请：
    1. 联系管理员了解原因
    2. 申请解禁...
```

---

## 常见错误及解决

| 错误 | 原因 | 解决 |
|-----|------|------|
| "API 密钥未配置" | ai_config 表中密钥错误 | 更新 ai_config 表中的 qwen_api_key |
| 网络超时 | API 服务不可达 | 检查网络，确保 API Key 有效 |
| 组件不显示 | 前端代码问题 | 清除浏览器缓存，重新加载页面 |
| 数据库错误 | 表未创建 | 重新执行 SQL 初始化脚本 |

---

## 下一步建议

1. **根据需要修改 AI 提示词（Prompt）**
   - 在 AiService 中修改 `system_message` 或 `context` 的设置
   - 可以针对校园会议室系统定制 AI 的回答风格

2. **添加自定义命令**
   - 定义特定的快捷问题（如"帮助"、"预约步骤"等）
   - 在前端中预设这些命令

3. **监控使用统计**
   - 查询 `ai_chat` 表获取使用统计
   - 优化常见问题的答案

4. **性能优化**
   - 对话历史超过 `max_history` 时自动清理
   - 实现消息队列处理高并发请求

---

## 支持

- 📖 详细配置见：`AI助手功能配置指南.md`
- 🐛 问题反馈：查看后端日志或浏览器控制台
- 🔗 API 文档：见配置指南中的"API 端点"部分

---

## 版本信息

- **AI 模型**：通义千问 3.5 0.8B（qwen-turbo）
- **集成方式**：HTTP API（通过 OkHttp3）
- **对话历史**：数据库持久化存储
- **支持用户数**：无限制（取决于数据库容量）

---

**祝您使用愉快！** 🚀
