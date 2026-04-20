package com.agent;

import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.ToolCall;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.infrastructure.tool.CalculatorTool;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模型和工具单元测试
 */
class ModelProviderTest {

    @Test
    void testCalculatorTool() {
        CalculatorTool calculator = new CalculatorTool();

        assertEquals("calculator", calculator.getName());
        assertTrue(calculator.getDescription().contains("数学计算"));

        // 测试加法
        String result1 = calculator.execute("{\"expression\": \"100 + 200\"}");
        assertEquals("300", result1);

        // 测试乘法
        String result2 = calculator.execute("{\"expression\": \"123 * 456\"}");
        assertEquals("56088", result2);

        // 测试除法
        String result3 = calculator.execute("{\"expression\": \"(100 + 200) / 2\"}");
        assertEquals("150", result3);

        // 测试非法表达式
        String result4 = calculator.execute("{\"expression\": \"alert('xss')\"}");
        assertTrue(result4.contains("错误") || result4.contains("非法"));
    }

    @Test
    void testToolParameters() {
        CalculatorTool calculator = new CalculatorTool();
        Map<String, Object> params = calculator.getParameters();

        assertNotNull(params);
        assertEquals("object", params.get("type"));
        assertTrue(params.containsKey("properties"));
        assertTrue(params.containsKey("required"));
    }

    @Test
    void testDomainValueObjects() {
        // 测试Message值对象
        Message message = Message.userMessage("Hello");
        assertEquals("user", message.role());
        assertEquals("Hello", message.content());
        assertTrue(message.isUserMessage());

        Message assistantMsg = Message.assistantMessage("Hi there");
        assertEquals("assistant", assistantMsg.role());
        assertTrue(assistantMsg.isAssistantMessage());

        // 测试ToolCall值对象
        ToolCall toolCall = new ToolCall("1", "calculator", "{\"expression\": \"1+1\"}");
        assertEquals("1", toolCall.id());
        assertEquals("calculator", toolCall.name());
        assertEquals("{\"expression\": \"1+1\"}", toolCall.arguments());
    }

    @Test
    void testModelProviderAdapterInterface() {
        // 测试ModelProviderAdapter.ModelResponse记录类
        ModelProviderAdapter.ModelResponse response = new ModelProviderAdapter.ModelResponse(
            "Response content",
            java.util.List.of(new ToolCall("1", "calculator", "{}")),
            "stop"
        );
        assertEquals("Response content", response.content());
        assertEquals(1, response.toolCalls().size());
        assertEquals("stop", response.finishReason());
    }
}
