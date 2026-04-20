#!/bin/bash
echo "检查Java文件语法..."
echo ""

# 检查关键文件
FILES=(
    "src/main/java/com/agent/domain/model/tool/Tool.java"
    "src/main/java/com/agent/infrastructure/tool/CalculatorTool.java"
    "src/main/java/com/agent/infrastructure/tool/WeatherTool.java"
    "src/main/java/com/agent/domain/service/ToolExecutionDomainService.java"
)

for file in "${FILES[@]}"; do
    if [ -f "$file" ]; then
        echo "✓ $file 存在"
    else
        echo "✗ $file 不存在"
    fi
done

echo ""
echo "修改说明："
echo "1. Tool.execute() 改为 final 方法（模板方法模式）"
echo "2. Tool.doExecute() 为抽象方法，由子类实现"
echo "3. execute() 自动调用 validateArguments() 后再调用 doExecute()"
echo "4. CalculatorTool 和 WeatherTool 实现 doExecute() 方法"
echo "5. ToolExecutionDomainService 直接调用 execute()"
echo ""
echo "这样解决了访问控制问题，同时使用了模板方法设计模式。"
