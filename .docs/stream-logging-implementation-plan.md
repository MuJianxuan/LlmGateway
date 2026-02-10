# 流式请求日志记录功能实现方案

## 一、需求概述

当前系统仅对非流式请求记录日志，流式请求未记录任何日志信息。本需求旨在为流式请求添加完整日志记录，包括请求参数、响应完整信息和token统计。

## 二、现状分析

### 2.1 现有日志记录机制

**非流式请求日志记录**（已实现）：
- 位置：`UnifiedApiController.handleNonStreamRequest()` (L163-199)
- 记录内容：
  - 请求参数（requestBody）
  - 响应体（responseBody）
  - 状态码（statusCode）
  - 延迟（latencyMs）
  - Token数（tokenCount）
- 存储方式：通过 `MonitorService.logRequest()` 异步保存到 `request_logs` 表

**流式请求日志记录**（未实现）：
- 位置：`UnifiedApiController.handleStreamRequest()` (L109-152)
- 当前行为：直接转发流式数据，无任何日志记录

### 2.2 技术挑战

1. **响应分散性**：流式响应以多个SSE事件块形式到达，需要聚合
2. **Token统计**：需从流式响应的usage信息中提取token数
3. **内存管理**：需缓存完整响应体，避免内存溢出
4. **协议兼容**：支持OpenAI和Anthropic两种SSE格式

## 三、设计方案

### 3.1 方案选择

**采用方案一：完整响应体缓存**

理由：
- ✅ 完整记录请求和响应用于审计、问题排查
- ✅ 支持token统计，便于计费和成本分析
- ✅ 与非流式请求日志结构一致
- ✅ 流式响应通常不会太大，内存开销可接受

### 3.2 架构设计

```
流式请求处理流程：
┌─────────────────────────────────────────────────────────────┐
│ 1. 客户端请求 (stream=true)                                 │
└──────────────────┬──────────────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────────────┐
│ 2. UnifiedApiController.handleStreamRequest()               │
│    - 创建初始日志记录（请求参数）                            │
│    - 创建 StreamLogCollector 收集器                         │
└──────────────────┬──────────────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────────────┐
│ 3. LlmProviderService.callLlmStream()                       │
│    - 调用上游API（OpenAI/Anthropic）                        │
│    - 返回 Flux<String> SSE事件流                            │
└──────────────────┬──────────────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────────────┐
│ 4. StreamLogCollector 订阅流                                 │
│    - onNext: 收集响应块 + 转发客户端                         │
│    - onError: 记录错误日志                                   │
│    - onComplete: 聚合响应 + 提取token + 保存日志            │
└──────────────────┬──────────────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────────────┐
│ 5. MonitorService.logRequest()                              │
│    - 异步保存到 request_logs 表                              │
└─────────────────────────────────────────────────────────────┘
```

### 3.3 核心组件设计

#### 3.3.1 StreamLogCollector（新增）

职责：收集流式响应数据并提取统计信息

核心方法：
- `appendChunk(String chunk)`: 追加响应块
- `getFullResponse()`: 获取聚合的完整响应
- `extractTokenCount()`: 从响应中提取token数
- `extractStatusCode()`: 从响应中提取状态码

关键逻辑：
```java
// OpenAI流式响应格式
data: {"choices":[{"delta":{"content":"Hello"}}]}\n\n
data: {"choices":[{"delta":{"content":" World"}}], "usage":{"total_tokens":10}}\n\n
data: [DONE]\n\n

// Anthropic流式响应格式
data: {"type":"content_block_delta","delta":{"text":"Hello"}}\n\n
data: {"type":"message_delta","usage":{"output_tokens":10}}\n\n
```

#### 3.3.2 RequestLog扩展（修改）

新增字段：
```java
@Column(name = "is_streaming", nullable = false)
private Boolean isStreaming = false;
```

#### 3.3.3 UnifiedApiController修改（修改）

修改 `handleStreamRequest()` 方法：
- 创建初始日志记录
- 集成StreamLogCollector
- 在流生命周期各阶段更新日志

## 四、数据库变更

### 4.1 DDL脚本

```sql
-- 添加is_streaming字段
ALTER TABLE request_logs 
ADD COLUMN is_streaming BOOLEAN NOT NULL DEFAULT FALSE;

-- 添加索引（可选，用于查询优化）
CREATE INDEX idx_is_streaming ON request_logs(is_streaming);
```

### 4.2 数据迁移

