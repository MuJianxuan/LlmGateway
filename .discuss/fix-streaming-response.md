# 流式响应支持修复方案

## 问题描述

### 错误现象
当客户端请求流式响应（`stream: true`）时，服务器返回500错误：
```
Unrecognized token 'data': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')
```

### 根本原因
1. 当前实现仅支持非流式响应
2. 流式请求时，上游API返回SSE（Server-Sent Events）格式的响应
3. 控制器尝试将SSE响应作为JSON解析，导致解析失败

### SSE格式示例
```
data: {"id":"chat-123","object":"chat.completion.chunk",...}

data: {"id":"chat-124","object":"chat.completion.chunk",...}

data: [DONE]
```

## 解决方案

### 技术方案
实现完整的流式响应支持，使用Spring的`SseEmitter`和Reactor的`Flux`。

### 实施步骤

#### 1. 增强LlmProviderService（✅ 已完成）

**文件**: `src/main/java/org/ai/llmGateway/service/LlmProviderService.java`

**新增内容**:
- 添加`WebClient.Builder`依赖
- 新增`callLlmStream()`方法，返回`Flux<String>`
- 新增`callOpenAIStream()`方法，处理OpenAI流式响应
- 新增`callAnthropicStream()`方法，处理Anthropic流式响应

**关键代码**:
```java
public Flux<String> callLlmStream(Channel channel, Provider provider, JsonNode request, String targetProtocol) {
    // 根据提供商类型调用相应的流式方法
    if ("openai".equalsIgnoreCase(provider.getProviderType())) {
        return callOpenAIStream(provider, request);
    } else if ("anthropic".equalsIgnoreCase(provider.getProviderType())) {
        return callAnthropicStream(provider, request);
    }
}
```

#### 2. 改造UnifiedApiController（✅ 已完成）

**文件**: `src/main/java/org/ai/llmGateway/controller/UnifiedApiController.java`

**修改内容**:
- 修改返回类型：`ResponseEntity<?>` → `Object`
- 在处理方法中检测`stream`参数
- 新增`handleStreamRequest()`方法处理流式请求
- 新增`handleNonStreamRequest()`方法处理非流式请求
- 新增`createStreamError()`方法创建流式错误响应

**处理流程**:
```java
boolean isStream = requestBody.has("stream") && requestBody.get("stream").asBoolean();

if (isStream) {
    return handleStreamRequest(channel, provider, requestBody, apiKey, requestId, protocol);
} else {
    return handleNonStreamRequest(channel, provider, requestBody, apiKey, requestId, protocol, startTime);
}
```

#### 3. 流式响应处理（✅ 已完成）

**使用SseEmitter**:
```java
private SseEmitter handleStreamRequest(...) {
    SseEmitter emitter = new SseEmitter(30 * 60 * 1000L); // 30分钟超时
    
    Flux<String> stream = llmProviderService.callLlmStream(...);
    
    stream.subscribe(
        chunk -> {
            // 分割SSE事件并发送
            String[] events = chunk.split("(?=data: )");
            for (String event : events) {
                emitter.send(SseEmitter.event().data(event.trim()).build());
            }
        },
        error -> { /* 错误处理 */ },
        () -> { /* 完成 */ }
    );
    
    return emitter;
}
```

## 技术细节

### 依赖配置
确保已配置WebClient Bean：
```java
@Configuration
public class WebClientConfig {
    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs()
                    .maxInMemorySize(10 * 1024 * 1024)); // 10MB
    }
}
```

### SSE协议支持
- OpenAI和Anthropic都使用SSE协议
- 每个事件以`data: `开头，以`\n\n`结尾
- 流结束标志：`data: [DONE]\n\n`

### 错误处理
- 流式错误通过SSE事件发送
- 保持OpenAI和Anthropic的错误格式差异

## 测试建议

### 1. 流式请求测试
```bash
curl -N http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -d '{
    "model": "gpt-4o",
    "messages": [{"role": "user", "content": "Hello"}],
    "stream": true
  }'
```

### 2. 非流式请求测试
```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -d '{
    "model": "gpt-4o",
    "messages": [{"role": "user", "content": "Hello"}],
    "stream": false
  }'
```

### 3. 错误场景测试
- 无效的API密钥
- 不存在的模型
- 速率限制

## 兼容性

### OpenAI协议
- ✅ 流式响应
- ✅ 非流式响应
- ✅ 工具调用（tools）

### Anthropic协议
- ✅ 流式响应
- ✅ 非流式响应

## 性能考虑

1. **内存管理**: WebClient配置了10MB缓冲区
2. **超时设置**: SseEmitter设置为30分钟超时
3. **背压处理**: Flux自动处理背压
4. **连接复用**: WebClient使用连接池

## 后续优化建议

1. **日志记录**: 为流式请求添加更详细的日志
2. **监控指标**: 收集流式响应的耗时和token统计
3. **负载测试**: 在高并发下测试流式性能
4. **WebSocket支持**: 考虑支持WebSocket协议作为替代

## 相关文件

- `src/main/java/org/ai/llmGateway/service/LlmProviderService.java`
- `src/main/java/org/ai/llmGateway/controller/UnifiedApiController.java`
- `src/main/java/org/ai/llmGateway/config/WebClientConfig.java`
