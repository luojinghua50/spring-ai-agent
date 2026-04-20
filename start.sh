#!/bin/bash

echo "======================================"
echo "Spring AI Agent 快速启动脚本"
echo "======================================"
echo ""

# 检查Java版本
if ! command -v java &> /dev/null; then
    echo "错误: 未找到Java，请先安装JDK 17或更高版本"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "错误: Java版本过低，需要JDK 17或更高版本"
    exit 1
fi

echo "✓ Java版本检查通过"

# 检查Maven
if ! command -v mvn &> /dev/null; then
    echo "错误: 未找到Maven，请先安装Maven 3.6+"
    exit 1
fi

echo "✓ Maven检查通过"

# 检查API密钥
if [ -z "$OPENAI_API_KEY" ] && [ -z "$CLAUDE_API_KEY" ] && [ -z "$QWEN_API_KEY" ] && [ -z "$DOUBAO_API_KEY" ]; then
    echo ""
    echo "警告: 未检测到任何API密钥环境变量"
    echo "请设置至少一个模型的API密钥："
    echo "  export OPENAI_API_KEY=your-key"
    echo "  export CLAUDE_API_KEY=your-key"
    echo "  export QWEN_API_KEY=your-key"
    echo "  export DOUBAO_API_KEY=your-key"
    echo ""
    read -p "是否继续？(y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# 编译项目
echo ""
echo "正在编译项目..."
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "错误: 编译失败"
    exit 1
fi

echo "✓ 编译成功"

# 启动应用
echo ""
echo "正在启动应用..."
echo "访问地址: http://localhost:8080"
echo "健康检查: http://localhost:8080/api/agent/health"
echo ""
echo "按 Ctrl+C 停止应用"
echo ""

java -jar target/spring-ai-agent-1.0.0.jar
