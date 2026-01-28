# 流式请求日志记录功能 - 验收标准

## 一、功能验收标准

### 1.1 流式请求日志记录

**验收标准**：流式请求完成后，系统必须在 `request_logs` 表中创建对应的日志记录。

**验证步骤**：
1. 发送一个流式请求（OpenAI或Anthropic协议）
2. 等待流式响应完成
3. 查询数据库验证日志记录

**SQL验证**：
```sql
SELECT id, api_key_id, channel_id, protocol_type, is_streaming, status_code, created_at
FROM request_logs 
WHERE is_streaming = TRUE 
ORDER BY created_at DESC 
LIMIT 5;
```

**通过标准**：
- ✅ 查询结果至少包含1条记录
- ✅ `is_streaming = TRUE`
- ✅ `protocol_type` 为 "openai" 或 "anthropic"
- ✅ `status_code = 200`（成功场景）

### 1.2 请求参数完整性

**验收标准**：日志的 `request_body` 字段必须包含完整的请求参数JSON。

**验证步骤**：
1. 发送包含复杂参数的流式请求
2. 查询日志记录
3. 验证 `request_body` 字段内容

**测试请求示例**：
```json
{
  "model": "gpt-4",
  "messages": [
    {"role": "system", "content": "You are a helpful assistant"},
    {"role": "user", "content": "What is 2+2?"}
  ],
  "temperature": 0.7,
  "max_tokens": 100,
  "stream": true
}
```

**SQL验证**：
```sql
SELECT request_body 
FROM request_logs 
WHERE is_streaming = TRUE 
ORDER BY created_at DESC 
LIMIT 1;
```

**通过标准**：
- ✅ `request_body` 包含上述完整JSON
- ✅ 字段格式正确，可被JSON解析器解析
- ✅ 包含所有请求参数（model, messages, temperature等）

### 1.3 响应体完整性

**验收标准**：日志的 `response_body` 字段必须包含聚合后的完整响应SSE事件流。

**验证步骤**：
1. 发送流式请求
2. 收集客户端接收到的所有SSE事件
3. 对比日志中的 `response_body` 字段

**SQL验证**：
```sql
SELECT response_body, length(response_body) as response_length
FROM request_logs 
WHERE is_streaming = TRUE 
ORDER BY created_at DESC 
LIMIT 1;
```

**通过标准**：
- ✅ `response_body` 包含完整的SSE事件序列
- ✅ 以 `data:` 开头的事件格式正确
- ✅ 包含 `data: [DONE]` 或类似结束标记
- ✅ 响应长度与实际接收的数据一致（误差<5%）

### 1.4 Token统计准确性

**验收标准**：`token_count` 字段必须正确记录请求消耗的token总数。

**验证步骤**：
1. 发送流式请求
2. 从上游API响应的 `usage` 字段获取实际token数
3. 对比日志中的 `token_count` 字段

**SQL验证**：
```sql
SELECT token_count, 
       response_body 
FROM request_logs 
WHERE is_streaming = TRUE 
  AND token_count IS NOT NULL 
ORDER BY created_at DESC 
LIMIT 1;
```

**通过标准**：
- ✅ `token_count` 不为null
- ✅ `token_count` > 0
- ✅ 与响应中 `usage.total_tokens` 一致（OpenAI格式）
- ✅ 或与 `usage.input_tokens + usage.output_tokens` 一致（Anthropic格式）

### 1.5 状态码准确性

**验收标准**：`status_code` 字段必须正确反映HTTP状态码。

**测试场景**：

**场景A：成功请求**
```bash
# 预期：status_code = 200
```

**场景B：上游API错误**
```bash
# 使用无效API密钥或模型
# 预期：status_code = 401 或 400
```

**场景C：网关内部错误**
```bash
# 模拟内部异常
# 预期：status_code = 500
```

**SQL验证**：
```sql
SELECT status_code, error_message 
FROM request_logs 
WHERE is_streaming = TRUE 
ORDER BY created_at DESC 
LIMIT 10;
```

**通过标准**：
- ✅ 成功请求：`status_code = 200`
- ✅ 认证失败：`status_code = 401`
- ✅ 参数错误：`status_code = 400`
- ✅ 服务器错误：`status_code = 500`

### 1.6 错误信息记录

**验收标准**：当请求失败时，`error_message` 字段必须包含有意义的错误描述。

**验证步骤**：
1. 发送一个会失败的流式请求（如无效模型）
2. 查询日志记录
3. 验证 `error_message` 字段

