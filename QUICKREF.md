# 快速参考

## 一键启动

### Windows
```bash
start.bat
```

### Linux/Mac
```bash
chmod +x start.sh
./start.sh
```

## 快速测试

### 1. 健康检查
```bash
curl http://localhost:8080/api/agent/health
```

### 2. 测试OpenAI
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "计算 100 + 200", "model": "openai"}'
```

### 3. 测试Claude
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "北京天气", "model": "claude"}'
```

### 4. 测试千问
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "123 * 456", "model": "qwen"}'
```

### 5. 测试豆包
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "上海天气", "model": "doubao"}'
```

## 环境变量配置

```bash
# Windows
set OPENAI_API_KEY=your-key
set CLAUDE_API_KEY=your-key
set QWEN_API_KEY=your-key
set DOUBAO_API_KEY=your-key

# Linux/Mac
export OPENAI_API_KEY=your-key
export CLAUDE_API_KEY=your-key
export QWEN_API_KEY=your-key
export DOUBAO_API_KEY=your-key
```

## 常用命令

```bash
# 编译
mvn clean compile

# 打包
mvn clean package -DskipTests

# 运行
mvn spring-boot:run

# 测试
mvn test

# 运行JAR
java -jar target/spring-ai-agent-1.0.0.jar
```

## 支持的模型

| 模型 | 参数值 | 说明 |
|------|--------|------|
| OpenAI | openai | GPT-4 |
| Claude | claude | Claude 3.5 Sonnet |
| 千问 | qwen | Qwen-Max |
| 豆包 | doubao | Doubao-Pro-32k |

## 内置工具

| 工具 | 名称 | 功能 |
|------|------|------|
| 计算器 | calculator | 数学表达式计算 |
| 天气 | get_weather | 天气查询（模拟） |

## 端口配置

默认端口: 8080

修改端口:
```bash
java -jar app.jar --server.port=9090
```

## 文档索引

- **README.md** - 项目说明和快速开始
- **DEPLOYMENT.md** - 详细部署指南
- **PROJECT_OVERVIEW.md** - 项目架构和技术细节
- **QUICKREF.md** - 快速参考（本文件）

## 故障排查

### 端口被占用
```bash
# 查看占用
netstat -ano | findstr :8080  # Windows
lsof -i :8080                 # Linux/Mac

# 修改端口
--server.port=9090
```

### API密钥错误
检查环境变量或application.yml配置

### 编译失败
```bash
# 清理后重新编译
mvn clean install -U
```

## 获取帮助

1. 查看 README.md
2. 查看 DEPLOYMENT.md
3. 查看 PROJECT_OVERVIEW.md
4. 提交 Issue
