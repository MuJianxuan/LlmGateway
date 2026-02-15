# /v1/responses 接口测试方案

## 一、单元测试

### 1.1 LlmProviderService 测试

**测试类**: `LlmProviderServiceTest`

**测试用例**:

#### 测试用例1: 成功调用 Responses API（非流式）
```java
@Test
void testCallOpenAIResponses_Success() {
    // Given
    Provider provider = new Provider();
    provider.setProviderType("openai");
    provider.setSupportsResponsesApi(true);
    provider.setApiKeyEncrypted("encrypted_key");
    provider.setBaseUrl("https://api.openai.com");
    
    JsonNode request = objectMapper.readTree("{\"model\":\"gpt-4.1\",\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}");
    
    // Mock RestTemplate response
    String mockResponse = "{\"output\":[{\"role\":\"assistant\",\"content\":\"Hi!\"}],\"usage\":{\"total_tokens\":10}}";
    when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
        .thenReturn(ResponseEntity.ok(mockResponse));
    
    // When
    LlmResponse response = llmProviderService.callLlm(channel, provider, request, "responses");
    
    // Then
    assertTrue(response.isSuccess());
    assertEquals(200, response.getStatusCode());
    assertEquals(mockResponse, response.getResponse());
    assertEquals(10, response.getTokenCount());
}
```

#### 测试用例2: 提供商不支持 Responses API
```java
@Test
void testCallOpenAIResponses_NotSupported() {
    // Given
    Provider provider = new Provider();
    provider.setProviderType("openai");
    provider.setSupportsResponsesApi(false); // 不支持
    
    JsonNode request = objectMapper.readTree("{\"model\":\"gpt-4.1\"}");
    
    // When
    LlmResponse response = llmProviderService.callLlm(channel, provider, request, "responses");
    
    // Then
    assertFalse(response.isSuccess());
    assertEquals(400, response.getStatusCode());
    assertTrue(response.getError().contains("does not support Responses API"));
}
```

#### 测试用例3: 成功调用 Responses API（流式）
```java
@Test
void testCallOpenAIResponsesStream_Success() {
    // Given
    Provider provider = new Provider();
    provider.setProviderType("openai");
    provider.setSupportsResponsesApi(true);
    
    JsonNode request = objectMapper.readTree("{\"model\":\"gpt-4.1\",\"stream\":true}");
    
    // Mock WebClient response
    String mockChunk = "data: {\"output\":[{\"role\":\"assistant\",\"content\":\"Hello\"}]}\n\n";
    when(webClient.post().uri("/v1/responses").bodyValue(request).retrieve().bodyToFlux(String.class))
        .thenReturn(Flux.just(mockChunk));
    
    // When
    Flux<String> result = llmProviderService.callLlmStream(channel, provider, request, "responses");
    
    // Then
    StepVerifier.create(result)
        .expectNext(mockChunk)
        .verifyComplete();
}
```

### 1.2 UnifiedApiController 测试

**测试类**: `UnifiedApiControllerTest`

**测试用例**:

#### 测试用例1: 成功处理 Responses 请求（非流式）
```java
@Test
void testHandleOpenAIResponses_Success() throws Exception {
    // Given
    String requestBody = "{\"model\":\"gpt-4.1\",\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}";
    String apiKey = "Bearer test-api-key";
    
    MockMvc mockMvc = MockMvcBuilders.standaloneSetup(unifiedApiController).build();
    
    // When & Then
    mockMvc.perform(post("/v1/responses")
            .header("Authorization", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.output").isArray());
}
```

#### 测试用例2: 提供商不支持 Responses API 返回错误
```java
@Test
void testHandleOpenAIResponses_ProviderNotSupported() throws Exception {
    // Given
    Provider provider = new Provider();
    provider.setSupportsResponsesApi(false);
    
    String requestBody = "{\"model\":\"gpt-4.1\"}";
    String apiKey = "Bearer test-api-key";
    
    // When & Then
    mockMvc.perform(post("/v1/responses")
            .header("Authorization", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.message").value(containsString("does not support Responses API")));
}
```

#### 测试用例3: 流式请求返回 SSE
```java
@Test
void testHandleOpenAIResponses_Stream() throws Exception {
    // Given
    String requestBody = "{\"model\":\"gpt-4.1\",\"stream\":true,\"input\":[{\"role\":\"user\",\"content\":\"Hello\"}]}";
    String apiKey = "Bearer test-api-key";
    
    // When & Then
    mockMvc.perform(post("/v1/responses")
            .header("Authorization", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", containsString("text/event-stream")));
}
```

