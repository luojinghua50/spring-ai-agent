# Spring AI Agent 部署指南

## 环境要求

- JDK 17 或更高版本
- Maven 3.6+ 或 Gradle 7+
- 至少一个大模型的API密钥（OpenAI、Claude、千问或豆包）

## 部署步骤

### 1. 安装依赖

#### Windows
```bash
# 安装JDK 17
# 下载地址: https://adoptium.net/

# 安装Maven
# 下载地址: https://maven.apache.org/download.cgi
# 配置环境变量 MAVEN_HOME 和 PATH
```

#### Linux/Mac
```bash
# 安装JDK
sudo apt install openjdk-17-jdk  # Ubuntu/Debian
brew install openjdk@17          # macOS

# 安装Maven
sudo apt install maven           # Ubuntu/Debian
brew install maven               # macOS
```

### 2. 配置API密钥

#### 方式1: 修改配置文件
编辑 `src/main/resources/application.yml`:
```yaml
spring:
  ai:
    openai:
      api-key: sk-your-openai-key

models:
  claude:
    api-key: sk-ant-your-claude-key
  qwen:
    api-key: your-qwen-key
  doubao:
    api-key: your-doubao-key
```

#### 方式2: 使用环境变量（推荐）
```bash
# Windows
set OPENAI_API_KEY=sk-your-openai-key
set CLAUDE_API_KEY=sk-ant-your-claude-key
set QWEN_API_KEY=your-qwen-key
set DOUBAO_API_KEY=your-doubao-key

# Linux/Mac
export OPENAI_API_KEY=sk-your-openai-key
export CLAUDE_API_KEY=sk-ant-your-claude-key
export QWEN_API_KEY=your-qwen-key
export DOUBAO_API_KEY=your-doubao-key
```

### 3. 编译项目

```bash
# 清理并编译
mvn clean compile

# 打包（生成可执行JAR）
mvn clean package -DskipTests
```

编译成功后，会在 `target/` 目录生成 `spring-ai-agent-1.0.0.jar`

### 4. 运行应用

#### 开发模式
```bash
mvn spring-boot:run
```

#### 生产模式
```bash
java -jar target/spring-ai-agent-1.0.0.jar
```

#### 指定配置文件
```bash
java -jar target/spring-ai-agent-1.0.0.jar --spring.config.location=file:./application.yml
```

#### 指定端口
```bash
java -jar target/spring-ai-agent-1.0.0.jar --server.port=9090
```

### 5. 验证部署

#### 健康检查
```bash
curl http://localhost:8080/api/agent/health
```

预期响应: `OK`

#### 测试API
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "计算 100 + 200",
    "model": "openai"
  }'
```

预期响应:
```json
{
  "response": "300",
  "model": "openai",
  "toolCalls": [...],
  "steps": [...]
}
```

## Docker部署

### 1. 创建Dockerfile
```dockerfile
FROM openjdk:17-jdk-slim
WORKDIR /app
COPY target/spring-ai-agent-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 2. 构建镜像
```bash
mvn clean package -DskipTests
docker build -t spring-ai-agent:1.0.0 .
```

### 3. 运行容器
```bash
docker run -d \
  -p 8080:8080 \
  -e OPENAI_API_KEY=your-key \
  -e CLAUDE_API_KEY=your-key \
  -e QWEN_API_KEY=your-key \
  -e DOUBAO_API_KEY=your-key \
  --name spring-ai-agent \
  spring-ai-agent:1.0.0
```

## 生产环境配置建议

### 1. JVM参数优化
```bash
java -Xms512m -Xmx2g \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -jar target/spring-ai-agent-1.0.0.jar
```

### 2. 日志配置
在 `application.yml` 中配置:
```yaml
logging:
  level:
    root: INFO
    com.agent: DEBUG
  file:
    name: logs/spring-ai-agent.log
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
```

### 3. 使用systemd管理（Linux）
创建 `/etc/systemd/system/spring-ai-agent.service`:
```ini
[Unit]
Description=Spring AI Agent
After=network.target

[Service]
Type=simple
User=appuser
WorkingDirectory=/opt/spring-ai-agent
ExecStart=/usr/bin/java -jar /opt/spring-ai-agent/spring-ai-agent-1.0.0.jar
Restart=on-failure
Environment="OPENAI_API_KEY=your-key"
Environment="CLAUDE_API_KEY=your-key"

[Install]
WantedBy=multi-user.target
```

启动服务:
```bash
sudo systemctl daemon-reload
sudo systemctl enable spring-ai-agent
sudo systemctl start spring-ai-agent
sudo systemctl status spring-ai-agent
```

## 故障排查

### 1. 端口被占用
```bash
# 查看端口占用
netstat -ano | findstr :8080  # Windows
lsof -i :8080                 # Linux/Mac

# 修改端口
java -jar app.jar --server.port=9090
```

### 2. API密钥错误
检查日志中的错误信息:
```bash
tail -f logs/spring-ai-agent.log
```

### 3. 依赖下载失败
配置Maven镜像（阿里云）:
编辑 `~/.m2/settings.xml`:
```xml
<mirrors>
  <mirror>
    <id>aliyun</id>
    <mirrorOf>central</mirrorOf>
    <url>https://maven.aliyun.com/repository/public</url>
  </mirror>
</mirrors>
```

### 4. 内存不足
增加JVM堆内存:
```bash
java -Xmx4g -jar app.jar
```

## 性能监控

### 1. Spring Boot Actuator
添加依赖后访问:
- http://localhost:8080/actuator/health
- http://localhost:8080/actuator/metrics

### 2. 日志监控
```bash
# 实时查看日志
tail -f logs/spring-ai-agent.log

# 查看错误日志
grep ERROR logs/spring-ai-agent.log
```

## 安全建议

1. **不要在代码中硬编码API密钥**
2. **使用HTTPS部署生产环境**
3. **配置防火墙规则**
4. **定期更新依赖版本**
5. **限制API访问频率**

## 扩展部署

### 负载均衡
使用Nginx进行负载均衡:
```nginx
upstream spring_ai_agent {
    server localhost:8080;
    server localhost:8081;
    server localhost:8082;
}

server {
    listen 80;
    location /api/ {
        proxy_pass http://spring_ai_agent;
    }
}
```

### 集群部署
使用Redis共享会话:
```yaml
spring:
  redis:
    host: localhost
    port: 6379
```

## 联系支持

如有问题，请查看 README.md 或提交Issue。
