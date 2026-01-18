# LLM Gateway 接入指南

**文档版本**: 1.0  
**更新时间**: 2025-01-18  
**适用版本**: v1.0.0+

---

## 📋 目录

1. [快速开始](#快速开始)
2. [OpenAI 接入](#openai-接入)
3. [Anthropic 接入](#anthropic-接入)
4. [高级功能](#高级功能)
5. [错误处理](#错误处理)
6. [最佳实践](#最佳实践)
7. [常见问题](#常见问题)

---

## 🚀 快速开始

### 1. 前置条件

- 已部署 LLM Gateway 服务
- 已获取 API 密钥
- Python 3.7+ 或其他编程语言环境

### 2. 获取 API 密钥

1. 访问 LLM Gateway 管理后台
2. 进入 **API Keys** 页面
3. 点击 **生成密钥** 按钮
4. 复制生成的密钥（仅显示一次，请妥善保存）

### 3. 基础请求示例

```python
import requests

# API 配置
GATEWAY_URL = "http://your-gateway-host:8080"
API_KEY = "your-api-key-here"

# 请求头
headers = {
    "Authorization": f"Bearer {API_KEY}",
    "Content-Type": "application/json"
}

# 请求体
data = {
    "model": "gpt-4",  # 使用渠道配置的模型别名
    "messages": [
        {"role": "user", "content": "Hello, LLM Gateway!"}
    ]
}

# 发送请求
response = requests.post(
    f"{GATEWAY_URL}/v1/chat/completions",
    headers=headers,
    json=data
)

# 解析响应
result = response.json()
print(result["choices"][0]["message"]["content"])
```

---

## 🔷 OpenAI 接入

LLM Gateway 完全兼容 OpenAI API 格式，您只需修改基础 URL 和 API 密钥即可。

### 方式一：使用 Python OpenAI SDK

#### 安装依赖

```bash
pip install openai>=1.0.0
```

#### 代码示例

```python
from openai import OpenAI

# 初始化客户端
client = OpenAI(
    base_url="http://your-gateway-host:8080/v1",  # LLM Gateway 地址
    api_key="your-gateway-api-key"                 # LLM Gateway 密钥
)

# 发送聊天请求
response = client.chat.completions.create(
    model="gpt-4",           # 使用渠道配置的模型别名
    messages=[
        {"role": "system", "content": "You are a helpful assistant."},
        {"role": "user", "content": "Hello!"}
    ],
    temperature=0.7,
    max_tokens=150
)

# 打印响应
print(response.choices[0].message.content)
```

### 方式二：使用 cURL

```bash
curl http://your-gateway-host:8080/v1/chat/completions \
  -H "Authorization: Bearer your-gateway-api-key" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [
      {"role": "user", "content": "Hello!"}
    ]
  }'
```

### 方式三：使用 JavaScript/TypeScript

#### 安装依赖

```bash
npm install openai@4
```

#### 代码示例

```typescript
import OpenAI from 'openai';

const client = new OpenAI({
  baseURL: 'http://your-gateway-host:8080/v1',
  apiKey: 'your-gateway-api-key',
});

async function main() {
  const completion = await client.chat.completions.create({
    model: 'gpt-4',
    messages: [
      { role: 'user', content: 'Hello!' }
    ],
  });

  console.log(completion.choices[0].message.content);
}

main();
```

### 支持的 OpenAI API 端点

| 端点 | 说明 | 状态 |
|------|------|------|
| `/v1/chat/completions` | 聊天补全 | ✅ 完全支持 |
| `/v1/models` | 模型列表 | ✅ 完全支持 |
| `/v1/embeddings` | 文本嵌入 | 🚧 计划中 |

---

## 🔶 Anthropic 接入

LLM Gateway 支持 Anthropic Claude 模型，使用 Anthropic 消息 API 格式。

### 方式一：使用 Python Anthropic SDK

#### 安装依赖

```bash
pip install anthropic
```

#### 代码示例（自定义适配器）

```python
import anthropic
import requests

# Anthropic SDK 默认不支持自定义 base_url
# 建议直接使用 requests 或使用 OpenAI 格式

# 使用 OpenAI 兼容格式调用 Claude
response = requests.post(
    "http://your-gateway-host:8080/v1/chat/completions",
    headers={
        "Authorization": "Bearer your-gateway-api-key",
        "Content-Type": "application/json"
    },
    json={
        "model": "claude-3-5-sonnet-20241022",  # Claude 模型别名
        "messages": [
            {"role": "user", "content": "Hello, Claude!"}
        ]
    }
)

result = response.json()
print(result["choices"][0]["message"]["content"])
```

### 方式二：使用 cURL（Anthropic 格式）

```bash
curl http://your-gateway-host:8080/v1/messages \
  -H "Authorization: Bearer your-gateway-api-key" \
  -H "Content-Type: application/json" \
  -H "x-api-key: your-gateway-api-key" \
  -H "anthropic-version: 2023-06-01" \
  -d '{
    "model": "claude-3-5-sonnet-20241022",
    "max_tokens": 1024,
    "messages": [
      {"role": "user", "content": "Hello, Claude!"}
    ]
  }'
```

**注意**: LLM Gateway 会自动将 Anthropic 格式转换为 OpenAI 格式返回，建议统一使用 OpenAI 格式调用。

### 推荐方式：统一使用 OpenAI 格式

为了简化代码，我们推荐统一使用 OpenAI 格式调用所有模型：

```python
from openai import OpenAI

client = OpenAI(
    base_url="http://your-gateway-host:8080/v1",
    api_key="your-gateway-api-key"
)

# 调用 Claude 模型
response = client.chat.completions.create(
    model="claude-3-5-sonnet-20241022",
    messages=[
        {"role": "user", "content": "Hello, Claude!"}
    ]
)

print(response.choices[0].message.content)
```

---

## 🎯 高级功能

### 1. 流式响应（Server-Sent Events）

```python
from openai import OpenAI

client = OpenAI(
    base_url="http://your-gateway-host:8080/v1",
    api_key="your-gateway-api-key"
)

stream = client.chat.completions.create(
    model="gpt-4",
    messages=[{"role": "user", "content": "写一首关于春天的诗"}],
    stream=True  # 启用流式响应
)

for chunk in stream:
    if chunk.choices[0].delta.content is not None:
        print(chunk.choices[0].delta.content, end="")
```

### 2. 多轮对话

```python
messages = [
    {"role": "system", "content": "你是一个有帮助的助手。"},
    {"role": "user", "content": "我叫小明。"},
    {"role": "assistant", "content": "你好，小明！很高兴认识你。"},
    {"role": "user", "content": "你还记得我的名字吗？"}
]

response = client.chat.completions.create(
    model="gpt-4",
    messages=messages
)

print(response.choices[0].message.content)
```

### 3. 函数调用（Function Calling）

```python
tools = [
    {
        "type": "function",
        "function": {
            "name": "get_weather",
            "description": "获取指定城市的天气",
            "parameters": {
                "type": "object",
                "properties": {
                    "city": {
                        "type": "string",
                        "description": "城市名称"
                    }
                },
                "required": ["city"]
            }
        }
    }
]

response = client.chat.completions.create(
    model="gpt-4",
    messages=[{"role": "user", "content": "北京今天天气怎么样？"}],
    tools=tools
]

print(response.choices[0].message)
```

### 4. 设置参数

```python
response = client.chat.completions.create(
    model="gpt-4",
    messages=[{"role": "user", "content": "Hello!"}],
    
    # 常用参数
    temperature=0.7,        # 控制随机性 (0.0-2.0)
    max_tokens=150,         # 最大生成 token 数
    top_p=0.9,             # 核采样参数
    n=1,                   # 生成候选数量
    stop=["\n"],           # 停止序列
    
    # 高级参数
    presence_penalty=0.0,   # 存在惩罚 (-2.0-2.0)
    frequency_penalty=0.0,  # 频率惩罚 (-2.0-2.0)
)
```

---

## ⚠️ 错误处理

### 常见错误码

| HTTP 状态码 | 错误类型 | 说明 |
|------------|---------|------|
| 401 | `Unauthorized` | API 密钥无效或过期 |
| 429 | `RateLimitError` | 超过速率限制 |
| 500 | `InternalServerError` | 网关内部错误 |
| 503 | `ServiceUnavailable` | 上游服务不可用 |

### 错误处理示例

```python
from openai import OpenAI
from openai import AuthenticationError, RateLimitError, APIError

client = OpenAI(
    base_url="http://your-gateway-host:8080/v1",
    api_key="your-gateway-api-key"
)

try:
    response = client.chat.completions.create(
        model="gpt-4",
        messages=[{"role": "user", "content": "Hello!"}]
    )
    print(response.choices[0].message.content)
    
except AuthenticationError:
    print("❌ API 密钥无效，请检查您的密钥")
    
except RateLimitError:
    print("⏱️ 请求过于频繁，请稍后重试")
    
except APIError as e:
    print(f"❌ API 错误: {e}")
    
except Exception as e:
    print(f"❌ 未知错误: {e}")
```

---

## 💡 最佳实践

### 1. 密钥管理

❌ **不推荐**：硬编码密钥
```python
api_key = "lgw_sk_abc123..."  # 不要这样做
```

✅ **推荐**：使用环境变量
```python
import os

api_key = os.getenv("LLM_GATEWAY_API_KEY")
# 或使用 python-dotenv
from dotenv import load_dotenv
load_dotenv()
```

### 2. 重试机制

```python
import time
from openai import APIError

def chat_with_retry(messages, max_retries=3):
    for attempt in range(max_retries):
        try:
            response = client.chat.completions.create(
                model="gpt-4",
                messages=messages
            )
            return response.choices[0].message.content
        except APIError as e:
            if attempt < max_retries - 1:
                time.sleep(2 ** attempt)  # 指数退避
                continue
            raise
```

### 3. 超时设置

```python
response = client.chat.completions.create(
    model="gpt-4",
    messages=[{"role": "user", "content": "Hello!"}],
    timeout=30.0  # 30 秒超时
)
```

### 4. 成本监控

定期查看 **Logs** 页面，监控 token 使用和成本：
- 注意 `total_tokens` 和 `estimatedCost` 字段
- 合理设置 `max_tokens` 避免意外高额费用
- 使用较便宜的模型（如 gpt-3.5-turbo）进行测试

### 5. 模型选择建议

| 使用场景 | 推荐模型 | 原因 |
|---------|---------|------|
| 简单任务/测试 | `gpt-3.5-turbo` 或 `claude-3-5-haiku` | 成本低，速度快 |
| 复杂推理 | `gpt-4` 或 `claude-3-5-sonnet` | 能力强 |
| 代码生成 | `gpt-4` | 代码能力强 |
| 长文本处理 | `claude-3-5-sonnet` | 上下文窗口大 |

---

## ❓ 常见问题

### Q1: 如何切换不同的提供商？

**A**: 只需修改 `model` 参数为对应提供商渠道配置的模型别名：

```python
# 使用 OpenAI 模型
response = client.chat.completions.create(
    model="gpt-4",  # OpenAI 渠道的模型别名
    messages=[{"role": "user", "content": "Hello!"}]
)

# 使用 Anthropic 模型
response = client.chat.completions.create(
    model="claude-3-5-sonnet",  # Anthropic 渠道的模型别名
    messages=[{"role": "user", "content": "Hello!"}]
)
```

### Q2: 支持流式响应吗？

**A**: 完全支持！只需设置 `stream=True`：

```python
stream = client.chat.completions.create(
    model="gpt-4",
    messages=[{"role": "user", "content": "Tell me a story"}],
    stream=True
)

for chunk in stream:
    print(chunk.choices[0].delta.content or "", end="")
```

### Q3: 如何设置请求超时？

**A**: 在客户端初始化时设置：

```python
client = OpenAI(
    base_url="http://your-gateway-host:8080/v1",
    api_key="your-gateway-api-key",
    timeout=30.0  # 30 秒超时
)
```

### Q4: 速率限制是多少？

**A**: 
- 默认限制：每个 API 密钥 1000 RPM（每分钟请求数）
- 可在管理后台的 **API Keys** 页面为每个密钥单独配置

### Q5: 如何查看请求日志？

**A**: 
1. 访问管理后台
2. 进入 **Logs** 页面
3. 可筛选模型、渠道、时间范围
4. 查看详细的请求信息和成本

### Q6: 支持多轮对话吗？

**A**: 支持！在 `messages` 参数中传入完整对话历史：

```python
messages = [
    {"role": "system", "content": "你是一个有帮助的助手。"},
    {"role": "user", "content": "我叫小明。"},
    {"role": "assistant", "content": "你好，小明！"},
    {"role": "user", "content": "你还记得我的名字吗？"}
]

response = client.chat.completions.create(
    model="gpt-4",
    messages=messages  # 包含完整对话历史
)
```

### Q7: 如何处理长文本？

**A**: 
1. 使用支持长上下文的模型（如 `claude-3-5-sonnet`，支持 200K tokens）
2. 注意上下文窗口限制，必要时进行文本分段
3. 合理设置 `max_tokens` 参数

### Q8: API 密钥泄露了怎么办？

**A**: 
1. 立即在管理后台禁用该密钥
2. 生成新的 API 密钥
3. 更新应用中的密钥配置
4. 监控日志，检查是否有异常请求

---

## 📞 技术支持

如有问题或建议，请联系：

- 📧 邮件：support@llmgateway.com
- 📚 文档：`.docs/` 目录
- 🐛 问题反馈：GitHub Issues

---

## 📚 更多资源

- [OpenAI API 官方文档](https://platform.openai.com/docs/api-reference)
- [Anthropic Claude API 文档](https://docs.anthropic.com/claude/reference/)
- [Python OpenAI SDK](https://github.com/openai/openai-python)
- [LLM Gateway 架构文档](./02-system-architecture.md)

---

**最后更新**: 2025-01-18  
**文档版本**: 1.0