---

## 二、集成测试

### 2.1 TestContainers 集成测试

**测试类**: `ResponsesApiIntegrationTest`

**前提条件**:
- 启动完整Spring Boot应用上下文
- 使用H2内存数据库
- Mock真实的OpenAI API响应

**测试用例**:

#### 测试用例1: 完整请求流程（非流式）
```java
@SpringBootTest
@AutoConfigureMockMvc
@TestContainers
class ResponsesApiIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    @Transactional
    void testFullRequestFlow_NonStream() throws Exception {
        // 1. 创建Provider（支持Responses API）
        Provider provider = createTestProvider(true);
        
        // 2. 创建Channel
        Channel channel = createTestChannel(provider);
        
        // 3. 创建ApiKey
        ApiKey apiKey = createTestApiKey();
        
        // 4. 发送 Responses API 请求
        String requestBody = """
            {
                "model": "gpt-4.1",
                "input": [{"role": "user", "content": "Hello"}]
            }
            """;
        
        mockMvc.perform(post("/v1/responses")
                .header("Authorization", "Bearer " + apiKey.getFullKey())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.output").isArray());
        
        // 5. 验证日志记录
        List<RequestLog> logs = requestLogRepository.findAll();
        assertEquals(1, logs.size());
        assertEquals("responses", logs.get(0).getProtocolType());
    }
}
```

#### 测试用例2: 完整请求流程（流式）
```java
@Test
void testFullRequestFlow_Stream() throws Exception {
    String requestBody = """
        {
            "model": "gpt-4.1",
            "stream": true,
            "input": [{"role": "user", "content": "Hello"}]
        }
        """;
    
    MvcResult result = mockMvc.perform(post("/v1/responses")
            .header("Authorization", "Bearer " + apiKey.getFullKey())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(request().asyncStarted())
        .andReturn();
    
    // 验证SSE响应
    mockMvc.perform(asyncDispatch(result))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", containsString("text/event-stream")));
}
```

---

## 三、手动测试方案

### 3.1 准备工作

1. **启动后端服务**
   ```bash
   mvn spring-boot:run
   ```

2. **启动前端服务**
   ```bash
   cd frontend
   npm run dev
   ```

3. **准备测试数据**
   - 创建支持 Responses API 的 Provider
   - 创建关联的 Channel
   - 创建测试用的 ApiKey

### 3.2 手动测试用例

#### 测试用例1: 基本请求（非流式）
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {"role": "user", "content": "Hello!"}
    ]
  }'
```

**预期结果**:
- HTTP 200
- 返回 JSON 格式的响应
- `output` 数组包含助手的回复

#### 测试用例2: 流式请求
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "stream": true,
    "input": [
      {"role": "user", "content": "Count to 10"}
    ]
  }'
```

**预期结果**:
- HTTP 200
- Content-Type: `text/event-stream`
- 多个 SSE 事件流式返回

#### 测试用例3: 带工具调用的请求
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {"role": "user", "content": "What is the weather in Tokyo?"}
    ],
    "tools": [
      {
        "type": "function",
        "function": {
          "name": "get_weather",
          "parameters": {
            "type": "object",
            "properties": {
              "location": {"type": "string"}
            }
          }
        }
      }
    ]
  }'
```

**预期结果**:
- 模型返回工具调用请求
- 包含 `tool_calls` 字段

#### 测试用例4: 结构化输出
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {"role": "user", "content": "Extract name and age from: John is 25 years old"}
    ],
    "text_format": {
      "type": "json_schema",
      "json_schema": {
        "name": "person",
        "schema": {
          "type": "object",
          "properties": {
            "name": {"type": "string"},
            "age": {"type": "integer"}
          },
          "required": ["name", "age"]
        }
      }
    }
  }'
```

**预期结果**:
- 返回符合 JSON Schema 的结构化数据
- `{"name": "John", "age": 25}`

#### 测试用例5: 并行工具调用
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [
      {"role": "user", "content": "Get weather for Tokyo, Paris, and London"}
    ],
    "tools": [
      {
        "type": "function",
        "function": {
          "name": "get_weather",
          "parameters": {
            "type": "object",
            "properties": {
              "location": {"type": "string"}
            }
          }
        }
      }
    ],
    "parallel_tool_calls": true
  }'
