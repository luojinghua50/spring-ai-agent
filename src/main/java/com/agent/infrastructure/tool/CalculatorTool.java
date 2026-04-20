package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

/**
 * 计算器工具实现
 * 支持基本的数学运算
 */
public class CalculatorTool extends Tool {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public CalculatorTool() {
        super(
            "calculator",
            "执行数学计算。输入一个数学表达式，返回计算结果。支持加减乘除、括号等基本运算。例如：'123 * 456' 或 '(100 + 200) / 2'",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "expression", Map.of(
                        "type", "string",
                        "description", "要计算的数学表达式，例如：'123 * 456'"
                    )
                ),
                "required", new String[]{"expression"}
            )
        );
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            JsonNode jsonNode = objectMapper.readTree(arguments);
            String expression = jsonNode.get("expression").asText();

            // 安全检查：只允许数字和基本运算符
            if (!expression.matches("[0-9+\\-*/().\\s]+")) {
                return "错误：表达式包含非法字符";
            }

            // 使用简单的表达式求值（避免依赖 ScriptEngine）
            double result = evaluateExpression(expression);

            // 如果结果是整数，返回整数格式
            if (result == (long) result) {
                return String.valueOf((long) result);
            }
            return String.valueOf(result);
        } catch (Exception e) {
            return "计算错误：" + e.getMessage();
        }
    }

    /**
     * 简单的数学表达式求值
     * 支持 +, -, *, /, () 运算符
     */
    private double evaluateExpression(String expression) {
        expression = expression.replaceAll("\\s+", "");
        return parseExpression(expression);
    }

    private double parseExpression(String expr) {
        return parseAddSubtract(expr);
    }

    private double parseAddSubtract(String expr) {
        double result = parseMultiplyDivide(expr);
        int i = findLastOperator(expr, "+-");

        while (i != -1) {
            char op = expr.charAt(i);
            String left = expr.substring(0, i);
            String right = expr.substring(i + 1);

            double leftVal = parseAddSubtract(left);
            double rightVal = parseMultiplyDivide(right);

            if (op == '+') {
                result = leftVal + rightVal;
            } else {
                result = leftVal - rightVal;
            }
            break;
        }

        return result;
    }

    private double parseMultiplyDivide(String expr) {
        double result = parsePrimary(expr);
        int i = findLastOperator(expr, "*/");

        while (i != -1) {
            char op = expr.charAt(i);
            String left = expr.substring(0, i);
            String right = expr.substring(i + 1);

            double leftVal = parseMultiplyDivide(left);
            double rightVal = parsePrimary(right);

            if (op == '*') {
                result = leftVal * rightVal;
            } else {
                result = leftVal / rightVal;
            }
            break;
        }

        return result;
    }

    private double parsePrimary(String expr) {
        expr = expr.trim();

        // 处理括号
        if (expr.startsWith("(") && expr.endsWith(")")) {
            return parseExpression(expr.substring(1, expr.length() - 1));
        }

        // 解析数字
        return Double.parseDouble(expr);
    }

    private int findLastOperator(String expr, String operators) {
        int level = 0;
        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') level++;
            else if (c == '(') level--;
            else if (level == 0 && operators.indexOf(c) != -1) {
                return i;
            }
        }
        return -1;
    }
}
