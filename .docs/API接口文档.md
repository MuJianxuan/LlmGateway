# LLM Gateway API 接口文档

**版本**: v1.0  
**基础URL**: `http://localhost:8080`  
**更新时间**: 2025-01-16

---

## 📋 目录

- [概述](#概述)
- [认证方式](#认证方式)
- [通用响应格式](#通用响应格式)
- [管理接口](#管理接口)
  - [提供商管理](#提供商管理)
  - [渠道管理](#渠道管理)
  - [API密钥管理](#api密钥管理)
  - [请求日志](#请求日志)
  - [统计数据](#统计数据)
- [LLM API接口](#llm-api接口)
  - [OpenAI协议](#openai协议)
  - [Anthropic协议](#anthropic协议)
  - [模型列表](#模型列表)
- [错误码说明](#错误码说明)

---

## 概述

LLM Gateway 提供 RESTful API，支持 OpenAI 和 Anthropic 两种协议的统一接入。接口分为两类：

1. **管理接口** (`/admin/api/*`): 用于提供商、渠道、API密钥的管理
2. **LLM API接口** (`/v1/*`): 用于实际的LLM调用，兼容OpenAI和Anthropic协议

### 技术栈
- Java 21 + Spring Boot 3.5.8
- 数据库: SQLite
- 请求格式: JSON
- 响应格式: JSON

---

## 认证方式

### 管理接口认证
当前版本管理接口**无需认证**（后续将添加管理后台认证）。

### LLM API接口认证
所有 LLM API 请求需要在请求头中包含 API Key：

```
Authorization: Bearer sk-xxxxx
```

API Key 格式：以 `sk-` 开头，后跟随机字符串。

---

## 通用响应格式

### 成功响应

```json
{
  "data": { ... }
}
```

或直接返回数据对象。

### 错误响应

**OpenAI 格式错误响应**:
```json
{
  "error": {
    "code": "error_code",
    "message": "错误描述信息"
  }
}
```

**Anthropic 格式错误响应**:
```json
{
  "type": "error_type",
  "message": "错误描述信息"
}
```

### HTTP状态码

| 状态码 | 说明 |
|--------|------|
| 200 | 请求成功 |
| 201 | 创建成功 |
| 204 | 删除成功（无返回内容） |
| 400 | 请求参数错误 |
| 401 | 未授权（API Key无效） |
| 404 | 资源不存在 |
| 429 | 速率限制超出 |
| 500 | 服务器内部错误 |

---

## 管理接口

### 基础路径
```
/admin/api
```

---

## 提供商管理

### 1. 获取所有提供商

**接口**: `GET /admin/api/providers`

**请求参数**: 无

**响应示例**:
```json
[
  {
    "id": 1,
    "name": "OpenAI官方",
    "providerType": "openai",
    "baseUrl": "https://api.openai.com/v1",
    "enabled": true,
    "createdAt": "2025-01-16T10:00:00",
    "updatedAt": "2025-01-16T10:00:00"
  }
]
```

---

### 2. 获取单个提供商

**接口**: `GET /admin/api/providers/{id}`

**路径参数**:
- `id`: 提供商ID（Long）

**响应示例**:
```json
{
  "id": 1,
  "name": "OpenAI官方",
  "providerType": "openai",
  "baseUrl": "https://api.openai.com/v1",
  "enabled": true,
  "createdAt": "2025-01-16T10:00:00",
  "updatedAt": "2025-01-16T10:00:00"
}
```

---

### 3. 创建提供商

**接口**: `POST /admin/api/providers`

**请求体**:
```json
{
  "name": "OpenAI官方",
  "providerType": "openai",
  "apiKey": "sk-xxxxx",
  "baseUrl": "https://api.openai.com/v1"
}
```

**字段说明**:
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | String | 是 | 提供商名称 |
| providerType | String | 是 | 提供商类型：`openai` 或 `anthropic` |
| apiKey | String | 是 | API密钥（将被加密存储） |
| baseUrl | String | 是 | API基础URL |

**响应**: 返回创建的提供商对象（状态码：201）

---

### 4. 测试提供商连接

**接口**: `POST /admin/api/providers/{id}/test`

**路径参数**:
- `id`: 提供商ID（Long）

**响应示例**:
```json
{
  "success": true,
  "message": "连接成功",
  "latencyMs": 150
}
```

---

### 5. 删除提供商

**接口**: `DELETE /admin/api/providers/{id}`

**路径参数**:
- `id`: 提供商ID（Long）

**响应**: 204 No Content

---

### 6. 切换提供商状态

**接口**: `PATCH /admin/api/providers/{id}/toggle`

**路径参数**:
- `id`: 提供商ID（Long）

**查询参数**:
- `enabled`: Boolean（true/false）

**响应**: 返回更新后的提供商对象

---

## 渠道管理

### 1. 获取所有渠道

**接口**: `GET /admin/api/channels`

**响应示例**:
```json
[
  {
    "id": 1,
    "name": "GPT-4主渠道",
    "providerId": 1,
    "providerName": "OpenAI官方",
    "modelAlias": "gpt-4",
    "modelName": "gpt-4-turbo-preview",
    "weight": 10,
    "timeoutMs": 30000,
    "maxRetries": 2,
    "rateLimitRpm": 100,
    "enabled": true,
    "healthStatus": "healthy",
    "createdAt": "2025-01-16T10:00:00",
    "updatedAt": "2025-01-16T10:00:00",
    "requestCount": 1000,
    "successCount": 980,
    "successRate": 0.98,
    "averageLatency": 150.5
  }
]
```

**字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| healthStatus | String | 健康状态：`healthy`, `unhealthy`, `unknown` |
| requestCount | Long | 请求总数（可选） |
| successCount | Long | 成功数（可选） |
| successRate | Double | 成功率（可选） |
| averageLatency | Double | 平均延迟ms（可选） |

---

### 2. 获取单个渠道

**接口**: `GET /admin/api/channels/{id}`

**路径参数**:
- `id`: 渠道ID（Long）

**响应**: 返回渠道对象

---

### 3. 创建渠道

**接口**: `POST /admin/api/channels`

**请求体**:
```json
{
  "name": "GPT-4主渠道",
  "providerId": 1,
  "modelName": "gpt-4-turbo-preview",
  "modelAlias": "gpt-4",
  "weight": 10,
  "timeoutMs": 30000,
  "maxRetries": 2,
  "rateLimitRpm": 100
}
```

**字段说明**:
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | String | 是 | 渠道名称 |
| providerId | Long | 是 | 关联的提供商ID |
| modelName | String | 是 | 实际模型名称 |
| modelAlias | String | 是 | 模型别名（客户端使用此别名调用） |
| weight | Integer | 是 | 权重（负载均衡） |
| timeoutMs | Integer | 否 | 超时时间（毫秒） |
| maxRetries | Integer | 否 | 最大重试次数 |
| rateLimitRpm | Integer | 否 | 每分钟请求限制 |

**响应**: 返回创建的渠道对象（状态码：201）

---

### 4. 更新渠道

**接口**: `PUT /admin/api/channels/{id}`

**路径参数**:
- `id`: 渠道ID（Long）

**请求体**: 同创建渠道

**响应**: 返回更新后的渠道对象

---

### 5. 切换渠道状态

**接口**: `PATCH /admin/api/channels/{id}/toggle`

**路径参数**:
- `id`: 渠道ID（Long）

**查询参数**:
- `enabled`: Boolean（true/false）

**响应**: 返回更新后的渠道对象

---

### 6. 删除渠道

**接口**: `DELETE /admin/api/channels/{id}`

**路径参数**:
- `id`: 渠道ID（Long）

**响应**: 204 No Content

---

## API密钥管理

### 1. 获取所有API密钥

**接口**: `GET /admin/api/keys`

**响应示例**:
```json
[
  {
    "id": 1,
    "keyPrefix": "sk-abc123",
    "name": "测试密钥",
    "enabled": true,
    "rateLimitRpm": 100,
    "rateLimitRpd": 10000,
    "createdAt": "2025-01-16T10:00:00",
    "updatedAt": "2025-01-16T10:00:00",
    "todayRequestCount": 50,
    "todayTokenCount": 10000,
    "lastUsedAt": "2025-01-16T15:30:00"
  }
]
```

**字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| keyPrefix | String | 密钥前8位（用于识别） |
| fullKey | String | 完整密钥（仅创建时返回） |

---

### 2. 获取单个API密钥

**接口**: `GET /admin/api/keys/{id}`

**路径参数**:
- `id`: 密钥ID（Long）

**响应**: 返回密钥对象（包含统计数据）

---

### 3. 创建API密钥

**接口**: `POST /admin/api/keys`

**请求体**:
```json
{
  "name": "测试密钥",
  "rateLimitRpm": 100,
  "rateLimitRpd": 10000
}
```

**字段说明**:
| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | String | 是 | 密钥名称 |
| rateLimitRpm | Integer | 否 | 每分钟请求限制 |
| rateLimitRpd | Integer | 否 | 每日请求限制 |

**响应示例**（状态码：201）:
```json
{
  "id": 1,
  "keyPrefix": "sk-abc123",
  "fullKey": "sk-abc123def456...",
  "name": "测试密钥",
  "enabled": true,
  "rateLimitRpm": 100,
  "rateLimitRpd": 10000,
  "createdAt": "2025-01-16T10:00:00",
  "updatedAt": "2025-01-16T10:00:00"
}
```

> ⚠️ **注意**: `fullKey` 仅在创建时返回一次，请妥善保存。

---

### 4. 切换API密钥状态

**接口**: `PATCH /admin/api/keys/{id}/toggle`

**路径参数**:
- `id`: 密钥ID（Long）

**查询参数**:
- `enabled`: Boolean（true/false）

**响应**: 返回更新后的密钥对象

---

### 5. 删除API密钥

**接口**: `DELETE /admin/api/keys/{id}`

**路径参数**:
- `id`: 密钥ID（Long）

**响应**: 204 No Content

---

## 请求日志

### 1. 获取日志列表

**接口**: `GET /admin/api/logs`

**查询参数**:
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| startTime | String | 否 | 开始时间（ISO格式：`2025-01-16T00:00:00`） |
| endTime | String | 否 | 结束时间（ISO格式） |
| statusCode | Integer | 否 | HTTP状态码过滤 |
| protocolType | String | 否 | 协议类型：`openai`, `anthropic` |
| channelId | Long | 否 | 渠道ID |
| apiKeyId | Long | 否 | API密钥ID |
| page | Integer | 否 | 页码，默认0 |
| size | Integer | 否 | 每页大小，默认50 |

**响应示例**:
```json
{
  "content": [
    {
      "id": 1,
      "apiKeyId": 1,
      "channelId": 1,
      "protocolType": "openai",
      "statusCode": 200,
      "latencyMs": 150,
      "tokenCount": 100,
      "errorMessage": null,
      "createdAt": "2025-01-16T15:30:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 50
  },
  "totalPages": 10,
  "totalElements": 500,
  "last": false,
  "first": true
}
```

---

### 2. 获取日志详情

**接口**: `GET /admin/api/logs/{id}`

**路径参数**:
- `id`: 日志ID（Long）

**响应示例**:
```json
{
  "id": 1,
  "apiKeyId": 1,
  "channelId": 1,
  "requestHash": "abc123...",
  "protocolType": "openai",
  "requestBody": "{...}",
  "statusCode": 200,
  "latencyMs": 150,
  "tokenCount": 100,
  "errorMessage": null,
  "createdAt": "2025-01-16T15:30:00"
}
```

---

## 统计数据

### 获取统计摘要

**接口**: `GET /admin/api/statistics/summary`

**响应示例**:
```json
{
  "totalRequests": 5000,
  "yesterdayRequests": 4500,
  "requestChangePercent": 11.11,
  "successRate": 98.5,
  "yesterdaySuccessRate": 97.0,
  "successRateChangePercent": 1.55,
  "p99Latency": 300,
  "yesterdayP99Latency": 320,
  "latencyChangePercent": -6.25,
  "estimatedCost": 50.5,
  "yesterdayCost": 48.0,
  "costChangePercent": 5.21
}
```

**字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| totalRequests | Long | 今日总请求数 |
| yesterdayRequests | Long | 昨日总请求数 |
| requestChangePercent | Double | 请求环比变化（%） |
| successRate | Double | 今日成功率（%） |
| yesterdaySuccessRate | Double | 昨日成功率（%） |
| successRateChangePercent | Double | 成功率环比变化（%） |
| p99Latency | Long | 今日P99延迟（毫秒） |
| yesterdayP99Latency | Long | 昨日P99延迟（毫秒） |
| latencyChangePercent | Double | 延迟环比变化（%） |
| estimatedCost | Double | 今日预估成本（美元） |
| yesterdayCost | Double | 昨日成本（美元） |
| costChangePercent | Double | 成本环比变化（%） |

---

## LLM API接口

### 基础路径
```
/v1
```

所有LLM API请求需要在请求头中包含API Key：
```
Authorization: Bearer sk-xxxxx
```

---

## OpenAI协议

### 聊天补全

**接口**: `POST /v1/chat/completions`

**请求头**:
```
Authorization: Bearer sk-xxxxx
Content-Type: application/json
```

**请求体**（标准OpenAI格式）:
```json
{
  "model": "gpt-4",
  "messages": [
    {
      "role": "system",
      "content": "You are a helpful assistant."
    },
    {
      "role": "user",
      "content": "Hello!"
    }
  ],
  "temperature": 0.7,
  "max_tokens": 1000
}
```

**响应示例**（标准OpenAI格式）:
```json
{
  "id": "chatcmpl-123",
  "object": "chat.completion",
  "created": 1677652288,
  "model": "gpt-4",
  "choices": [
    {
      "index": 0,
      "message": {
        "role": "assistant",
        "content": "Hello! How can I help you today?"
      },
      "finish_reason": "stop"
    }
  ],
  "usage": {
    "prompt_tokens": 10,
    "completion_tokens": 9,
    "total_tokens": 19
  }
}
```

**错误响应示例**:
```json
{
  "error": {
    "code": "rate_limit_exceeded",
    "message": "Rate limit exceeded"
  }
}
```

---

## Anthropic协议

### 消息接口

**接口**: `POST /v1/messages`

**请求头**:
```
Authorization: Bearer sk-xxxxx
Content-Type: application/json
```

**请求体**（标准Anthropic格式）:
```json
{
  "model": "claude-3-opus-20240229",
  "messages": [
    {
      "role": "user",
      "content": "Hello!"
    }
  ],
  "max_tokens": 1000
}
```

**响应示例**（标准Anthropic格式）:
```json
{
  "id": "msg_123",
  "type": "message",
  "role": "assistant",
  "content": [
    {
      "type": "text",
      "text": "Hello! How can I help you today?"
    }
  ],
  "model": "claude-3-opus-20240229",
  "stop_reason": "end_turn",
  "usage": {
    "input_tokens": 10,
    "output_tokens": 9
  }
}
```

**错误响应示例**:
```json
{
  "type": "rate_limit_error",
  "message": "Rate limit exceeded"
}
```

---

## 模型列表

### 获取可用模型

**接口**: `GET /v1/models`

**请求头**:
```
Authorization: Bearer sk-xxxxx
```

**响应示例**（OpenAI标准格式）:
```json
{
  "object": "list",
  "data": [
    {
      "id": "gpt-4",
      "object": "model",
      "created": 1677652288,
      "owned_by": "provider-1"
    },
    {
      "id": "gpt-3.5-turbo",
      "object": "model",
      "created": 1677652288,
      "ownedBy": "provider-1"
    },
    {
      "id": "claude-3-opus",
      "object": "model",
      "created": 1677652288,
      "ownedBy": "provider-2"
    }
  ]
}
```

> 📝 **说明**: 返回的模型列表是从所有健康且启用的渠道中提取的模型别名。

---

## 错误码说明

### OpenAI格式错误码

| 错误码 | HTTP状态码 | 说明 |
|--------|-----------|------|
| `invalid_request` | 400 | 请求参数错误或模型不存在 |
| `rate_limit_exceeded` | 429 | 超出速率限制 |
| `api_error` | 500 | LLM提供商API错误 |
| `internal_error` | 500 | 网关内部错误 |

### Anthropic格式错误码

| 错误类型 | HTTP状态码 | 说明 |
|---------|-----------|------|
| `invalid_request_error` | 400 | 请求参数错误或模型不存在 |
| `rate_limit_error` | 429 | 超出速率限制 |
| `api_error` | 500 | LLM提供商API错误 |
| `internal_error` | 500 | 网关内部错误 |

### 速率限制响应头

当触发速率限制时，响应会包含以下头：
```
x-ratelimit-reset: 1677652288
```

表示速率限制重置的时间戳（Unix秒）。

---

## 附录

### 数据验证规则

所有创建/更新接口都遵循以下验证规则：

- **字符串字段**: 不能为空或纯空格
- **ID字段**: 必须为正整数
- **权重**: 必须大于0
- **限制值**: RPM/RPD必须大于0

### 时间格式

所有时间字段使用 **ISO 8601** 格式：
```
2025-01-16T15:30:00
```

### 分页说明

- 页码从 **0** 开始
- 默认每页 **50** 条记录
- 可通过 `page` 和 `size` 参数调整

---

## 更新日志

### v1.0 (2025-01-16)
- 初始版本
- 支持提供商、渠道、API密钥管理
- 支持OpenAI和Anthropic协议
- 支持日志查询和统计数据