```

**预期结果**:
- 同时调用多个工具
- 响应中包含多个并行的 `tool_calls`

#### 测试用例6: 错误处理 - 提供商不支持
```bash
# 创建不支持 Responses API 的 Provider
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4.1",
    "input": [{"role": "user", "content": "Hello"}]
  }'
```

**预期结果**:
- HTTP 400
- 错误信息: `"Provider 'xxx' does not support Responses API"`

#### 测试用例7: 错误处理 - 缺少模型
```bash
curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "input": [{"role": "user", "content": "Hello"}]
  }'
```

**预期结果**:
- HTTP 400
- 错误信息: `"Model is required"`

#### 测试用例8: 速率限制
```bash
# 连续发送多个请求超过速率限制
for i in {1..100}; do
  curl -X POST http://localhost:8080/v1/responses \
    -H "Authorization: Bearer YOUR_API_KEY" \
    -H "Content-Type: application/json" \
    -d '{"model": "gpt-4.1", "input": [{"role": "user", "content": "Hello"}]}' &
done
wait
```

**预期结果**:
- 部分请求返回 HTTP 429
- 响应头包含 `x-ratelimit-reset`

### 3.3 前端界面测试

#### 测试步骤:
1. 访问 `http://localhost:5173/providers`
2. 点击"添加提供商"
3. 填写表单:
   - 提供商名称: "OpenAI Responses Test"
   - 提供商类型: "OpenAI"
   - API密钥: `sk-xxx`
   - Base URL: `https://api.openai.com`
   - ✅ **勾选 "支持Responses API"**
4. 点击"创建"
5. 验证提供商列表中显示新创建的提供商
6. 点击"编辑"，验证"支持Responses API"复选框状态正确

---

## 四、性能测试

### 4.1 并发测试

使用 Apache Bench (ab) 进行并发测试:

```bash
# 非流式请求并发测试
ab -n 1000 -c 10 \
   -H "Authorization: Bearer YOUR_API_KEY" \
   -H "Content-Type: application/json" \
   -p request.json \
   http://localhost:8080/v1/responses
```

**request.json**:
```json
{
  "model": "gpt-4.1",
  "input": [{"role": "user", "content": "Hello"}]
}
```

**性能指标**:
- Requests per second: > 50
- 99% 请求延迟: < 2000ms
- 错误率: < 1%

### 4.2 流式响应延迟测试

```bash
# 测量首个chunk到达时间
time curl -X POST http://localhost:8080/v1/responses \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model": "gpt-4.1", "stream": true, "input": [{"role": "user", "content": "Hello"}]}'
```

**预期**:
- 首个chunk延迟: < 500ms
- chunk间隔: < 100ms

---

## 五、验收标准

### 5.1 功能验收
- [x] `/v1/responses` 端点正常工作
- [x] Provider 可以配置是否支持 Responses API
- [x] 前端界面可以配置 `supportsResponsesApi`
- [x] 不支持 Responses API 的 Provider 返回明确错误
- [x] 流式和非流式请求都正常工作
- [x] 请求日志正确记录 `protocol_type="responses"`

### 5.2 性能验收
- [ ] 单个请求延迟 < 2000ms
- [ ] 并发处理能力 > 50 RPS
- [ ] 流式响应首个chunk延迟 < 500ms

### 5.3 代码质量验收
- [ ] 单元测试覆盖率 > 80%
- [ ] 所有测试用例通过
- [ ] 无编译警告
- [ ] 代码符合项目规范

---

## 六、测试数据清理

测试完成后清理测试数据:

```sql
-- 清理测试日志
DELETE FROM request_logs WHERE api_key_id IN (SELECT id FROM api_keys WHERE name LIKE 'test%');

-- 清理测试API密钥
DELETE FROM api_keys WHERE name LIKE 'test%';

-- 清理测试渠道
DELETE FROM channels WHERE name LIKE 'test%';

-- 清理测试提供商
DELETE FROM providers WHERE name LIKE 'test%';
```

---

## 七、常见问题排查

### 问题1: Provider 不支持 Responses API 错误
**原因**: Provider 的 `supportsResponsesApi` 字段为 false  
**解决**: 在前端界面勾选"支持Responses API"或直接更新数据库

### 问题2: 流式响应卡住
**原因**: WebClient 配置问题或上游API响应慢  
**解决**: 检查日志，确认上游API是否正常，调整超时时间

### 问题3: 日志未记录
**原因**: `protocol_type` 未正确传递  
**解决**: 确认 `handleStreamRequest` 和 `handleNonStreamRequest` 的 protocol 参数为 "responses"
