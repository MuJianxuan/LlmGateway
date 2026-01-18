# 快速开始指南

## 5分钟快速上手LLM Gateway

### 步骤1: 启动服务（1分钟）

```bash
# 方式1: 使用Maven
mvn spring-boot:run

# 方式2: 使用JAR
java -jar target/llmGateway-0.0.1-SNAPSHOT.jar
```

服务启动后，访问 http://localhost:8080

### 步骤2: 配置OpenAI提供商（2分钟）

```bash
curl -X POST http://localhost:8080/admin/api/providers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "openai",
    "providerType": "openai",
    "apiKey": "sk-your-openai-api-key",
    "baseUrl": "https://api.openai.com"
  }'
```

### 步骤3: 创建渠道（1分钟）

```bash
curl -X POST http://localhost:8080/admin/api/channels \
  -H "Content-Type: application/json" \
  -d '{
    "name": "gpt4-channel",
    "providerId": 1,
    "modelAlias": "gpt-4",
    "modelName": "gpt-4",
    "weight": 100
  }'
```

### 步骤4: 生成API密钥（1分钟）

```bash
curl -X POST http://localhost:8080/admin/api/keys \
  -H "Content-Type: application/json" \
  -d '{
    "name": "my-app",
    "rateLimitRpm": 1000
  }'
```

**重要**: 复制返回的`fullKey`，只显示一次！

### 步骤5: 测试调用（< 1分钟）

```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer lgw_your_api_key_here" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Hello, LLM Gateway!"}]
  }'
```

## 恭喜！🎉

你已经成功配置并使用了LLM Gateway！

## 下一步

- 查看完整API文档: [API.md](./API.md)
- 部署到生产环境: [DEPLOYMENT.md](./DEPLOYMENT.md)
- 添加Anthropic提供商进行多模型调度
