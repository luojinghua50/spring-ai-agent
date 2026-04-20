#!/bin/bash

# Claude Code 测试脚本

BASE_URL="http://localhost:8080"

echo "======================================"
echo "Claude Code 完整测试"
echo "======================================"
echo ""

# 检查是否提供了API密钥
if [ -z "$1" ]; then
    echo "用法: ./test-claude-code.sh <your-claude-api-key>"
    echo ""
    echo "示例: ./test-claude-code.sh sk-ant-api03-xxx"
    echo ""
    exit 1
fi

API_KEY="$1"

echo "步骤1: 配置Claude Code API密钥..."
curl -s -X POST "${BASE_URL}/api/config/claude-code/api-key" \
  -H "Content-Type: application/json" \
  -d "{\"apiKey\": \"${API_KEY}\"}" | jq '.'
echo ""

echo "步骤2: 查看当前配置..."
curl -s "${BASE_URL}/api/config/claude-code" | jq '.'
echo ""

echo "步骤3: 测试基本对话..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你好，请用一句话介绍你自己",
    "model": "claude-code"
  }' | jq '.'
echo ""

echo "步骤4: 测试计算器工具..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我计算 999 * 888",
    "model": "claude-code"
  }' | jq '.'
echo ""

echo "步骤5: 测试天气查询工具..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "北京今天天气怎么样？",
    "model": "claude-code"
  }' | jq '.'
echo ""

echo "步骤6: 测试对话记忆（第一轮）..."
CONV_ID="test-conv-$(date +%s)"
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d "{
    \"message\": \"我叫李明，我是一名软件工程师\",
    \"model\": \"claude-code\",
    \"conversationId\": \"${CONV_ID}\"
  }" | jq '.'
echo ""

echo "步骤7: 测试对话记忆（第二轮）..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d "{
    \"message\": \"我叫什么名字？我的职业是什么？\",
    \"model\": \"claude-code\",
    \"conversationId\": \"${CONV_ID}\"
  }" | jq '.'
echo ""

echo "步骤8: 测试切换模型到Sonnet..."
curl -s -X POST "${BASE_URL}/api/config/claude-code/model" \
  -H "Content-Type: application/json" \
  -d '{"model": "claude-sonnet-4-6"}' | jq '.'
echo ""

echo "步骤9: 验证模型切换..."
curl -s "${BASE_URL}/api/config/claude-code" | jq '.'
echo ""

echo "步骤10: 使用新模型测试..."
curl -s -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "计算 (100 + 200) * 3",
    "model": "claude-code"
  }' | jq '.'
echo ""

echo "======================================"
echo "测试完成！"
echo "======================================"
echo ""
echo "总结："
echo "✓ API密钥配置"
echo "✓ 基本对话"
echo "✓ 工具调用（计算器）"
echo "✓ 工具调用（天气）"
echo "✓ 对话记忆"
echo "✓ 动态切换模型"
echo ""
