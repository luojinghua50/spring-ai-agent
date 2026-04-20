// 独立的 Node.js MCP 服务器示例
// 文件: external-weather-mcp-server.js

const express = require('express');
const axios = require('axios');

const app = express();
app.use(express.json());

// 天气 API 配置
const WEATHER_API_KEY = process.env.WEATHER_API_KEY;
const WEATHER_API_URL = 'https://api.openweathermap.org/data/2.5/weather';

// MCP 协议端点
app.post('/mcp', async (req, res) => {
    const { method, params, id } = req.body;

    console.log(`收到 MCP 请求 - 方法: ${method}, ID: ${id}`);

    try {
        if (method === 'tools/list') {
            // 返回工具列表
            res.json({
                jsonrpc: '2.0',
                id,
                result: {
                    tools: [
                        {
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
                        }
                    ]
                }
            });
        } else if (method === 'tools/call') {
            // 执行工具调用
            const { name, arguments: args } = params;

            if (name === 'get_weather') {
                const { city } = args;

                // 调用真实的天气 API
                const response = await axios.get(WEATHER_API_URL, {
                    params: {
                        q: city,
                        appid: WEATHER_API_KEY,
                        units: 'metric',
                        lang: 'zh_cn'
                    }
                });

                const weather = response.data;
                const result = `${city}的天气：${weather.weather[0].description}，温度${weather.main.temp}°C，湿度${weather.main.humidity}%`;

                res.json({
                    jsonrpc: '2.0',
                    id,
                    result: {
                        content: [
                            {
                                type: 'text',
                                text: result
                            }
                        ]
                    }
                });
            } else {
                res.json({
                    jsonrpc: '2.0',
                    id,
                    error: {
                        code: -32601,
                        message: `未知工具: ${name}`
                    }
                });
            }
        } else {
            res.json({
                jsonrpc: '2.0',
                id,
                error: {
                    code: -32601,
                    message: `未知方法: ${method}`
                }
            });
        }
    } catch (error) {
        console.error('处理 MCP 请求失败:', error);
        res.json({
            jsonrpc: '2.0',
            id,
            error: {
                code: -32603,
                message: error.message
            }
        });
    }
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
    console.log(`外部 MCP 服务器运行在端口 ${PORT}`);
});

// 使用方法：
// 1. npm install express axios
// 2. export WEATHER_API_KEY=your_api_key
// 3. node external-weather-mcp-server.js
