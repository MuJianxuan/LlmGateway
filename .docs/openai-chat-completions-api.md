# OpenAI Chat Completions API 集成文档

本文档介绍 llmGateway 项目中 OpenAI Chat Completions API 的完整实现，支持完整的 OpenAI API 参数。

## 目录

- [概述](#概述)
- [项目结构](#项目结构)
- [核心组件](#核心组件)
- [API 接口](#api-接口)
- [配置说明](#配置说明)
- [使用示例](#使用示例)
- [支持的参数](#支持的参数)

## 概述

本实现基于 [OpenAI Java SDK 4.11.0](https://github.com/openai/openai-java)，提供与 OpenAI `/v1/chat/completions` 端点完全兼容的 REST API，支持：

- ✅ 完整的请求参数支持
- ✅ 流式和非流式响应
- ✅ 多模态内容支持（文本、图片等）
- ✅ 工具调用（Function Calling）
- ✅ 自定义模型支持
- ✅ 额外参数扩展（支持未文档化的参数）

## 项目结构

```
src/main/java/org/ai/llmGateway/
├── config/
│   └── OpenAIConfig.java              # OpenAI 客户端配置
├── controller/
│   └── ChatCompletionController.java  # REST API 控制器
├── dto/
│   ├── ChatCompletionRequest.java     # 请求参数 DTO
│   └── Message.java                   # 消息 DTO
└── service/
    └── OpenAIService.java             # 业务逻辑服务
```

## 核心组件

### 1. DTO 层

#### ChatCompletionRequest.java
定义了完整的 OpenAI Chat Completions 请求参数，包括：

- **基础参数**: `model`, `messages`, `temperature`, `top_p`
- **Token 控制**: `max_tokens`, `max_completion_tokens`
- **采样参数**: `n`, `stop`, `presence_penalty`, `frequency_penalty`
- **输出控制**: `stream`, `logprobs`, `top_logprobs`
- **高级功能**: `response_format`, `tools`, `tool_choice`
- **元数据**: `metadata`, `user`, `seed`
- **扩展参数**: `headers`, `query_params`, `additional_body`

#### Message.java
表示对话消息，支持：

- **角色类型**: `system`, `user`, `assistant`, `tool`
- **内容类型**: 文本、多模态内容（ContentPart）
- **工具调用**: `tool_calls`, `tool_call_id`

### 2. 配置层

#### OpenAIConfig.java
配置 OpenAI 客户端 Bean，支持：

- 从配置文件读取 API Key
- 环境变量支持 (`OPENAI_API_KEY`)
- 自定义 Base URL（支持代理）
- 自动连接到 OpenAI API

### 3. 服务层

#### OpenAIService.java
核心业务逻辑，提供两个主要方法：

```java
// 非流式请求
ChatCompletion createChatCompletion(ChatCompletionRequest request)

// 流式请求
SseEmitter createStreamingChatCompletion(ChatCompletionRequest request)
```

**关键特性**：

- 参数映射：将 DTO 转换为 OpenAI SDK 参数
- 模型解析：支持自定义模型名称
- 消息处理：支持多种消息角色和格式
- 流式处理：使用 SSE 实现实时流式响应
- 错误处理：完善的异常处理和日志记录

### 4. 控制器层

#### ChatCompletionController.java
REST API 端点：

- `POST /v1/chat/completions` - 创建聊天补全
- `GET /v1/chat` - 获取 API 信息
- `GET /v1/chat/health` - 健康检查

## API 接口

### 创建聊天补全

**端点**: `POST /v1/chat/completions`

**请求示例**:

```json
{
  "model": "gpt-4",
  "messages": [
    {"role": "system", "content": "You are a helpful assistant."},
    {"role": "user", "content": "What is the capital of France?"}
  ],
  "temperature": 0.7,
  "max_tokens": 150,
  "stream": false
}
```

**响应示例**:

```json
{
  "success": true,
  "data": {
    "id": "chatcmpl-123",
    "object": "chat.completion",
    "created": 1677652288,
    "model": "gpt-4",
    "choices": [{
      "index": 0,
      "message": {
        "role": "assistant",
        "content": "The capital of France is Paris."
      },
      "finish_reason": "stop"
    }],
    "usage": {
      "prompt_tokens": 20,
      "completion_tokens": 10,
      "total_tokens": 30
    }
  }
}
```

### 流式响应

**请求参数**: 设置 `"stream": true` 或查询参数 `?stream=true`

**响应格式**: Server-Sent Events (SSE)

```
data: {"id":"chatcmpl-123","choices":[{"delta":{"content":"The"}}]}

data: {"id":"chatcmpl-123","choices":[{"delta":{"content":" capital"}}]}

data: {"id":"chatcmpl-123","choices":[{"delta":{"content":" of"}}]}
```

## 配置说明

### application.yaml

```yaml
openai:
  # API Key - 支持环境变量 OPENAI_API_KEY
  api-key: ${OPENAI_API_KEY:}
  # Base URL - 可选，用于代理或自定义端点
  # base-url: https://api.openai.com/v1
```

### 环境变量

```bash
# 设置 OpenAI API Key
export OPENAI_API_KEY=your_api_key_here

# 可选：设置自定义 Base URL
export OPENAI_BASE_URL=https://your-proxy.com/v1
```

## 使用示例

### cURL 示例

```bash
# 基本请求
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -d '{
    "model": "gpt-4",
    "messages": [
      {"role": "user", "content": "Hello!"}
    ]
  }'

# 流式请求
curl -X POST "http://localhost:8080/v1/chat/completions?stream=true" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -d '{
    "model": "gpt-4",
    "messages": [
      {"role": "user", "content": "Tell me a story"}
    ],
    "stream": true
  }'
```

### Java 示例

```java
RestTemplate restTemplate = new RestTemplate();

// 构建请求
ChatCompletionRequest request = new ChatCompletionRequest();
request.setModel("gpt-4");
request.setMessages(List.of(
    Message.system("You are a helpful assistant."),
    Message.user("What is the weather today?")
));
request.setTemperature(0.7);
request.setMaxTokens(150);

// 发送请求
String url = "http://localhost:8080/v1/chat/completions";
ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

// 处理响应
Map<String, Object> body = response.getBody();
System.out.println("Response: " + body);
```

## 支持的参数

### 完整参数列表

| 参数 | 类型 | 必需 | 说明 |
|------|------|------|------|
| `model` | string | ✅ | 要使用的模型 ID |
| `messages` | array | ✅ | 对话消息列表 |
| `temperature` | number | ❌ | 采样温度 (0-2) |
| `top_p` | number | ❌ | 核采样 (0-1) |
| `max_tokens` | integer | ❌ | 最大 token 数 |
| `max_completion_tokens` | integer | ❌ | 最大完成 token 数 |
| `stream` | boolean | ❌ | 是否流式输出 |
| `n` | integer | ❌ | 生成数量 |
| `stop` | string/array | ❌ | 停止序列 |
| `presence_penalty` | number | ❌ | 存在惩罚 (-2.0 到 2.0) |
| `frequency_penalty` | number | ❌ | 频率惩罚 (-2.0 到 2.0) |
| `logit_bias` | map | ❌ | logit 偏置 |
| `logprobs` | boolean | ❌ | 是否返回 logprobs |
| `top_logprobs` | integer | ❌ | 返回的 top logprobs 数量 |
| `response_format` | object | ❌ | 响应格式 (如 `{"type": "json_object"}`) |
| `seed` | integer | ❌ | 随机种子 |
| `tools` | array | ❌ | 工具列表 |
| `tool_choice` | object/string | ❌ | 工具选择策略 |
| `user` | string | ❌ | 用户标识 |
| `metadata` | map | ❌ | 元数据 |

### 扩展参数

- `headers`: 额外的 HTTP 请求头
- `query_params`: 额外的查询参数
- `additional_body`: 额外的请求体属性（支持未文档化的参数）

## 高级功能

### 多模态内容支持

```json
{
  "model": "gpt-4-vision-preview",
  "messages": [
    {
      "role": "user",
      "contents": [
        {
          "type": "text",
          "text": "What's in this image?"
        },
        {
          "type": "image_url",
          "image_url": {
            "url": "https://example.com/image.jpg"
          }
        }
      ]
    }
  ]
}
```

### 工具调用（Function Calling）

```json
{
  "model": "gpt-4",
  "messages": [
    {
      "role": "user",
      "content": "What's the weather in San Francisco?"
    }
  ],
  "tools": [
    {
      "type": "function",
      "function": {
        "name": "get_weather",
        "description": "Get the current weather in a location",
        "parameters": {
          "type": "object",
          "properties": {
            "location": {
              "type": "string",
              "description": "The city and state"
            }
          },
          "required": ["location"]
        }
      }
    }
  ]
}
```

## 错误处理

API 返回标准化的错误响应：

```json
{
  "success": false,
  "message": "请求处理失败: Invalid API key",
  "type": "api_error"
}
```

## 技术栈

- **Spring Boot**: 3.5.8
- **OpenAI Java SDK**: 4.11.0
- **Java**: 21
- **构建工具**: Maven

## 参考资料

- [OpenAI API 文档](https://platform.openai.com/docs/api-reference/chat)
- [OpenAI Java SDK GitHub](https://github.com/openai/openai-java)
- [Spring Boot 文档](https://spring.io/projects/spring-boot)

## 许可证

本项目遵循与 llmGateway 相同的许可证。