**SQL验证**：
```sql
SELECT status_code, error_message, response_body 
FROM request_logs 
WHERE is_streaming = TRUE 
  AND status_code != 200 
ORDER BY created_at DESC 
LIMIT 1;
```

**通过标准**：
- ✅ `error_message` 不为null
- ✅ `error_message` 包含可理解的错误描述
- ✅ `error_message` 有助于问题排查

### 1.7 延迟测量

**验收标准**：`latency_ms` 字段必须准确记录端到端延迟。

**验证步骤**：
1. 记录请求发送时间
2. 记录响应完成时间
3. 对比日志中的 `latency_ms` 字段

**SQL验证**：
```sql
SELECT latency_ms, 
       created_at,
       julianday('now') - julianday(created_at) as actual_latency_seconds
FROM request_logs 
WHERE is_streaming = TRUE 
ORDER BY created_at DESC 
LIMIT 1;
```

**通过标准**：
- ✅ `latency_ms` > 0
- ✅ `latency_ms` 与实际测量时间一致（误差<10%）
- ✅ 典型值在合理范围内（100ms - 30000ms）

## 二、性能验收标准

### 2.1 响应延迟影响

**验收标准**：添加日志记录功能后，流式响应延迟增加不超过100ms。

**测试方法**：
1. 在添加日志功能前，记录10次流式请求的平均延迟
2. 在添加日志功能后，记录10次流式请求的平均延迟
3. 对比两者差异

**通过标准**：
- ✅ 延迟增加 < 100ms（中位数）
- ✅ P95延迟增加 < 200ms
- ✅ P99延迟增加 < 500ms

### 2.2 内存占用

**验收标准**：单个流式请求的内存占用增加不超过10MB。

**测试方法**：
1. 使用JVM监控工具（如JProfiler、VisualVM）
2. 监控流式请求处理前后的内存变化
3. 计算额外内存占用

**通过标准**：
- ✅ 典型响应（1KB - 100KB）：内存增加 < 1MB
- ✅ 大型响应（100KB - 1MB）：内存增加 < 5MB
- ✅ 超大响应（1MB - 10MB）：内存增加 < 15MB

### 2.3 并发处理能力

**验收标准**：系统必须支持至少10个并发流式请求而不出现内存溢出或性能显著下降。

**测试方法**：
1. 使用JMeter或类似工具
2. 并发发送10个流式请求
3. 监控系统资源使用情况

**通过标准**：
- ✅ 所有请求成功完成
- ✅ 无OutOfMemoryError
- ✅ 无请求超时
- ✅ CPU使用率 < 80%

## 三、集成测试用例

### 3.1 OpenAI流式请求

**测试用例ID**：TC-STREAM-001

**前置条件**：
- 配置有效的OpenAI提供商
- 配置有效的渠道和API密钥

**测试步骤**：
```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer test-key-123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Count from 1 to 10"}],
    "stream": true,
    "max_tokens": 100
  }'
```

**预期结果**：
- ✅ 返回SSE流式响应
- ✅ 数据库创建日志记录，`is_streaming = TRUE`
- ✅ `protocol_type = 'openai'`
- ✅ `request_body` 包含请求参数
- ✅ `response_body` 包含完整SSE事件流
- ✅ `token_count` 正确记录

### 3.2 Anthropic流式请求

**测试用例ID**：TC-STREAM-002

**前置条件**：
- 配置有效的Anthropic提供商
- 配置有效的渠道和API密钥

**测试步骤**：
```bash
curl -X POST http://localhost:8080/v1/messages \
  -H "Authorization: Bearer test-key-123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "claude-3-5-sonnet-20241022",
    "messages": [{"role": "user", "content": "Say hello"}],
    "stream": true,
    "max_tokens": 50
  }'
```

**预期结果**：
- ✅ 返回SSE流式响应
- ✅ 数据库创建日志记录，`is_streaming = TRUE`
- ✅ `protocol_type = 'anthropic'`
- ✅ `request_body` 包含请求参数
- ✅ `response_body` 包含完整SSE事件流
- ✅ `token_count` 正确记录

### 3.3 错误场景 - 无效模型

**测试用例ID**：TC-STREAM-003

**测试步骤**：
```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer test-key-123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "invalid-model-name",
    "messages": [{"role": "user", "content": "Hello"}],
    "stream": true
  }'
```

