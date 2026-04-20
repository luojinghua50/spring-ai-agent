# MCP 天气工具集成指南

## 概述

本项目已集成 MCP (Model Context Protocol) 协议，支持通过 MCP 调用真实的天气 API。

## 架构

```
Claude Agent
    ↓
McpWeatherTool (工具层)
    ↓
McpClient (MCP客户端)
    ↓
MCP Server (天气服务)
    ↓
Weather API (真实天气接口)
```

## 配置

### 1. 启用 MCP 天气工具

在 `application.yml` 中配置：

```yaml
mcp:
  weather:
    enabled: true  # 启用MCP天气工具
    server-url: http://localhost:3000  # MCP服务器地址
```

### 2. 配置说明

- `enabled: true` - 使用 MCP 协议调用真实天气 API
- `enabled: false` - 使用模拟天气数据（默认）
- `server-url` - MCP 服务器地址

## MCP 服务器实现

### 方式一：使用现有的 MCP 天气服务器

如果你有现成的 MCP 天气服务器，直接配置 URL 即可。

### 方式二：创建简单的 MCP 天气服务器

创建一个 Node.js MCP 服务器示例：

```javascript
// mcp-weather-server.js
const express = require('express');
const axios = require('axios');
const app = express();

app.use(express.json());

// MCP 工具调用端点
app.post('/', async (req, res) => {
  const { method, params } = req.body;

  if (method === 'tools/call') {
    const { name, arguments: args } = params;

    if (name === 'get_weather') {
      try {
        // 调用真实的天气API（示例使用和风天气）
        const city = args.city;
        const apiKey = 'YOUR_WEATHER_API_KEY';

        // 这里替换为你的天气API
        const response = await axios.get(
          `https://api.qweather.com/v7/weather/now?location=${city}&key=${apiKey}`
        );

        const weather = response.data.now;
        const result = `${city}的天气：${weather.text}，温度${weather.temp}°C，湿度${weather.humidity}%`;

        res.json({
          jsonrpc: '2.0',
          id: req.body.id,
          result: {
            content: [{
              type: 'text',
              text: result
            }]
          }
        });
      } catch (error) {
        res.json({
          jsonrpc: '2.0',
          id: req.body.id,
          error: {
            code: -32000,
            message: '天气查询失败: ' + error.message
          }
        });
      }
    }
  } else if (method === 'tools/list') {
    res.json({
      jsonrpc: '2.0',
      id: req.body.id,
      result: {
        tools: [{
          name: 'get_weather',
          description: '查询指定城市的实时天气信息',
          inputSchema: {
            type: 'object',
            properties: {
              city: {
                type: 'string',
                description: '城市名称'
              }
            },
            required: ['city']
          }
        }]
      }
    });
  }
});

app.listen(3000, () => {
  console.log('MCP Weather Server running on http://localhost:3000');
});
```

启动服务器：
```bash
npm install express axios
node mcp-weather-server.js
```

### 方式三：使用 Python 实现

```python
# mcp_weather_server.py
from flask import Flask, request, jsonify
import requests

app = Flask(__name__)

@app.route('/', methods=['POST'])
def handle_mcp():
    data = request.json
    method = data.get('method')

    if method == 'tools/call':
        params = data.get('params', {})
        tool_name = params.get('name')
        arguments = params.get('arguments', {})

        if tool_name == 'get_weather':
            city = arguments.get('city')

            try:
                # 调用天气API（示例）
                api_key = 'YOUR_API_KEY'
                response = requests.get(
                    f'https://api.openweathermap.org/data/2.5/weather',
                    params={'q': city, 'appid': api_key, 'units': 'metric', 'lang': 'zh_cn'}
                )
                weather_data = response.json()

                temp = weather_data['main']['temp']
                description = weather_data['weather'][0]['description']

                result = f"{city}的天气：{description}，温度{temp}°C"

                return jsonify({
                    'jsonrpc': '2.0',
                    'id': data.get('id'),
                    'result': {
                        'content': [{
                            'type': 'text',
                            'text': result
                        }]
                    }
                })
            except Exception as e:
                return jsonify({
                    'jsonrpc': '2.0',
                    'id': data.get('id'),
                    'error': {
                        'code': -32000,
                        'message': f'天气查询失败: {str(e)}'
                    }
                })

    elif method == 'tools/list':
        return jsonify({
            'jsonrpc': '2.0',
            'id': data.get('id'),
            'result': {
                'tools': [{
                    'name': 'get_weather',
                    'description': '查询指定城市的实时天气信息',
                    'inputSchema': {
                        'type': 'object',
                        'properties': {
                            'city': {
                                'type': 'string',
                                'description': '城市名称'
                            }
                        },
                        'required': ['city']
                    }
                }]
            }
        })

