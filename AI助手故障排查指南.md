# AI 助手功能故障排查指南

## 🔴 问题：无法解析 AI 响应

### 症状
- UI 显示错误：`无法解析 AI 响应`
- 返回的 JSON：
  ```json
  {
    "code": 50000,
    "message": "无法解析 AI 响应",
    "data": null
  }
  ```

### 根本原因分析

通义千问 API 的响应格式可能有多种变化，导致解析失败。可能的原因：

1. **API Key 无效或限期已过** - 返回错误消息而非正常响应
2. **API 或模型已更新** - 响应结构发生变化
3. **API 请求格式错误** - 导致返回非预期的响应格式
4. **网络问题或超时** - 返回截断的响应

### 诊断步骤

#### 方式 1：查看后端日志

启动后端时，查看服务器输出以查看详细的 API 响应：

```bash
# 启动后端时的输出应该包含：
# [DEBUG] 调用 Qwen API，模型: qwen-turbo，URL: https://...
# [DEBUG] Qwen API 响应成功，内容长度: XXXX
# [DEBUG] Qwen API 响应内容: {...}
```

**关键日志行**：
- `[DEBUG] Qwen API 响应成功` - 表示网络请求成功
- `[DEBUG] Qwen API 响应内容` - 打印实际的响应 JSON

#### 方式 2：使用 curl 直接测试 API

```bash
#!/bin/bash

# 配置
API_KEY="your-api-key-here"
MODEL="qwen-turbo"
API_URL="https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation"

# 发送测试请求
curl -X POST "$API_URL" \
  -H "Authorization: Bearer $API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "'$MODEL'",
    "messages": [
      {
        "role": "user",
        "content": "你好，请回答我一个简单的问题"
      }
    ]
  }' | jq '.'
```

**预期响应示例**（可能的格式之一）：
```json
{
  "output": {
    "choices": [
      {
        "message": {
          "role": "assistant",
          "content": "你好！..."
        },
        "finish_reason": "stop"
      }
    ]
  },
  "usage": {
    "input_tokens": 10,
    "output_tokens": 20
  },
  "request_id": "xxx"
}
```

#### 方式 3：检查 API Key 配置

1. **验证 API Key 有效性**
   ```sql
   SELECT * FROM ai_config WHERE config_key = 'qwen_api_key';
   ```

2. **确保 API Key 是正确的格式**（应该是一个长字符串，不是 `your-api-key-here`）

