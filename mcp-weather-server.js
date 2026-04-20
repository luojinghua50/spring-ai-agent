const express = require('express');
const app = express();

app.use(express.json());

// 模拟天气数据
const weatherData = {
  '北京': { temp: 15, condition: '晴', humidity: 45 },
  '上海': { temp: 20, condition: '多云', humidity: 60 },
  '深圳': { temp: 28, condition: '晴', humidity: 70 },
  '厦门': { temp: 25, condition: '晴', humidity: 65 },
  '广州': { temp: 27, condition: '阴', humidity: 75 },
  '杭州': { temp: 18, condition: '小雨', humidity: 80 }
};

// MCP 协议处理
app.post('/', (req, res) => {
  const { method, params, id } = req.body;

  console.log(`收到MCP请求: ${method}`, params);

  if (method === 'tools/call') {
    const { name, arguments: args } = params;

    if (name === 'get_weather') {
      const city = args.city;
      const unit = args.unit || 'celsius';

      console.log(`查询天气 - 城市: ${city}, 单位: ${unit}`);

      // 查找天气数据
      const weather = weatherData[city];

      if (weather) {
        let temp = weather.temp;
        let unitSymbol = '°C';

        // 转换温度单位
        if (unit === 'fahrenheit') {
          temp = Math.round(temp * 9 / 5 + 32);
          unitSymbol = '°F';
        }

        const result = `${city}的天气：${weather.condition}，温度${temp}${unitSymbol}，湿度${weather.humidity}%`;

        console.log(`返回结果: ${result}`);

        res.json({
          jsonrpc: '2.0',
          id: id,
          result: {
            content: [{
              type: 'text',
              text: result
            }]
          }
        });
      } else {
        console.log(`城市未找到: ${city}`);

        res.json({
          jsonrpc: '2.0',
          id: id,
          error: {
            code: -32000,
            message: `未找到城市 ${city} 的天气数据`
          }
        });
      }
    } else {
      res.json({
        jsonrpc: '2.0',
        id: id,
        error: {
          code: -32601,
          message: `未知工具: ${name}`
        }
      });
    }
  } else if (method === 'tools/list') {
    console.log('返回工具列表');

    res.json({
      jsonrpc: '2.0',
      id: id,
      result: {
        tools: [{
          name: 'get_weather',
          description: '查询指定城市的实时天气信息',
          inputSchema: {
            type: 'object',
            properties: {
              city: {
                type: 'string',
                description: '城市名称，例如：北京、上海、深圳'
              },
              unit: {
                type: 'string',
                description: '温度单位：celsius（摄氏度）或 fahrenheit（华氏度）',
                enum: ['celsius', 'fahrenheit']
              }
            },
            required: ['city']
          }
        }]
      }
    });
  } else {
    res.json({
      jsonrpc: '2.0',
      id: id,
      error: {
        code: -32601,
        message: `未知方法: ${method}`
      }
    });
  }
});

// 健康检查
app.get('/health', (req, res) => {
  res.json({ status: 'ok', service: 'MCP Weather Server' });
});

const PORT = process.env.PORT || 3000;

app.listen(PORT, () => {
  console.log('='.repeat(50));
  console.log('MCP Weather Server 已启动');
  console.log(`监听端口: ${PORT}`);
  console.log(`健康检查: http://localhost:${PORT}/health`);
  console.log('='.repeat(50));
  console.log('\n支持的城市:', Object.keys(weatherData).join(', '));
  console.log('\n等待MCP请求...\n');
});
