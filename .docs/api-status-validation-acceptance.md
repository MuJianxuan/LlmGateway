# API接口状态校验增强 - 验收标准

## 一、功能验收清单

### 1. Channel状态校验
- [ ] **禁用渠道测试**：调用 `enabled=false` 的Channel时，返回HTTP 403
  - 预期错误码：`channel_unavailable`
  - 预期消息：包含 "is disabled"

- [ ] **不健康渠道测试**：调用 `healthStatus="unhealthy"` 的Channel时，返回HTTP 403
  - 预期错误码：`channel_unavailable`
  - 预期消息：包含 "is unhealthy" 和实际状态值

- [ ] **不存在渠道测试**：调用不存在的模型别名时，返回HTTP 400
  - 预期错误码：`invalid_request`
  - 预期消息：包含 "Model not found"

### 2. Provider状态校验
- [ ] **禁用提供商测试**：调用关联到 `enabled=false` Provider的Channel时，返回HTTP 403
  - 预期错误码：`provider_unavailable`
  - 预期消息：包含 "Provider" 和 "is disabled"

### 3. 正常流程验证
- [ ] **健康渠道测试**：调用 `enabled=true` 且 `healthStatus="healthy"` 的Channel时，正常处理请求
- [ ] **双协议支持**：OpenAI (`/v1/chat/completions`) 和 Anthropic (`/v1/messages`) 协议均正确校验状态

### 4. 日志验证
- [ ] **失败日志**：状态校验失败时记录WARN级别日志
  - Channel禁用：包含 `modelAlias` 和 `channelId`
  - Channel不健康：包含 `modelAlias`、`channelId` 和 `healthStatus`
  - Provider禁用：包含 `providerId` 和 `providerName`

## 二、API响应示例

### OpenAI协议错误响应格式
```json
{
  "error": {
    "code": "channel_unavailable",
    "message": "Channel 'gpt-4' is disabled"
  }
}
```

### Anthropic协议错误响应格式
```json
{
  "type": "channel_unavailable",
  "message": "Channel 'claude-3-5-sonnet' is unhealthy (status: unhealthy)"
}
```

## 三、HTTP状态码规范

| 场景 | 状态码 | 错误类型/码 |
|------|--------|-------------|
| Channel不存在 | 400 | invalid_request / invalid_request_error |
| Channel已禁用 | 403 | channel_unavailable |
| Channel不健康 | 403 | channel_unavailable |
| Provider不存在 | 500 | internal_error |
| Provider已禁用 | 403 | provider_unavailable |

## 四、性能基准

- **响应时间增量**：< 10ms（仅增加状态字段读取和比较操作）
- **数据库查询增量**：0（使用现有查询结果，无需额外查询）

## 五、测试建议

### 集成测试场景
1. **准备测试数据**：
   - 创建4个Channel（启用+健康、启用+不健康、禁用+健康、禁用+不健康）
   - 创建1个禁用的Provider及其关联Channel

2. **执行测试用例**：
   ```bash
   # 测试正常渠道
   curl -X POST http://localhost:8080/v1/chat/completions \
     -H "Authorization: Bearer YOUR_API_KEY" \
     -H "Content-Type: application/json" \
     -d '{"model":"gpt-4-healthy","messages":[{"role":"user","content":"test"}]}'
   
   # 测试禁用渠道
   curl -X POST http://localhost:8080/v1/chat/completions \
     -H "Authorization: Bearer YOUR_API_KEY" \
     -H "Content-Type: application/json" \
     -d '{"model":"gpt-4-disabled","messages":[{"role":"user","content":"test"}]}'
   
   # 测试不健康渠道
   curl -X POST http://localhost:8080/v1/chat/completions \
     -H "Authorization: Bearer YOUR_API_KEY" \
     -H "Content-Type: application/json" \
     -d '{"model":"gpt-4-unhealthy","messages":[{"role":"user","content":"test"}]}'
   ```

3. **验证点**：
   - 返回正确的HTTP状态码
   - 错误响应符合OpenAI/Anthropic格式
   - 日志输出包含预期的调试信息

### 单元测试建议
为 `ChannelService.getActiveChannelByModelAlias()` 添加单元测试：
- 测试Channel不存在场景
- 测试Channel禁用场景
- 测试Channel不健康场景
- 测试正常Channel场景

## 六、回归测试

确保修改不影响以下功能：
- [ ] 正常渠道的请求处理流程
- [ ] 流式响应（SSE）功能
- [ ] 速率限制检查
- [ ] 请求日志记录
- [ ] 健康检查机制

## 七、验收通过标准

✅ 所有功能验收清单项目通过  
✅ 集成测试用例全部通过  
✅ 无回归问题  
✅ 代码符合项目规范（无编译错误，格式正确）  
✅ 性能增量在可接受范围内
