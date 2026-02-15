# /v1/responses 接口实现方案

## 一、需求概述

添加 `/v1/responses` 端点，完整支持 OpenAI Responses API 的所有参数，直接转发到上游提供商的 Responses API。

## 二、现状分析

### 2.1 模块关系图

```
UnifiedApiController (统一API控制器)
├── /v1/chat/completions (OpenAI协议)
│   ├── 认证 → authenticate()
│   ├── 速率限制 → monitorService.checkRateLimit()
│   ├── 渠道选择 → channelService.getActiveChannelByModelAlias()
│   ├── 提供商验证 → providerService.getProvider()
│   ├── 流式处理 → handleStreamRequest() → llmProviderService.callLlmStream()
│   └── 非流式处理 → handleNonStreamRequest() → llmProviderService.callLlm()
│
├── /v1/messages (Anthropic协议)
│   └── (相同流程,使用anthropic协议)
│
└── [新增] /v1/responses (OpenAI Responses API)
    └── 需要实现

LlmProviderService (LLM提供商调用服务)
├── callLlm() - 非流式调用
├── callLlmStream() - 流式调用
├── callOpenAI() - 调用OpenAI /v1/chat/completions
├── callOpenAIStream() - OpenAI流式调用
├── callAnthropic() - 调用Anthropic /v1/messages
├── callAnthropicStream() - Anthropic流式调用
└── [新增] callOpenAIResponses() / callOpenAIResponsesStream()
```

### 2.2 关键类/函数列表

| 类 | 职责 | 关键方法 |
|---|---|---|
| `UnifiedApiController` | 统一API控制器 | `handleOpenAIChatCompletions()`, `handleAnthropicMessages()` |
| `LlmProviderService` | LLM提供商调用服务 | `callLlm()`, `callLlmStream()`, `callOpenAI()` |
| `Provider` (Entity) | 提供商实体 | `providerType`, `baseUrl`, `apiKeyEncrypted` |
| `RequestLog` (Entity) | 请求日志实体 | `protocolType`, `requestBody`, `responseBody` |

## 三、设计方案

### 3.1 API/接口定义

**新增端点:**
```
POST /v1/responses
Headers:
  Authorization: Bearer {api_key}
  Content-Type: application/json

Body (Responses API 格式):
{
  "model": "gpt-4.1",
  "input": [...],
  "instructions": "...",
  "tools": [...],
  "parallel_tool_calls": true,
  "stream": false,
  "temperature": 0.7,
  "max_output_tokens": 4096,
  "text_format": {...}
}
```

### 3.2 实现步骤

#### 步骤1: 扩展Provider实体
- 添加 `supportsResponsesApi` 字段标识提供商是否支持Responses API
- 更新数据库Schema

#### 步骤2: 实现LlmProviderService中的Responses API调用
- `callOpenAIResponses()` - 非流式调用 `/v1/responses`
- `callOpenAIResponsesStream()` - 流式调用 `/v1/responses`
- 更新 `callLlm()` 和 `callLlmStream()` 路由逻辑

#### 步骤3: 实现UnifiedApiController端点
- 新增 `handleOpenAIResponses()` 方法
- 复用现有认证、速率限制、渠道选择逻辑
- 支持流式和非流式响应

#### 步骤4: 更新Provider管理功能
- 修改CreateProviderRequest DTO
- 更新ProviderController支持配置responses能力
- 前端页面添加配置选项

### 3.3 核心代码结构

```java
// UnifiedApiController.java
@PostMapping("/v1/responses")
public Object handleOpenAIResponses(...)

// LlmProviderService.java
private LlmResponse callOpenAIResponses(Provider provider, JsonNode request)
private Flux<String> callOpenAIResponsesStream(Provider provider, JsonNode request)
```

## 四、数据库变更

### 4.1 DDL (SQLite)

```sql
ALTER TABLE providers ADD COLUMN supports_responses_api BOOLEAN DEFAULT FALSE;
```

### 4.2 Entity变更

```java
@Column(name = "supports_responses_api", nullable = false)
private Boolean supportsResponsesApi = false;
```

## 五、验收标准

### 5.1 后端接口验收

- [ ] `/v1/responses` 端点可正常接收请求
- [ ] 认证和速率限制正常工作
- [ ] 非流式请求正确转发到上游并返回响应
- [ ] 流式请求正确转发并返回SSE事件
- [ ] 请求日志正确记录 (protocol_type="responses")
- [ ] Provider不支持Responses API时返回明确错误
- [ ] 错误处理机制完善

### 5.2 前端功能验收

- [ ] Provider创建/编辑页面可配置supportsResponsesApi
- [ ] Channel配置可选择Responses API类型
- [ ] 请求日志可识别responses协议类型

## 六、测试方案

### 6.1 单元测试
- `LlmProviderService` 的 Responses API 调用方法测试
- `UnifiedApiController` 端点路由测试

### 6.2 集成测试
- 使用TestContainers进行完整流程测试
- 模拟OpenAI Responses API响应

### 6.3 手动测试
- 使用curl/Postman测试 `/v1/responses` 端点
- 验证流式和非流式响应

## 七、风险和注意事项

1. **上游兼容性**: 需确保上游提供商支持 `/v1/responses` 端点
2. **协议演进**: Responses API规范可能仍在演进
3. **向后兼容**: 现有 `/v1/chat/completions` 不受影响
