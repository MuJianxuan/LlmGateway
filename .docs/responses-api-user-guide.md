# Responses API 用户指南

## 📖 目录

- [概述](#概述)
- [核心功能](#核心功能)
- [前置要求](#前置要求)
- [快速开始](#快速开始)
- [配置Provider](#配置provider)
- [API使用指南](#api使用指南)
  - [非流式请求](#非流式请求)
  - [流式请求](#流式请求)
  - [工具调用](#工具调用)
  - [结构化输出](#结构化输出)
- [错误处理](#错误处理)
- [最佳实践](#最佳实践)
- [常见问题](#常见问题)

---

## 概述

LLM Gateway 的 `/v1/responses` 接口实现了对 OpenAI Responses API 的统一接入支持。该接口遵循 OpenAI Responses API 协议规范，支持多种高级功能，包括流式响应、工具调用、结构化输出等。

### 主要特点

- ✅ **统一接入**: 通过单一网关访问多个 LLM Provider
- ✅ **协议兼容**: 完全兼容 OpenAI Responses API 协议
- ✅ **流式支持**: 支持 Server-Sent Events (SSE) 流式响应
- ✅ **高级功能**: 支持工具调用、结构化输出、并行工具调用
- ✅ **安全可靠**: API Key 认证、速率限制、请求日志

### 协议对比

| 特性 | /v1/chat/completions | /v1/responses |
|------|---------------------|---------------|
| 基础对话 | ✅ | ✅ |
| 流式响应 | ✅ | ✅ |
| 工具调用 | ✅ | ✅ |
| 结构化输出 | ⚠️ 有限 | ✅ 完整支持 |
| 并行工具调用 | ✅ | ✅ |
| 多模态输入 | ✅ | ✅ |
| **响应格式** | Chat 格式 | **Response 格式** |

---

## 核心功能

### 1. 基础对话

发送消息并接收 AI 响应，支持多轮对话上下文。

### 2. 流式响应

实时接收 AI 生成的内容，降低首字延迟 (TTFF)。

### 3. 工具调用 (Function Calling)

支持 AI 调用外部工具和函数，实现更强大的功能扩展。

### 4. 结构化输出

指定 JSON Schema，让 AI 返回符合特定格式的 JSON 数据。

### 5. 并行工具调用

支持同时调用多个工具，提升处理效率。

---

## 前置要求

### 1. 网关要求

- LLM Gateway 服务正常运行 (端口 8080)
- 已创建至少一个 API Key
- 已配置支持 Responses API 的 Provider

### 2. Provider 要求

当前实现仅支持 **OpenAI 类型** 的 Provider 使用 Responses API。

**Provider 配置要求**:
- `provider_type`: 必须为 `openai`
- `supports_responses_api`: 必须设置为 `true`
- `enabled`: 必须为 `true`
- `api_key_encrypted`: 有效的 OpenAI API Key

### 3. 模型配置

- 需要在系统中创建 Channel，配置模型别名
- 模型必须是 Provider 支持的 Responses API 模型 (如 `gpt-4.1`)

---

## 快速开始

### 步骤 1: 配置 Provider

**方式一: 通过 Web UI 配置**

1. 访问 `http://localhost:5173/providers`
2. 点击 "添加提供商"
3. 填写配置:
   ```
   名称: openai-responses
   提供商类型: openai
   Base URL: https://api.openai.com
   API Key: sk-... (你的 OpenAI API Key)
   启用: ✓
   支持 Responses API: ✓  <-- 重要!
   ```
4. 点击 "保存"

**方式二: 通过 API 配置**

```bash
curl -X POST http://localhost:8080/api/providers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "openai-responses",
    "providerType": "openai",
    "baseUrl": "https://api.openai.com",
    "apiKeyEncrypted": "sk-your-api-key-here",
    "enabled": true,
    "supportsResponsesApi": true
  }'
```

### 步骤 2: 创建 Channel (模型路由)

```bash
curl -X POST http://localhost:8080/api/channels \
  -H "Content-Type: application/json" \
  -d '{
    "name": "gpt-4.1-channel",
    "providerId": 1,
    "modelAlias": "gpt-4.1",
    "modelName": "gpt-4.1",
    "enabled": true
  }'
```

### 步骤 3: 发送第一个请求

**非流式请求**:

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_GATEWAY_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {
        "role": "user",
        "content": "Hello, how are you?"
      }
    ]
  }'
```

**流式请求**:

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_GATEWAY_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "stream": true,
    "input": [
      {
        "role": "user",
        "content": "Tell me a joke"
      }
    ]
  }'
```

---

## 配置 Provider

### Provider 配置字段说明

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `name` | String | ✅ | Provider 唯一名称 |
| `providerType` | String | ✅ | 必须为 `"openai"` (当前限制) |
| `baseUrl` | String | ✅ | API 基础 URL |
| `apiKeyEncrypted` | String | ✅ | 加密后的 API Key |
| `enabled` | Boolean | ✅ | 是否启用 |
| `supportsResponsesApi` | Boolean | ✅ | **是否支持 Responses API** |

### 注意事项

⚠️ **当前限制**: Responses API 功能仅支持 `provider_type = "openai"` 的 Provider。

如需使用其他 Provider (如 Anthropic)，请使用 `/v1/chat/completions` 或 `/v1/messages` 接口。

---

## API 使用指南

### 接口基本信息

- **端点**: `POST /v1/responses`
- **认证**: `Authorization: Bearer YOUR_GATEWAY_API_KEY`
- **Content-Type**: `application/json`
- **响应格式**: JSON (非流式) / SSE (流式)

### 请求头

```http
Authorization: Bearer YOUR_GATEWAY_API_KEY
Content-Type: application/json
```

### 通用请求参数

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `model` | String | ✅ | 模型别名 (配置的 Channel 的 modelAlias) |
| `input` | Array | ✅ | 对话消息数组 |
| `stream` | Boolean | ❌ | 是否使用流式响应 (默认 false) |
| `tools` | Array | ❌ | 可用工具列表 |
| `parallel_tool_calls` | Boolean | ❌ | 是否允许并行调用工具 (默认 true) |
| `text_format` | Object | ❌ | 结构化输出配置 |
| `temperature` | Number | ❌ | 采样温度 (0-2) |
| `max_tokens` | Integer | ❌ | 最大生成 token 数 |
| `top_p` | Number | ❌ | nucleus 采样参数 |
| `user` | String | ❌ | 用户标识 |

---

### 非流式请求

#### 基础示例

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {
        "role": "user",
        "content": "Explain quantum computing in simple terms"
      }
    ],
    "max_tokens": 500,
    "temperature": 0.7
  }'
```

#### 响应示例

```json
{
  "id": "resp_abc123xyz456",
  "object": "response",
  "created": 1699000000,
  "model": "gpt-4.1",
  "output": [
    {
      "role": "assistant",
      "content": [
        {
          "type": "text",
          "text": "Quantum computing is like..."
        }
      ]
    }
  ],
  "usage": {
    "total_tokens": 150,
    "input_tokens": 20,
    "output_tokens": 130
  }
}
```

#### 多轮对话

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {
        "role": "system",
        "content": "You are a helpful assistant."
      },
      {
        "role": "user",
        "content": "What is the capital of France?"
      },
      {
        "role": "assistant",
        "content": "The capital of France is Paris."
      },
      {
        "role": "user",
        "content": "And what is its population?"
      }
    ]
  }'
```

---

### 流式请求

#### 启用流式

设置 `stream: true` 即可启用流式响应。

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "stream": true,
    "input": [
      {
        "role": "user",
        "content": "Write a short poem about coding"
      }
    ]
  }'
```

#### SSE 流式响应格式

```
data: {"id":"resp_123","output":[{"content":[{"text":"In "},"type":"text"],"role":"assistant"}],"type":"response.delta"}

data: {"id":"resp_123","output":[{"content":[{"text":"the "},"type":"text"],"role":"assistant"}],"type":"response.delta"}

data: {"id":"resp_123","output":[{"content":[{"text":"realm "},"type":"text"],"role":"assistant"}],"type":"response.delta"}

data: [DONE]
```

#### JavaScript 流式处理示例

```javascript
const response = await fetch('http://localhost:8080/v1/responses', {
  method: 'POST',
  headers: {
    'Authorization': 'Bearer sk-gateway-key-abc123',
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    model: 'gpt-4.1',
    stream: true,
    input: [
      { role: 'user', content: 'Tell me a story' }
    ]
  })
});

const reader = response.body.getReader();
const decoder = new TextDecoder();

while (true) {
  const { done, value } = await reader.read();
  if (done) break;
  
  const chunk = decoder.decode(value);
  const lines = chunk.split('\n');
  
  for (const line of lines) {
    if (line.startsWith('data: ')) {
      const data = line.slice(6);
      if (data === '[DONE]') break;
      
      const parsed = JSON.parse(data);
      console.log(parsed.output?.[0]?.content?.[0]?.text || '');
    }
  }
}
```

#### Python 流式处理示例

```python
import requests

response = requests.post(
    'http://localhost:8080/v1/responses',
    headers={
        'Authorization': 'Bearer sk-gateway-key-abc123',
        'Content-Type': 'application/json'
    },
    json={
        'model': 'gpt-4.1',
        'stream': True,
        'input': [
            {'role': 'user', 'content': 'Count to 10'}
        ]
    },
    stream=True
)

for line in response.iter_lines():
    if line:
        line = line.decode('utf-8')
        if line.startswith('data: '):
            data = line[6:]
            if data == '[DONE]':
                break
            parsed = eval(data)  # 简化示例，生产环境用 json.loads
            text = parsed.get('output', [{}])[0].get('content', [{}])[0].get('text', '')
            print(text, end='', flush=True)
```

---

### 工具调用

#### 定义工具

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {
        "role": "user",
        "content": "What is the weather in Tokyo and Paris?"
      }
    ],
    "tools": [
      {
        "type": "function",
        "function": {
          "name": "get_weather",
          "description": "Get the current weather for a location",
          "parameters": {
            "type": "object",
            "properties": {
              "location": {
                "type": "string",
                "description": "The city name"
              },
              "unit": {
                "type": "string",
                "enum": ["celsius", "fahrenheit"],
                "description": "Temperature unit"
              }
            },
            "required": ["location"]
          }
        }
      }
    ]
  }'
```

#### 工具调用响应

```json
{
  "id": "resp_toolcall_123",
  "object": "response",
  "output": [
    {
      "role": "assistant",
      "tool_calls": [
        {
          "id": "call_abc123",
          "type": "function",
          "function": {
            "name": "get_weather",
            "arguments": "{\"location\":\"Tokyo\",\"unit\":\"celsius\"}"
          }
        },
        {
          "id": "call_def456",
          "type": "function",
          "function": {
            "name": "get_weather",
            "arguments": "{\"location\":\"Paris\",\"unit\":\"celsius\"}"
          }
        }
      ]
    }
  ]
}
```

#### 并行工具调用

默认情况下，模型可以并行调用多个工具。如需禁用，设置 `parallel_tool_calls: false`。

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [...],
    "tools": [...],
    "parallel_tool_calls": true
  }'
```

---

### 结构化输出

#### JSON Schema 模式

```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer sk-gateway-key-abc123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {
        "role": "user",
        "content": "Extract the name and age from: John is 25 years old"
      }
    ],
    "text_format": {
      "type": "json_schema",
      "json_schema": {
        "name": "person_info",
        "schema": {
          "type": "object",
          "properties": {
            "name": {
              "type": "string",
              "description": "Person'\''s name"
            },
            "age": {
              "type": "integer",
              "description": "Person'\''s age"
            }
          },
          "required": ["name", "age"],
          "additionalProperties": false
        }
      }
    }
  }'
```

#### 结构化输出响应

```json
{
  "id": "resp_structured_123",
  "output": [
    {
      "role": "assistant",
      "content": [
        {
          "type": "text",
          "text": "{\"name\":\"John\",\"age\":25}"
        }
      ]
    }
  ]
}
```

---

## 错误处理

### 错误响应格式

```json
{
  "error": {
    "code": "error_code",
    "message": "Detailed error message"
  }
}
```

### 常见错误码

| HTTP 状态码 | 错误码 | 说明 | 解决方案 |
|------------|--------|------|---------|
| 400 | `invalid_request` | 请求参数无效 | 检查请求体格式和必填字段 |
| 400 | `unsupported_protocol` | Provider 不支持 Responses API | 在 Provider 配置中启用 `supportsResponsesApi` |
| 401 | `unauthorized` | API Key 无效 | 检查 Gateway API Key |
| 403 | `provider_unavailable` | Provider 已禁用 | 在管理后台启用 Provider |
| 403 | `model_unavailable` | 模型不可用 | 检查 Channel 和 Model 状态 |
| 404 | `model_not_found` | 模型不存在 | 检查 modelAlias 是否正确 |
| 429 | `rate_limit_exceeded` | 超出速率限制 | 等待或升级配额 |
| 500 | `internal_error` | 网关内部错误 | 查看日志或联系管理员 |

### 错误处理示例

```javascript
try {
  const response = await fetch('/v1/responses', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer sk-key-123',
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      model: 'gpt-4.1',
      input: [{ role: 'user', content: 'Hello' }]
    })
  });

  if (!response.ok) {
    const error = await response.json();
    console.error('Error:', error.error.code, error.error.message);
    
    // 处理特定错误
    if (response.status === 429) {
      // 速率限制
      const resetTime = response.headers.get('x-ratelimit-reset');
      console.log('Retry after:', resetTime);
    }
  }
} catch (error) {
  console.error('Request failed:', error);
}
```

---

## 最佳实践

### 1. API Key 管理

- ✅ 使用环境变量存储 API Key
- ❌ 不要在代码中硬编码 API Key
- ✅ 为不同应用使用不同的 API Key
- ✅ 定期轮换 API Key

```bash
# .env 文件
GATEWAY_API_KEY=sk-gateway-key-abc123
OPENAI_API_KEY=sk-openai-key-xyz789
```

### 2. 流式 vs 非流式选择

**使用流式** (`stream: true`):
- 需要快速显示结果
- 生成长文本
- 聊天应用

**使用非流式** (`stream: false` 或不设置):
- 批量处理
- 需要完整响应
- 后台任务

### 3. 错误重试策略

```javascript
async function callWithRetry(requestData, maxRetries = 3) {
  for (let i = 0; i < maxRetries; i++) {
    try {
      const response = await fetch('/v1/responses', {
        method: 'POST',
        headers: {
          'Authorization': 'Bearer ' + API_KEY,
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(requestData)
      });
      
      if (response.ok) {
        return await response.json();
      }
      
      // 429 错误需要等待
      if (response.status === 429) {
        const resetTime = response.headers.get('x-ratelimit-reset');
        await new Promise(resolve => setTimeout(resolve, parseInt(resetTime)));
        continue;
      }
      
      // 5xx 错误可以重试
      if (response.status >= 500 && i < maxRetries - 1) {
        await new Promise(resolve => setTimeout(resolve, 1000 * (i + 1)));
        continue;
      }
      
      throw await response.json();
    } catch (error) {
      if (i === maxRetries - 1) throw error;
    }
  }
}
```

### 4. 性能优化

- **复用连接**: 使用 HTTP keep-alive
- **并发控制**: 限制并发请求数
- **缓存策略**: 对相同输入缓存结果

```javascript
// 使用 p-limit 控制并发
import pLimit from 'p-limit';
const limit = pLimit(10); // 最多 10 个并发请求

const promises = requests.map(req => 
  limit(() => fetch('/v1/responses', req))
);

const results = await Promise.all(promises);
```

### 5. 日志和监控

```javascript
// 添加请求 ID 用于追踪
const requestId = crypto.randomUUID();
const startTime = Date.now();

try {
  const response = await fetch('/v1/responses', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + API_KEY,
      'Content-Type': 'application/json',
      'X-Request-ID': requestId
    },
    body: JSON.stringify({
      model: 'gpt-4.1',
      input: [...]
    })
  });
  
  const duration = Date.now() - startTime;
  console.log(`[${requestId}] Duration: ${duration}ms`);
  
} catch (error) {
  console.error(`[${requestId}] Error:`, error);
}
```

### 6. 结构化输出验证

```javascript
function validateStructuredOutput(data, schema) {
  // 使用 ajv 或其他 JSON Schema 验证库
  const Ajv = require('ajv');
  const ajv = new Ajv();
  const validate = ajv.compile(schema);
  
  if (!validate(data)) {
    throw new Error('Validation failed:', validate.errors);
  }
  
  return data;
}
```

---

## 常见问题

### Q1: Responses API 和 Chat Completions API 有什么区别？

**A**: Responses API 是 OpenAI 新一代 API，提供更好的结构化输出支持和更一致的响应格式。主要区别:

- **请求参数**: Responses API 使用 `input` 而非 `messages`
- **响应格式**: Responses API 返回更结构化的响应对象
- **结构化输出**: Responses API 原生支持 JSON Schema 验证

### Q2: 为什么我的 Provider 不支持 Responses API？

**A**: 当前实现仅支持 `provider_type = "openai"` 的 Provider。如需使用其他 Provider:
- 使用 `/v1/chat/completions` (OpenAI 兼容)
- 使用 `/v1/messages` (Anthropic)

### Q3: 如何查看请求日志？

**A**: 日志存储在数据库的 `request_logs` 表中，包含:
- 请求体 (request_body)
- 响应体 (response_body)
- Token 数 (token_count)
- 延迟 (latency_ms)
- 协议类型 (protocol_type = "responses")

### Q4: 流式响应突然中断怎么办？

**A**: 可能的原因和解决方案:
1. **网络问题**: 检查网络连接稳定性
2. **超时**: 默认超时为 30 分钟，可在代码中调整
3. **Provider 限制**: 检查上游 Provider 的速率限制

### Q5: 如何限制并发流式连接数？

**A**: 可以在应用层添加 Semaphore 控制:

```java
// 在 UnifiedApiController 中添加
private final Semaphore streamSemaphore = new Semaphore(100);