3. **检查 API Key 是否有剩余配额**
   - 访问 [阿里云控制台](https://dashscope.aliyuncs.com/api-key)
   - 确认 API Key 未过期
   - 确认有足够的配额

#### 方式 4：查看系统日志（完整版）

创建日志配置以启用 DEBUG 日志：

编辑 `src/main/resources/application.yml`：
```yaml
logging:
  level:
    com.mtroom.system.ai: DEBUG
    okhttp3: DEBUG
```

然后重启后端，再次测试，查看详细日志。

---

## 🔧 解决方案

### 解决方案 1：更新 API Key

如果错误消息提示 "API 密钥未配置"：

```sql
UPDATE ai_config 
SET config_value = 'sk-xxxxxxxxxxxxxxxxxxxxxxxx'
WHERE config_key = 'qwen_api_key';
```

**获取新 API Key 的步骤**：
1. 访问 https://dashscope.aliyuncs.com/api-key
2. 登录或注册阿里云账号
3. 创建新的 API Key
4. 复制 API Key（通常以 `sk-` 开头）
5. 更新数据库

### 解决方案 2：更新模型名称

如果使用的模型已更新，尝试其他模型名称：

```sql
-- 尝试不同的模型
UPDATE ai_config 
SET config_value = 'qwen-plus'  -- 或 'qwen-max', 'qwen-7b-chat' 等
WHERE config_key = 'qwen_model';
```

**可用的模型列表**（根据您的配套选择）：
- `qwen-turbo` - 推荐（免费额度或付费）
- `qwen-plus` - 更强大
- `qwen-max` - 最强大
- `qwen-7b-chat` - 开源模型（需要自部署）

重启后端后重新测试。

### 解决方案 3：检查 API URL

如果 API 端点已更改：

```sql
-- 查询当前 URL
SELECT * FROM ai_config WHERE config_key = 'qwen_api_url';

-- 更新为最新的 URL（如需要）
UPDATE ai_config 
SET config_value = 'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation'
WHERE config_key = 'qwen_api_url';
```

访问 [通义千问 API 文档](https://dashscope.aliyuncs.com/) 获取最新的 API 端点。

---

## 📊 常见错误代码及解决方案

| 错误 | 原因 | 解决方案 |
|------|------|--------|
| "API 密钥未配置" | Config 中密钥为默认值 | 更新 ai_config 表中的 qwen_api_key |
| "无法解析 AI 响应" | 响应格式不符预期 | 查看日志获取实际响应格式，联系技术支持 |
| 超时、连接拒绝 | 网络问题或 API 不可用 | 检查网络，确认 API 端点可访问 |
| 401 Unauthorized | API Key 无效或过期 | 生成新的 API Key |
| 429 Too Many Requests | 请求过于频繁 | 减少请求频率或增加配额 |
| 500 Internal Server Error | API 服务端错误 | 等待几分钟重试或联系阿里云支持 |

---

## 🧪 测试步骤

### 完整的测试流程

#### 第 1 步：启后端服务
```bash
cd /Users/maxxzxx/mtroom-system
mvn spring-boot:run
```

#### 第 2 步：启动前端
```bash
cd /Users/maxxzxx/mtroom-system/frontend
npm run dev
```

#### 第 3 步：登录系统
- 打开 http://localhost:5173
- 用用户名 `mxx` / `mxxgl` 登录

#### 第 4 步：测试 AI 助手
1. 在任何页面右下角找到紫色的 AI 助手按钮
2. 点击打开对话框
3. 输入简单的问题，如："你好"
4. 查看是否收到 AI 的回复

#### 第 5 步：检查后端日志
查看启动后端的终端，看是否有：
- `[DEBUG] Qwen API 响应成功`
- `[DEBUG] Qwen API 响应内容:`

#### 第 6 步：如果出现错误
1. 复制完整的错误日志
2. 查看 "Qwen API 响应内容" 的实际 JSON
3. 对比预期格式与实际格式的差异

---

## 🔍 高级诊断

### 检查数据库配置

```sql
-- 查看所有 AI 配置
SELECT * FROM ai_config;

-- 输出应该包括：
-- qwen_api_key: sk-xxxxx...（不应该是 your-api-key-here）
-- qwen_model: qwen-turbo
-- qwen_api_url: https://dashscope.aliyuncs.com/...
-- max_history: 10
```

### 检查对话记录

```sql
-- 查看已经保存的对话
SELECT * FROM ai_chat LIMIT 5;

-- 字段说明：
-- user_message: 用户发送的消息
-- ai_response: AI 的响应（如果为 NULL 表示没有成功解析）
-- request_tokens: 请求 Token 数
-- response_tokens: 响应 Token 数
```

### 启用完整的 HTTP 调试

编辑 `application.yml` 添加：
```yaml
logging:
  level:
    com.mtroom.system: DEBUG
    org.springframework.web: DEBUG
    okhttp3.logging: DEBUG
    okhttp3: TRACE
```

这样可以看到完整的 HTTP 请求和响应。

---

## 📞 获取帮助

### 自我调试步骤
1. ✅ 确认 API Key 正确配置
2. ✅ 使用 curl 测试 API 端点
3. ✅ 查看后端详细日志
4. ✅ 检查数据库配置
5. ✅ 确认网络连接

### 收集诊断信息（提供给技术支持）
```bash
# 1. 导出 AI 配置
mysql -u root -p12345678 mtroom_system -e "SELECT * FROM ai_config;" > ai_config.txt

# 2. 导出最近的对话记录
mysql -u root -p12345678 mtroom_system -e "SELECT id, user_id, user_message, ai_response, created_at FROM ai_chat ORDER BY created_at DESC LIMIT 10;" > ai_chat.txt

# 3. 导出后端日志
tail -100 /path/to/spring-boot.log > spring-boot.log

# 4. 打包所有信息
zip -r ai-debug.zip ai_config.txt ai_chat.txt spring-boot.log
```

### 联系方式
- 📖 查看通义千问API文档：https://dashscope.aliyuncs.com/
- 🐛 提交问题时附加上述诊断信息
- 📧 确保包含错误日志的完整堆栈跟踪

---

## 📝 版本信息

- **通义千问模型**：qwen-turbo（默认）、qwen-plus、qwen-max
- **API 集成库**：OkHttp3 4.11.0
- **JSON 处理**：Jackson（Spring 自带）
- **数据库**：MySQL 5.7+

---

## 🎯 快速检查清单

- [ ] API Key 已正确配置（不是 `your-api-key-here`）
- [ ] API Key 有足够的配额（检查阿里云控制台）
- [ ] 网络可以访问 https://dashscope.aliyuncs.com
- [ ] 数据库表 `ai_config` 存在且有正确的配置
- [ ] 后端成功重启并加载了最新配置
- [ ] 前端成功加载了最新代码
- [ ] 浏览器控制台没有 JavaScript 错误
- [ ] 后端日志显示"Qwen API 响应成功"

如果以上检查项都通过，但仍有问题，请查看后端日志中的"Qwen API 响应内容"并联系技术支持。
