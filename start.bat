@echo off
echo ======================================
echo Spring AI Agent 快速启动脚本
echo ======================================
echo.

REM 检查Java
where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo 错误: 未找到Java，请先安装JDK 17或更高版本
    pause
    exit /b 1
)

echo √ Java检查通过

REM 检查Maven
where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo 错误: 未找到Maven，请先安装Maven 3.6+
    pause
    exit /b 1
)

echo √ Maven检查通过

REM 检查API密钥
if "%OPENAI_API_KEY%"=="" if "%CLAUDE_API_KEY%"=="" if "%QWEN_API_KEY%"=="" if "%DOUBAO_API_KEY%"=="" (
    echo.
    echo 警告: 未检测到任何API密钥环境变量
    echo 请设置至少一个模型的API密钥：
    echo   set OPENAI_API_KEY=your-key
    echo   set CLAUDE_API_KEY=your-key
    echo   set QWEN_API_KEY=your-key
    echo   set DOUBAO_API_KEY=your-key
    echo.
    set /p continue="是否继续？(y/n) "
    if /i not "%continue%"=="y" exit /b 1
)

REM 编译项目
echo.
echo 正在编译项目...
call mvn clean package -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo 错误: 编译失败
    pause
    exit /b 1
)

echo √ 编译成功

REM 启动应用
echo.
echo 正在启动应用...
echo 访问地址: http://localhost:8080
echo 健康检查: http://localhost:8080/api/agent/health
echo.
echo 按 Ctrl+C 停止应用
echo.

java -jar target\spring-ai-agent-1.0.0.jar
pause