if __name__ == '__main__':
    app.run(port=3000)
```

## 使用示例

### 1. 启动 MCP 服务器

```bash
# Node.js
node mcp-weather-server.js

# 或 Python
python mcp_weather_server.py
```

### 2. 启动 Spring AI Agent

```bash
mvn spring-boot:run
```

### 3. 测试天气查询

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "今天厦门的天气怎么样？",
    "model": "claude"
  }'
```

### 4. 查看日志

你会看到类似的日志：
```
执行MCP天气查询 - 参数: {"city":"厦门"}
调用MCP工具 - 服务器: http://localhost:3000, 工具: get_weather
MCP请求: {"jsonrpc":"2.0","id":1234567890,"method":"tools/call","params":{"name":"get_weather","arguments":{"city":"厦门"}}}
MCP响应: {"jsonrpc":"2.0","id":1234567890,"result":{"content":[{"type":"text","text":"厦门的天气：晴，温度25°C"}]}}
MCP天气查询结果: 厦门的天气：晴，温度25°C
```

## MCP 协议说明

### 请求格式

```json
{
  "jsonrpc": "2.0",
  "id": 1234567890,
  "method": "tools/call",
  "params": {
    "name": "get_weather",
    "arguments": {
      "city": "厦门"
    }
  }
}
```

### 响应格式

```json
{
  "jsonrpc": "2.0",
  "id": 1234567890,
  "result": {
    "content": [{
      "type": "text",
      "text": "厦门的天气：晴，温度25°C"
    }]
  }
}
```

### 错误响应

```json
{
  "jsonrpc": "2.0",
  "id": 1234567890,
  "error": {
    "code": -32000,
    "message": "天气查询失败: API key invalid"
  }
}
```

## 推荐的天气API

1. **和风天气** - https://dev.qweather.com/
   - 免费额度充足
   - 支持中国城市
   - 数据准确

2. **OpenWeatherMap** - https://openweathermap.org/api
   - 国际通用
   - 免费版可用

3. **高德天气** - https://lbs.amap.com/api/webservice/guide/api/weatherinfo
   - 国内稳定
   - 免费

## 故障排查

### 1. MCP 服务器连接失败

检查：
- MCP 服务器是否启动
- 端口是否正确
- 防火墙设置

### 2. 天气查询返回错误

检查：
- API key 是否配置
- 城市名称是否正确
- API 额度是否用完

### 3. 切换回模拟模式

如果 MCP 服务器不可用，可以临时切换回模拟模式：

```yaml
mcp:
  weather:
    enabled: false  # 使用模拟数据
```

## 扩展其他 MCP 工具

参考 `McpWeatherTool` 的实现，你可以轻松添加其他 MCP 工具：

```java
public class McpStockTool extends Tool {
    private final McpClient mcpClient;

    public McpStockTool(McpClient mcpClient, String serverUrl) {
        super("get_stock", "查询股票信息", parameters);
        this.mcpClient = mcpClient;
    }

    @Override
    protected String doExecute(String arguments) {
        return mcpClient.callTool(serverUrl, "get_stock", parseArguments(arguments));
    }
}
```
