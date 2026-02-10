# API接口状态校验增强 - 完整实现方案

## 一、需求背景

当前 `UnifiedApiController` 在处理请求时，仅校验了Channel和Provider的存在性，未校验其运行状态（启用/禁用/健康），且未校验关联Model的状态，导致被禁用或不健康的渠道和模型仍可接收请求。

## 二、实体关系与状态字段

### 核心实体关系
```
Channel (渠道)
├── providerId → Provider (提供商)
├── modelName → Model.modelId (通过providerId+modelName关联)
├── enabled (渠道是否启用)
└── healthStatus (渠道健康状态: healthy/unhealthy)

Provider (提供商)
└── enabled (提供商是否启用)

Model (模型)
├── providerId → Provider
├── modelId (模型ID)
└── enabled (模型是否启用)
```

### 数据关联说明
- **Channel** 通过 `providerId` 和 `modelName` 关联到 **Model**
- 查询逻辑：`ModelRepository.findByProviderIdAndModelId(providerId, modelName)`
- Channel可能手动创建，不一定有对应的Model记录（需兼容此场景）

## 三、完整状态校验链路

### 校验顺序与规则

```
请求到达
    ↓
1. 认证API密钥 ✅
    ↓
2. 速率限制检查 ✅
    ↓
3. 获取Channel并校验状态 🆕
    ├── Channel不存在 → 400 invalid_request
    ├── Channel.enabled=false → 403 channel_unavailable
    └── Channel.healthStatus≠"healthy" → 403 channel_unavailable
    ↓
4. 获取Provider并校验状态 🆕
    ├── Provider不存在 → 500 internal_error
    └── Provider.enabled=false → 403 provider_unavailable
    ↓
5. 校验关联Model状态 🆕
    ├── Model.enabled=false → 403 model_unavailable
    └── Model不存在 → 记录WARN日志，继续处理（兼容手动创建的Channel）
    ↓
继续处理请求
```

### 错误响应规范

| 场景 | HTTP状态码 | OpenAI错误码 | Anthropic错误类型 |
|------|-----------|-------------|------------------|
| Channel不存在 | 400 | invalid_request | invalid_request_error |
| Channel已禁用 | 403 | channel_unavailable | channel_unavailable |
| Channel不健康 | 403 | channel_unavailable | channel_unavailable |
| Provider不存在 | 500 | internal_error | internal_error |
| Provider已禁用 | 403 | provider_unavailable | provider_unavailable |
| Model已禁用 | 403 | model_unavailable | model_unavailable |
| Model不存在 | - (记录日志) | - | - |

## 四、代码实现细节

### 4.1 ModelService新增方法

**文件**: `src/main/java/org/ai/llmGateway/service/ModelService.java`

```java
/**
 * 根据提供商ID和模型ID获取模型
 * 
 * @param providerId 提供商ID
 * @param modelId 模型ID（如: gpt-4, claude-3-opus-20240229）
 * @return 模型实体，如果不存在返回null
 */
public Model getModelByProviderAndModelId(Long providerId, String modelId) {
    return modelRepository.findByProviderIdAndModelId(providerId, modelId)
        .orElse(null);
}
```

### 4.2 ChannelService扩展方法

**文件**: `src/main/java/org/ai/llmGateway/service/ChannelService.java`

#### 方法1: 修复健康状态检查
```java
public Channel getActiveChannelByModelAlias(String modelAlias) {
    Channel channel = channelRepository.findByModelAlias(modelAlias)
            .orElseThrow(() -> new ChannelNotFoundException("Model not found: " + modelAlias));
    
    if (!channel.getEnabled()) {
        throw new IllegalStateException("Channel '" + modelAlias + "' is disabled");
    }
    
    // 新增：校验健康状态
    if (!"healthy".equals(channel.getHealthStatus())) {
        throw new IllegalStateException("Channel '" + modelAlias + "' is unhealthy (status: " + channel.getHealthStatus() + ")");
    }
    
    return channel;
}
```

