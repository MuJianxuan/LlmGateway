# API文档

## 概述

LLM Gateway提供统一的API接口，支持OpenAI和Anthropic两种协议。

## 认证

所有API请求都需要在Header中提供API密钥：

```
Authorization: Bearer lgw_your_api_key_here
```

## 统一API端点

### 1. OpenAI Chat Completions协议

**端点**: `POST /v1/chat/completions`

**请求示例**:
```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer lgw_your_api_key" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [
      {"role": "system", "content": "You are a helpful assistant."},
      {"role": "user", "content": "Hello!"}
    ],
    "temperature": 0.7,
    "max_tokens": 100
  }'
```

**响应格式**:
```json
{
  "id": "chatcmpl-123",
  "object": "chat.completion",
  "created": 1677652288,
  "model": "gpt-4",
  "choices": [{
    "index": 0,
    "message": {
      "role": "assistant",
      "content": "Hello! How can I help you today?"
    },
    "finish_reason": "stop"
  }],
  "usage": {
    "prompt_tokens": 9,
    "completion_tokens": 12,
    "total_tokens": 21
  }
}
```

### 2. Anthropic Messages协议

**端点**: `POST /v1/messages`

**请求示例**:
```bash
curl -X POST http://localhost:8080/v1/messages \
  -H "Authorization: Bearer lgw_your_api_key" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "claude-3-5-sonnet",
    "max_tokens": 1024,
    "messages": [
      {"role": "user", "content": "Hello!"}
    ]
  }'
```

**响应格式**:
```json
{
  "id": "msg_123",
  "type": "message",
  "role": "assistant",
  "content": [
    {"type": "text", "text": "Hello! How can I help you?"}
  ],
  "model": "claude-3-5-sonnet",
  "stop_reason": "end_turn",
  "usage": {
    "input_tokens": 10,
    "output_tokens": 20
  }
}
```

### 3. 模型列表

**端点**: `GET /v1/models`

**请求示例**:
```bash
curl -X GET http://localhost:8080/v1/models \
  -H "Authorization: Bearer lgw_your_api_key"
```

**响应格式**:
```json
{
  "object": "list",
  "data": [
    {
      "id": "gpt-4",
      "object": "model",
      "created": 1677610602,
      "owned_by": "openai"
    },
    {
      "id": "claude-3-5-sonnet",
      "object": "model",
      "created": 1677610602,
      "owned_by": "anthropic"
    }
  ]
}
```

## 管理API端点

### 提供商管理

#### 创建提供商
```bash
POST /admin/api/providers
Content-Type: application/json

{
  "name": "openai",
  "providerType": "openai",
  "apiKey": "sk-your-key",
  "baseUrl": "https://api.openai.com"
}
```

#### 测试连接
```bash
POST /admin/api/providers/{id}/test
```

### 渠道管理

#### 创建渠道
```bash
POST /admin/api/channels
Content-Type: application/json

{
  "name": "gpt4-channel",
  "providerId": 1,
  "modelAlias": "gpt-4",
  "modelName": "gpt-4",
  "weight": 100,
  "timeoutMs": 30000,
  "rateLimitRpm": 500
}
```

#### 获取所有渠道
```bash
GET /admin/api/channels
```

#### 更新渠道
```bash
PUT /admin/api/channels/{id}
Content-Type: application/json
```

#### 启用/禁用渠道
```bash
PATCH /admin/api/channels/{id}/toggle?enabled=true
```

#### 删除渠道
```bash
DELETE /admin/api/channels/{id}
```

### API密钥管理

#### 生成密钥
```bash
POST /admin/api/keys
Content-Type: application/json

{
  "name": "my-app",
  "rateLimitRpm": 1000,
  "rateLimitRpd": 10000
}
```

**响应**:
```json
{
  "id": 1,
  "keyPrefix": "lgw_abc123...",
  "fullKey": "lgw_abc123def456ghi789jkl012mno345",  // 仅显示一次
  "name": "my-app",
  "enabled": true,
  "rateLimitRpm": 1000,
  "rateLimitRpd": 10000,
  "createdAt": "2025-01-17T10:00:00"
}
```

#### 获取所有密钥
```bash
GET /admin/api/keys
```

#### 启用/禁用密钥
```bash
PATCH /admin/api/keys/{id}/toggle?enabled=true
```

### 统计数据

#### 获取统计摘要
```bash
GET /admin/api/statistics/summary
```

**响应**:
```json
{
  "totalRequests": 1523,
  "yesterdayRequests": 1234,
  "requestChangePercent": 23.4,
  "successRate": 98.5,
  "yesterdaySuccessRate": 97.2,
  "successRateChangePercent": 1.3,
  "p99Latency": 850,
  "yesterdayP99Latency": 900,
  "latencyChangePercent": -5.6,
  "estimatedCost": 15.23,
  "yesterdayCost": 12.45,
  "costChangePercent": 22.3
}
```

### 请求日志

#### 查询日志
```bash
GET /admin/api/logs?page=0&size=50&startTime=2025-01-01T00:00:00&endTime=2025-01-17T23:59:59
```

**响应**:
```json
{
  "content": [
    {
      "id": 1,
      "apiKeyId": 1,
      "channelId": 1,
      "protocolType": "openai",
      "statusCode": 200,
      "latencyMs": 1234,
      "tokenCount": 150,
      "createdAt": "2025-01-17T10:30:00"
    }
  ],
  "totalElements": 1523,
  "totalPages": 31,
  "size": 50,
  "number": 0
}
```

## 错误响应

### OpenAI格式错误
```json
{
  "error": {
    "code": "invalid_request",
    "message": "Model is required",
    "param": null,
    "type": "invalid_request_error"
  }
}
```

### Anthropic格式错误
```json
{
  "type": "invalid_request_error",
  "error": {
    "type": "invalid_request_error",
    "message": "Model is required"
  }
}
```

### 速率限制错误
```http
HTTP/1.1 429 Too Many Requests
x-ratelimit-reset: 1705489600

{
  "error": {
    "code": "rate_limit_exceeded",
    "message": "Rate limit exceeded"
  }
}
```

## 状态码

- `200` - 成功
- `400` - 请求参数错误
- `401` - 认证失败
- `404` - 资源未找到
- `429` - 速率限制
- `500` - 服务器内部错误
- `503` - 服务不可用

## 速率限制

每个API密钥有以下限制：
- **RPM**: 每分钟请求数（默认1000）
- **RPD**: 每天请求数（默认10000）

超出限制返回429状态码和`x-ratelimit-reset`响应头。

## 流式响应

流式响应使用Server-Sent Events (SSE)协议：

```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer lgw_your_api_key" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Hello!"}],
    "stream": true
  }'
```

响应格式：
```
data: {"id":"chatcmpl-123","choices":[{"delta":{"content":"Hello"}}]}

data: {"id":"chatcmpl-123","choices":[{"delta":{"content":"!"}}]}

data: [DONE]
```