无需数据迁移，现有记录默认 `is_streaming = FALSE`

## 五、实现步骤

### 步骤1：扩展RequestLog实体
- 添加 `isStreaming` 字段
- 更新Lombok注解

### 步骤2：创建StreamLogCollector类
- 实现响应块收集逻辑
- 实现token提取逻辑（支持OpenAI和Anthropic格式）
- 实现状态码提取逻辑

### 步骤3：修改handleStreamRequest方法
- 创建初始日志对象
- 集成StreamLogCollector
- 在onComplete/onError回调中更新并保存日志

### 步骤4：数据库迁移
- 执行DDL脚本
- 验证字段添加成功

### 步骤5：单元测试
- 测试OpenAI流式请求日志记录
- 测试Anthropic流式请求日志记录
- 测试错误场景的日志记录
- 测试大响应的内存处理

## 六、验收标准

### 6.1 功能验收

| 验收项 | 验收标准 | 验证方法 |
|--------|----------|----------|
| 流式请求日志记录 | 流式请求后，request_logs表有对应记录 | 查询数据库，验证is_streaming=TRUE |
| 请求参数记录 | requestBody字段包含完整请求参数 | 查看日志的request_body字段 |
| 响应体记录 | responseBody字段包含聚合的完整响应 | 查看日志的response_body字段 |
| Token统计 | tokenCount字段正确记录token数 | 与响应中的usage字段对比验证 |
| 状态码记录 | statusCode字段正确记录HTTP状态码 | 成功请求为200，失败请求为对应错误码 |
| 错误处理 | 请求失败时，errorMessage记录错误信息 | 模拟上游API失败，查看日志 |
| 性能影响 | 流式响应延迟增加不超过100ms | 对比修改前后的响应时间 |

### 6.2 测试用例

**测试用例1：OpenAI流式请求**
```bash
# 发送流式请求
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer <test-key>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Hello"}],
    "stream": true
  }'

# 验证日志
SELECT * FROM request_logs 
WHERE is_streaming = TRUE 
  AND protocol_type = 'openai' 
ORDER BY created_at DESC LIMIT 1;
```

**测试用例2：Anthropic流式请求**
```bash
# 发送流式请求
curl -X POST http://localhost:8080/v1/messages \
  -H "Authorization: Bearer <test-key>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "claude-3-5-sonnet-20241022",
    "messages": [{"role": "user", "content": "Hello"}],
    "stream": true
  }'

# 验证日志
SELECT * FROM request_logs 
WHERE is_streaming = TRUE 
  AND protocol_type = 'anthropic' 
ORDER BY created_at DESC LIMIT 1;
```

**测试用例3：错误场景**
```bash
# 使用无效模型，触发错误
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer <test-key>" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "invalid-model",
    "stream": true
  }'

# 验证错误日志
SELECT * FROM request_logs 
WHERE is_streaming = TRUE 
  AND status_code != 200 
ORDER BY created_at DESC LIMIT 1;
```

### 6.3 性能基准

- 流式请求端到端延迟增加 < 100ms
- 内存占用增加 < 10MB（典型场景）
- 不影响现有非流式请求性能

## 七、风险评估

### 7.1 技术风险

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 大响应内存溢出 | 中 | 限制最大缓存大小（如10MB），超出则截断 |
| Token提取失败 | 低 | 降级处理，tokenCount为null |
| SSE解析复杂 | 中 | 复用现有Adapter的解析逻辑 |
| 并发一致性 | 低 | 使用日志收集器的实例变量，无共享状态 |

### 7.2 回滚方案

如发现问题，可快速回滚：
1. 移除StreamLogCollector集成
2. 恢复handleStreamRequest原始实现
3. 保留isStreaming字段（不影响现有功能）

## 八、后续优化

1. **流式日志采样**：对高并发场景，可配置采样率（如10%）
2. **敏感信息脱敏**：对请求/响应中的敏感信息进行脱敏
3. **日志压缩**：对大型响应体进行压缩存储
4. **实时监控**：通过WebSocket实时推送请求统计

## 九、参考文档

- [OpenAI SSE格式](https://platform.openai.com/docs/api-reference/chat/create)
- [Anthropic SSE格式](https://docs.anthropic.com/en/api/messages-streaming)
- RequestLog实体：`src/main/java/org/ai/llmGateway/entity/RequestLog.java`
- UnifiedApiController：`src/main/java/org/ai/llmGateway/controller/UnifiedApiController.java`
