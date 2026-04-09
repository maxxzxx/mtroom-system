#!/bin/bash

# AI 助手 API 测试脚本
# 用于测试后端各个端点

# 配置
API_BASE="http://localhost:8080/api/v1"
JWT_TOKEN=""  # 需要从登录获取

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo -e "${YELLOW}=== AI 助手 API 测试脚本 ===${NC}\n"

# 步骤 1: 登录获取 Token
echo -e "${YELLOW}步骤 1: 登录获取 Token...${NC}"
LOGIN_RESPONSE=$(curl -s -X POST "$API_BASE/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "mxx",
    "password": "123456"
  }')

echo "登录响应: $LOGIN_RESPONSE"

# 提取 token
JWT_TOKEN=$(echo $LOGIN_RESPONSE | grep -o '"token":"[^"]*' | cut -d'"' -f4)
if [ -z "$JWT_TOKEN" ]; then
  echo -e "${RED}登录失败，无法获取 Token${NC}"
  exit 1
fi

echo -e "${GREEN}Token 获取成功: $JWT_TOKEN${NC}\n"

# 步骤 2: 测试 AI Chat 端点
echo -e "${YELLOW}步骤 2: 测试 AI Chat 端点...${NC}"
CHAT_RESPONSE=$(curl -s -X POST "$API_BASE/ai/chat" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -d '{
    "message": "你好，请介绍一下这个校园会议室预约系统",
    "conversationId": "test_conversation_001"
  }')

echo "Chat 响应："
echo $CHAT_RESPONSE | jq '.' 2>/dev/null || echo $CHAT_RESPONSE
echo ""

# 步骤 3: 测试获取对话历史
echo -e "${YELLOW}步骤 3: 测试获取对话历史...${NC}"
HISTORY_RESPONSE=$(curl -s -X GET "$API_BASE/ai/conversations/test_conversation_001" \
  -H "Authorization: Bearer $JWT_TOKEN")

echo "对话历史响应："
echo $HISTORY_RESPONSE | jq '.' 2>/dev/null || echo $HISTORY_RESPONSE
echo ""

# 步骤 4: 测试获取用户所有对话
echo -e "${YELLOW}步骤 4: 测试获取用户所有对话...${NC}"
USER_CHATS_RESPONSE=$(curl -s -X GET "$API_BASE/ai/chats?pageNum=1&pageSize=10" \
  -H "Authorization: Bearer $JWT_TOKEN")

echo "用户对话列表响应："
echo $USER_CHATS_RESPONSE | jq '.' 2>/dev/null || echo $USER_CHATS_RESPONSE
echo ""

echo -e "${GREEN}测试完成！${NC}"
