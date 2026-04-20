#!/bin/bash

echo "======================================"
echo "DDD架构验证脚本"
echo "======================================"
echo ""

# 检查包结构
echo "1. 检查DDD四层包结构..."
REQUIRED_DIRS=(
    "src/main/java/com/agent/interfaces"
    "src/main/java/com/agent/application"
    "src/main/java/com/agent/domain"
    "src/main/java/com/agent/infrastructure"
)

for dir in "${REQUIRED_DIRS[@]}"; do
    if [ -d "$dir" ]; then
        echo "  ✓ $dir"
    else
        echo "  ✗ $dir (缺失)"
        exit 1
    fi
done

# 检查核心文件
echo ""
echo "2. 检查核心文件..."
CORE_FILES=(
    "src/main/java/com/agent/domain/model/conversation/Conversation.java"
    "src/main/java/com/agent/domain/model/agent/Agent.java"
    "src/main/java/com/agent/domain/model/tool/Tool.java"
    "src/main/java/com/agent/domain/service/AgentExecutionDomainService.java"
    "src/main/java/com/agent/application/service/AgentApplicationService.java"
    "src/main/java/com/agent/interfaces/rest/AgentController.java"
    "src/main/java/com/agent/infrastructure/config/BeanConfig.java"
)

for file in "${CORE_FILES[@]}"; do
    if [ -f "$file" ]; then
        echo "  ✓ $(basename $file)"
    else
        echo "  ✗ $(basename $file) (缺失)"
        exit 1
    fi
done

# 检查旧代码是否已删除
echo ""
echo "3. 检查旧代码是否已删除..."
OLD_DIRS=(
    "src/main/java/com/agent/core"
    "src/main/java/com/agent/model"
    "src/main/java/com/agent/memory"
)

ALL_DELETED=true
for dir in "${OLD_DIRS[@]}"; do
    if [ -d "$dir" ]; then
        echo "  ✗ $dir (仍然存在)"
        ALL_DELETED=false
    else
        echo "  ✓ $dir (已删除)"
    fi
done

if [ "$ALL_DELETED" = false ]; then
    echo ""
    echo "警告: 仍有旧代码未删除"
fi

# 统计文件数量
echo ""
echo "4. 统计文件数量..."
JAVA_COUNT=$(find src/main/java/com/agent -name "*.java" | wc -l)
echo "  Java文件总数: $JAVA_COUNT"

# 检查README
echo ""
echo "5. 检查文档..."
if [ -f "README.md" ]; then
    if grep -q "DDD" README.md; then
        echo "  ✓ README.md 已更新（包含DDD说明）"
    else
        echo "  ✗ README.md 未包含DDD说明"
    fi
else
    echo "  ✗ README.md 不存在"
fi

if [ -f "DDD_REFACTORING_REPORT.md" ]; then
    echo "  ✓ DDD_REFACTORING_REPORT.md 已创建"
else
    echo "  ✗ DDD_REFACTORING_REPORT.md 不存在"
fi

echo ""
echo "======================================"
echo "验证完成！"
echo "======================================"
echo ""
echo "下一步："
echo "1. 运行编译: mvn clean compile"
echo "2. 运行测试: mvn test"
echo "3. 启动应用: mvn spring-boot:run"
echo ""