#### 方法2: 新增模型状态校验
```java
/**
 * 校验渠道关联的模型状态
 * 
 * @param channel 渠道实体
 * @param modelService 模型服务
 * @throws IllegalStateException 模型已禁用
 */
public void validateChannelModelStatus(Channel channel, ModelService modelService) {
    // 根据providerId和modelName查询对应的Model
    Model model = modelService.getModelByProviderAndModelId(
        channel.getProviderId(), 
        channel.getModelName()
    );
    
    if (model != null && !model.getEnabled()) {
        log.warn("Model is disabled: providerId={}, modelId={}, channel={}", 
                channel.getProviderId(), channel.getModelName(), channel.getModelAlias());
        throw new IllegalStateException("Model '" + channel.getModelName() + "' is disabled");
    }
    
    // 如果Model不存在（可能是手动创建的Channel），记录警告但不阻止请求
    if (model == null) {
        log.warn("Model not found in database: providerId={}, modelId={}, channel={}", 
                channel.getProviderId(), channel.getModelName(), channel.getModelAlias());
    }
}
```

### 4.3 UnifiedApiController修改

**文件**: `src/main/java/org/ai/llmGateway/controller/UnifiedApiController.java`

#### 注入ModelService依赖
```java
private final ModelService modelService;
```

#### OpenAI协议处理方法修改
```java
// 选择渠道（校验启用和健康状态）
Channel channel;
try {
    channel = channelService.getActiveChannelByModelAlias(modelAlias);
} catch (ChannelNotFoundException e) {
    return ResponseEntity.badRequest().body(createErrorResponse("invalid_request", "Model not found: " + modelAlias));
} catch (IllegalStateException e) {
    return ResponseEntity.status(403).body(createErrorResponse("channel_unavailable", e.getMessage()));
}

// 获取提供商
Provider provider = providerService.getProvider(channel.getProviderId());
if (provider == null) {
    return ResponseEntity.status(500).body(createErrorResponse("internal_error", "Provider not found"));
}

// 校验提供商启用状态
if (!provider.getEnabled()) {
    return ResponseEntity.status(403).body(createErrorResponse("provider_unavailable", 
            "Provider '" + provider.getName() + "' is disabled"));
}

// 校验渠道关联的模型状态
try {
    channelService.validateChannelModelStatus(channel, modelService);
} catch (IllegalStateException e) {
    return ResponseEntity.status(403).body(createErrorResponse("model_unavailable", e.getMessage()));
}
```

#### Anthropic协议处理方法应用相同逻辑

## 五、API响应示例

### OpenAI协议错误响应
```json
{
  "error": {
    "code": "model_unavailable",
    "message": "Model 'gpt-4' is disabled"
  }
}
```

### Anthropic协议错误响应
```json
{
  "type": "model_unavailable",
  "message": "Model 'claude-3-5-sonnet' is disabled"
}
```

### 完整校验失败日志示例
```
WARN  [ChannelService] Channel is disabled: modelAlias=gpt-4, channelId=1
WARN  [ChannelService] Model is disabled: providerId=1, modelId=gpt-4, channel=gpt-4-prod
WARN  [UnifiedApiController] [req-123] Model unavailable: Model 'gpt-4' is disabled
```

## 六、验收标准

### 功能验收清单
- [ ] **Channel状态校验**：
  - 禁用Channel → 403 channel_unavailable
  - 不健康Channel → 403 channel_unavailable (包含实际状态)
  - 不存在Channel → 400 invalid_request

- [ ] **Provider状态校验**：
  - 禁用Provider → 403 provider_unavailable
  - 不存在Provider → 500 internal_error

- [ ] **Model状态校验**：
  - 禁用Model → 403 model_unavailable
  - 不存在Model → 记录WARN日志，继续处理（兼容场景）

- [ ] **正常流程**：
  - 启用+健康的Channel + 启用的Provider + 启用的Model → 正常处理
  - 手动创建的Channel（无Model记录）→ 正常处理