private SseEmitter handleStreamRequest(...) {
    if (!streamSemaphore.tryAcquire()) {
        return ResponseEntity.status(503)
            .body(createErrorResponse("service_unavailable", "Too many concurrent streams"));
    }
    
    try {
        // 处理流式请求
    } finally {
        streamSemaphore.release();
    }
}
```

### Q6: 结构化输出验证失败怎么办？

**A**: 确保:
1. `text_format.json_schema.schema` 是有效的 JSON Schema
2. 模型支持该 schema (足够大的上下文窗口)
3. 提示词清晰明确地描述期望的格式

### Q7: 如何测试 Responses API？

**A**: 使用提供的测试用例:
```bash
# 运行单元测试
mvn test -Dtest=LlmProviderServiceResponsesTest

# 运行集成测试
mvn test -Dtest=UnifiedApiControllerResponsesTest
```

或使用 curl 手动测试:
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"gpt-4.1","input":[{"role":"user","content":"Test"}]}'
```

---

## 附录

### A. 完整的请求参数列表

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `model` | String | ✅ | - | 模型别名 |
| `input` | Array | ✅ | - | 对话消息 |
| `stream` | Boolean | ❌ | false | 是否流式 |
| `tools` | Array | ❌ | - | 工具列表 |
| `tool_choice` | String/Object | ❌ | auto | 工具选择策略 |
| `parallel_tool_calls` | Boolean | ❌ | true | 是否允许并行工具调用 |
| `text_format` | Object | ❌ | - | 结构化输出配置 |
| `temperature` | Number | ❌ | 1.0 | 采样温度 |
| `max_tokens` | Integer | ❌ | - | 最大 token 数 |
| `top_p` | Number | ❌ | 1.0 | Nucleus 采样 |
| `user` | String | ❌ | - | 用户标识 |

### B. 响应字段说明

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | String | 响应唯一标识 |
| `object` | String | 对象类型 (response) |
| `created` | Integer | 创建时间戳 |
| `model` | String | 使用的模型 |
| `output` | Array | 输出内容 |
| `usage` | Object | Token 使用统计 |

### C. 支持的模型

当前支持 Responses API 的模型 (需 Provider 支持):
- `gpt-4.1` (推荐)
- `gpt-4.1-mini`
- `gpt-4.1-vision`
- 其他 OpenAI Responses API 兼容模型

### D. 相关文档

- [系统架构文档](.docs/02-system-architecture.md)
- [实现验证报告](.docs/v1-responses-implementation-verification-report.md)
- [测试完成报告](.docs/v1-responses-test-completion-report.md)

---

**文档版本**: 1.0  
**更新日期**: 2026-02-10  
**维护者**: LLM Gateway Team
