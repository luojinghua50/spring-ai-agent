#!/bin/bash

# API测试脚本

BASE_URL="http://localhost:8080"

echo "======================================"
echo "Spring AI Agent API 测试"
echo "======================================"
echo ""

# 健康检查
echo "1. 健康检查..."
curl -s "${BASE_URL}/api/agent/health"
echo -e "\n"

# 测试OpenAI模型
echo "2. 测试OpenAI模型 - 计算器工具..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我计算 123 * 456",
    "model": "openai"
  }' | jq '.'
echo ""

# 测试Claude模型
echo "3. 测试Claude模型 - 天气查询..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "北京今天天气怎么样？",
    "model": "claude"
  }' | jq '.'
echo ""

# 测试千问模型
echo "4. 测试千问模型 - 数学计算..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "计算 (100 + 200) / 2",
    "model": "qwen"
  }' | jq '.'
echo ""

# 测试豆包模型
echo "5. 测试豆包模型 - 天气查询..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "上海的天气如何？",
    "model": "doubao"
  }' | jq '.'
echo ""

# 测试对话记忆
echo "6. 测试对话记忆..."
CONV_ID="test-conversation-$(date +%s)"

echo "第一轮对话..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d "{
    \"message\": \"我叫张三\",
    \"model\": \"openai\",
    \"conversationId\": \"${CONV_ID}\"
  }" | jq '.'
echo ""

echo "第二轮对话（测试记忆）..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d "{
    \"message\": \"我叫什么名字？\",
    \"model\": \"openai\",
    \"conversationId\": \"${CONV_ID}\"
  }" | jq '.'
echo ""

echo "======================================"
echo "测试完成"
echo "======================================"