**预期结果**：
- ✅ 返回错误响应
- ✅ 数据库创建日志记录
- ✅ `status_code != 200`
- ✅ `error_message` 包含错误描述

### 3.4 错误场景 - 上游API超时

**测试用例ID**：TC-STREAM-004

**测试步骤**：
1. 模拟上游API超时（修改baseUrl为无效地址）
2. 发送流式请求
3. 验证错误处理

**预期结果**：
- ✅ 连接超时错误被捕获
- ✅ 数据库创建日志记录
- ✅ `status_code = 500`
- ✅ `error_message` 包含超时信息

### 3.5 大响应场景

**测试用例ID**：TC-STREAM-005

**测试步骤**：
```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer test-key-123" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Write a detailed essay about AI (1000 words)"}],
    "stream": true,
    "max_tokens": 2000
  }'
```

**预期结果**：
- ✅ 返回完整的流式响应
- ✅ 数据库创建日志记录
- ✅ `response_body` 包含完整响应
- ✅ 无内存溢出
- ✅ 延迟在合理范围内

### 3.6 非流式请求不受影响

**测试用例ID**：TC-STREAM-006

**测试步骤**：
1. 发送非流式请求（`stream = false`）
2. 验证日志记录正常

**预期结果**：
- ✅ 返回完整响应
- ✅ 数据库创建日志记录
- ✅ `is_streaming = FALSE`
- ✅ 所有字段正确记录

## 四、回归测试

### 4.1 现有功能不受影响

**验收标准**：添加流式日志功能后，现有的非流式请求日志记录功能必须正常工作。

**测试方法**：
1. 运行现有的所有日志相关测试用例
2. 验证测试通过率100%

**通过标准**：
- ✅ 所有现有单元测试通过
- ✅ 所有现有集成测试通过
- ✅ 无性能退化

### 4.2 数据库兼容性

**验收标准**：数据库变更必须向后兼容。

**测试方法**：
1. 在旧版本数据库上运行迁移脚本
2. 验证所有现有功能正常

**通过标准**：
- ✅ 迁移脚本成功执行
- ✅ 现有数据不丢失
- ✅ 现有查询正常工作

## 五、验收结论

### 5.1 验收通过标准

所有以下条件满足时，功能验收通过：

1. ✅ 所有功能验收标准（1.1 - 1.7）通过
2. ✅ 所有性能验收标准（2.1 - 2.3）通过
3. ✅ 所有核心集成测试用例（3.1 - 3.5）通过
4. ✅ 回归测试（4.1 - 4.2）通过
5. ✅ 无Critical级别bug
6. ✅ 无Major级别bug未修复

### 5.2 验收签字

| 角色 | 姓名 | 签字 | 日期 |
|------|------|------|------|
| 开发负责人 | | | |
| 测试负责人 | | | |
| 产品负责人 | | | |

## 六、附录

### 6.1 测试环境

- Java版本：21
- Spring Boot版本：3.5.8
- 数据库：SQLite
- 测试工具：JUnit 5, RestAssured

### 6.2 测试数据准备

```sql
-- 插入测试提供商
INSERT INTO providers (name, provider_type, base_url, api_key_encrypted, created_at)
VALUES 
('OpenAI Test', 'openai', 'https://api.openai.com', 'encrypted_key', NOW()),
('Anthropic Test', 'anthropic', 'https://api.anthropic.com', 'encrypted_key', NOW());

-- 插入测试渠道
INSERT INTO channels (provider_id, model_alias, model_name, enabled, created_at)
VALUES 
(1, 'gpt-4', 'gpt-4', TRUE, NOW()),
(2, 'claude-3-5-sonnet', 'claude-3-5-sonnet-20241022', TRUE, NOW());

-- 插入测试API密钥
INSERT INTO api_keys (key_hash, key_name, rate_limit_rpm, rate_limit_rpd, enabled, created_at)
VALUES 
('hash123', 'test-key', 100, 10000, TRUE, NOW());
```

### 6.3 常见问题排查

**问题1：日志未创建**
- 检查 `StreamLogCollector` 是否正确集成
- 检查 `MonitorService.logRequest()` 是否被调用
- 查看应用日志是否有异常

**问题2：token_count为null**
- 检查SSE响应是否包含usage信息
- 检查token提取逻辑是否正确
- 验证JSON解析逻辑

**问题3：响应体不完整**
- 检查StreamLogCollector是否正确收集所有块
- 验证流是否正常完成（onComplete被调用）
- 检查是否有提前取消订阅的情况
