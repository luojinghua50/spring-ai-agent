@echo off
setlocal enabledelayedexpansion

set BASE_URL=http://localhost:8080

echo ======================================
echo Spring AI Agent API 测试
echo ======================================
echo.

REM 健康检查
echo 1. 健康检查...
curl -s "%BASE_URL%/api/agent/health"
echo.
echo.

REM 测试OpenAI模型
echo 2. 测试OpenAI模型 - 计算器工具...
curl -s -X POST "%BASE_URL%/api/agent/chat" ^
  -H "Content-Type: application/json" ^
  -d "{\"message\": \"帮我计算 123 * 456\", \"model\": \"openai\"}"
echo.
echo.

REM 测试Claude模型
echo 3. 测试Claude模型 - 天气查询...
curl -s -X POST "%BASE_URL%/api/agent/chat" ^
  -H "Content-Type: application/json" ^
  -d "{\"message\": \"北京今天天气怎么样？\", \"model\": \"claude\"}"
echo.
echo.

REM 测试千问模型
echo 4. 测试千问模型 - 数学计算...
curl -s -X POST "%BASE_URL%/api/agent/chat" ^
  -H "Content-Type: application/json" ^
  -d "{\"message\": \"计算 (100 + 200) / 2\", \"model\": \"qwen\"}"
echo.
echo.

REM 测试豆包模型
echo 5. 测试豆包模型 - 天气查询...
curl -s -X POST "%BASE_URL%/api/agent/chat" ^
  -H "Content-Type: application/json" ^
  -d "{\"message\": \"上海的天气如何？\", \"model\": \"doubao\"}"
echo.
echo.

echo ======================================
echo 测试完成
echo ======================================
pause