- [ ] **双协议支持**：
  - OpenAI `/v1/chat/completions` 协议
  - Anthropic `/v1/messages` 协议

### 性能基准
- 响应时间增量 < 10ms
- 额外数据库查询 = 1次（Model状态查询，使用Repository缓存）

### 日志验收
- 状态校验失败记录WARN级别日志
- 包含关键信息：providerId、modelId、channelId、status值

## 七、测试建议

### 集成测试用例

#### 准备测试数据
```sql
-- 1. 禁用的Channel (enabled=false)
UPDATE channels SET enabled = 0 WHERE model_alias = 'gpt-4-disabled';

-- 2. 不健康的Channel (healthStatus='unhealthy')
UPDATE channels SET health_status = 'unhealthy' WHERE model_alias = 'gpt-4-unhealthy';

-- 3. 禁用的Provider
UPDATE providers SET enabled = 0 WHERE name = 'openai-test';

-- 4. 禁用的Model
UPDATE models SET enabled = 0 WHERE provider_id = 1 AND model_id = 'gpt-4';

-- 5. 手动创建的Channel（无对应Model记录）
INSERT INTO channels (name, provider_id, model_alias, model_name, enabled, health_status)
VALUES ('Manual Channel', 1, 'manual-model', 'gpt-4-custom', 1, 'healthy');
```

#### 执行测试
```bash
# 测试禁用Channel
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"gpt-4-disabled","messages":[{"role":"user","content":"test"}]}'

# 测试禁用Model
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"gpt-4-with-disabled-model","messages":[{"role":"user","content":"test"}]}'

# 测试手动创建的Channel（应正常工作）
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"manual-model","messages":[{"role":"user","content":"test"}]}'
```

### 单元测试建议

#### ModelService测试
```java
@Test
void testGetModelByProviderAndModelId() {
    // 测试找到Model
    Model found = modelService.getModelByProviderAndModelId(1L, "gpt-4");
    assertNotNull(found);
    
    // 测试未找到
    Model notFound = modelService.getModelByProviderAndModelId(999L, "unknown");
    assertNull(notFound);
}
```

#### ChannelService测试
```java
@Test
void testValidateChannelModelStatus_WhenModelDisabled_ThrowsException() {
    Channel channel = createTestChannel(1L, "gpt-4");
    when(modelService.getModelByProviderAndModelId(1L, "gpt-4"))
        .thenReturn(Model.builder().enabled(false).build());
    
    assertThrows(IllegalStateException.class, 
        () -> channelService.validateChannelModelStatus(channel, modelService));
}

@Test
void testValidateChannelModelStatus_WhenModelNotFound_LogsWarning() {
    Channel channel = createTestChannel(1L, "gpt-4");
    when(modelService.getModelByProviderAndModelId(1L, "gpt-4"))
        .thenReturn(null);
    
    // 不抛出异常，仅记录日志
    assertDoesNotThrow(() -> 
        channelService.validateChannelModelStatus(channel, modelService));
}
```

## 八、风险评估

### 现有影响
- ⚠️ 调用禁用/不健康Channel/Provider/Model的现有请求会收到403错误
- ✅ 错误响应符合OpenAI/Anthropic标准，客户端可正常处理
- ✅ 正常请求完全无影响

### 兼容性设计
- ✅ 手动创建的Channel（无Model记录）继续工作
- ✅ 日志警告但不阻止请求

### 回滚方案
如需回滚：
1. 移除 `validateChannelModelStatus()` 调用
2. 恢复 `getChannelByModelAlias()` 为原方法
3. 删除Provider状态校验代码

## 九、后续优化建议

1. **性能优化**：
   - 为Model表添加复合索引 `(provider_id, model_id)`
   - 考虑缓存Channel+Provider+Model的完整状态

2. **功能增强**：
   - 提供状态变更的Webhook通知
   - 增加状态统计Dashboard

3. **监控指标**：
   - Prometheus指标：状态校验失败次数（按类型分组）
   - 告警规则：连续失败率超过阈值时触发
