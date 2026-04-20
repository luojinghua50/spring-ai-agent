# MCP Weather Server

简单的 MCP 协议天气服务器，用于演示 Spring AI Agent 的 MCP 集成。

## 快速开始

### 1. 安装依赖

```bash
npm install
```

### 2. 启动服务器

```bash
npm start
```

服务器将在 http://localhost:3000 启动。

### 3. 测试服务器

```bash
# 健康检查
curl http://localhost:3000/health

# 列出工具
curl -X POST http://localhost:3000 \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/list"
  }'

# 查询天气
curl -X POST http://localhost:3000 \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 2,
    "method": "tools/call",
    "params": {
      "name": "get_weather",
      "arguments": {
        "city": "厦门"
      }
    }
  }'
```

## 支持的城市

- 北京
- 上海
- 深圳
- 厦门
- 广州
- 杭州

## 与 Spring AI Agent 集成

1. 启动此 MCP 服务器
2. 在 Spring AI Agent 的 `application.yml` 中配置：
   ```yaml
   mcp:
     weather:
       enabled: true
       server-url: http://localhost:3000
   ```
3. 启动 Spring AI Agent
4. 测试天气查询

## 扩展

要添加更多城市，编辑 `mcp-weather-server.js` 中的 `weatherData` 对象。

要接入真实天气 API，替换模拟数据部分为实际的 API 调用。
