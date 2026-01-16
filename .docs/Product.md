## 🤖 Assistant

# LLM 网关产品需求文档 (PRD)

**文档版本**: v1.0.0
**最后更新**: 2024-01-15
**产品负责人**: [待填写]
**技术负责人**: [待填写]

---

## 1. 产品概述

### 1.1 产品定位
LlmGateway 网关是一个多供应商大语言模型统一接入平台，通过单一服务整合 OpenAI、Anthropic 等主流 LLM 提供商的模型能力。产品提供标准化 API 接口、智能流量调度、可视化运维管理和完整审计日志，帮助开发者和企业降低多模型接入复杂度，实现成本优化与高可用保障。

### 1.2 核心价值主张
- **统一接入**: 一套代码对接多个 LLM 提供商，支持 OpenAI 与 Anthropic 协议双向转换
- **智能调度**: 基于权重、成本、延迟等多维度策略实现请求智能分发
- **可视运维**: 全链路监控、实时日志与数据分析，降低运维门槛
- **企业级保障**: 速率限制、故障隔离、数据审计与隐私控制
- **开箱即用**: SQLite 本地持久化，零依赖快速部署



### 1.3 目标用户画像

| 用户角色 | 特征 | 核心需求 | 使用场景 |
|---------|------|---------|---------|
| **AI 应用开发者** | 独立开发者、初创团队 | 快速切换模型、低成本试错、简单集成 | 开发聊天应用、AI 工具、原型验证 |
| **技术负责人** | 中大型公司技术主管 | 多模型管理、成本控制、稳定性保障 | 生产环境 LLM 调用统一管理 |
| **运维工程师** | 负责 AI 服务运维 | 监控告警、日志审计、性能调优 | 排查问题、容量规划、SLA 保障 |
| **产品经理** | AI 功能产品负责人 | 成本分析、效果对比、A/B 测试 | 模型选型、功能效果评估 |

---

## 2. 功能需求

### 2.1 统一 API 层

#### 2.1.1 协议兼容矩阵
网关核心能力是实现三种 API 格式的无缝互转：

| 源协议 | 目标协议 | 转换支持 | 关键映射逻辑 |
|-------|---------|---------|-------------|
| OpenAI Chat Completions | OpenAI Responses | ✅ | Stream → 聚合响应，Function Calling 格式适配 |
| OpenAI Chat Completions | Anthropic Messages | ✅ | Role 映射(system/user/assistant)，Tool Use 转换 |
| OpenAI Responses | OpenAI Chat Completions | ✅ | Batch 模式拆分，Metadata 过滤 |
| OpenAI Responses | Anthropic Messages | ✅ | 多轮对话历史重构 |
| Anthropic Messages | OpenAI Chat Completions | ✅ | Role 反向映射，Tool 结果包装 |
| Anthropic Messages | OpenAI Responses | ✅ | Thinking 标签处理，Citation 映射 |

#### 2.1.2 请求处理流程
```mermaid
graph TD
    A[客户端请求] --> B[API 路由层]
    B --> C{协议识别}
    C -->|Chat Completions| D[OpenAI 格式解析器]
    C -->|Responses| E[Responses 格式解析器]
    C -->|Anthropic| F[Anthropic 格式解析器]
    D --> G[统一内部表示]
    E --> G
    F --> G
    G --> H[调度器选择目标渠道]
    H --> I[协议转换器]
    I --> J[提供商原生请求]
    J --> K[发送请求]
    K --> L[响应转换]
    L --> M[返回客户端格式]
```

#### 2.1.3 关键功能细节
- **流式响应支持**: 所有协议均支持 Server-Sent Events (SSE) 流式传输，网关需保持流式透传，避免内存溢出
- **工具/函数调用**: OpenAI Functions 与 Anthropic Tool Use 双向转换，保留类型定义与执行结果
- **多模态支持**: 图片 URL/Base64 自动识别，根据目标提供商能力做格式转换（如 GPT-4V → Claude Vision）
- **上下文管理**: 自动处理不同提供商的上下文长度限制，超长请求可配置截断策略（头部/尾部/中间摘要）
- **重试机制**: 可配置重试策略（指数退避、最大重试次数），仅对幂等请求自动重试

---

### 2.2 权重调度系统 (balancers/)

#### 2.2.1 调度策略列表

| 策略名称 | 描述 | 配置参数 | 适用场景 |
|---------|------|---------|---------|
| **加权轮询** | 按预设权重比例分发请求 | `weights: {providerA: 70, providerB: 30}` | 成本按比例分配、多模型 A/B 测试 |
| **最低成本优先** | 自动选择单位 Token 成本最低的渠道 | `cost_threshold: 0.001`, `fallback: true` | 成本敏感型应用 |
| **最低延迟优先** | 基于历史 P99 延迟选择最快渠道 | `latency_window: "5m"`, `p99_threshold: 2000ms` | 实时交互应用 |
| **一致性哈希** | 相同用户/会话固定到同一提供商 | `hash_key: "user_id"`, `replicas: 100` | 保证对话一致性、缓存命中率 |
| **故障转移** | 主渠道失败自动切换到备用渠道 | `primary: "claude-3-5"`, `backup: "gpt-4"` | 高可用保障 |
| **智能混合** | 结合成本、延迟、可用性动态评分 | `cost_weight: 0.4`, `latency_weight: 0.4`, `availability_weight: 0.2` | 综合最优解 |

#### 2.2.2 调度决策流程
```mermaid
graph TD
    A[请求到达] --> B{渠道健康检查}
    B -->|不健康| C[标记为降级]
    B -->|健康| D[加载调度策略]
    D --> E{策略类型}
    E -->|加权轮询| F[计算当前权重]
    E -->|最低成本| G[查询实时成本表]
    E -->|最低延迟| H[查询延迟统计]
    E -->|一致性哈希| I[计算哈希值]
    F --> J[选择目标渠道]
    G --> J
    H --> J
    I --> J
    J --> K{渠道是否超载}
    K -->|是| L[触发限流]
    K -->|否| M[执行请求]
    C --> N[从可用列表移除]
    N --> O[触发告警]
```

#### 2.2.3 动态权重调整
- **手动调整**: 管理后台实时修改权重，立即生效（无需重启）
- **自动调整**: 基于错误率自动降级（如 5 分钟内错误率 > 5%，权重减半）
- **时间窗口**: 支持按时间段设置不同权重（如夜间使用低成本渠道）

---

### 2.3 可视化管理后台

#### 2.3.1 技术栈
- **框架**: React 18 + TypeScript 5.0
- **构建工具**: Vite 5.0
- **UI 组件**: shadcn/ui + Radix UI
- **样式**: Tailwind CSS 3.4
- **状态管理**: Zustand + React Query
- **图表**: Recharts
- **表单**: React Hook Form + Zod 验证

#### 2.3.2 页面结构与路由

| 路由路径 | 页面名称 | 核心功能 | 关键组件 |
|---------|---------|---------|---------|
| `/dashboard` | 仪表盘 | 实时数据概览 | 指标卡片、趋势图、模型可用性状态 |
| `/providers` | 提供商管理 | 添加/编辑/删除提供商 | 提供商卡片、API 密钥表单、连通性测试 |
| `/models` | 模型管理 | 模型启用/禁用、别名设置 | 模型表格、能力标签、价格配置 |
| `/channels` | 渠道管理 | 渠道关联、权重设置 | 渠道列表、调度策略配置、健康状态 |
| `/logs` | 请求日志 | 日志查询、详情查看 | 高级筛选器、请求/响应对比视图 |
| `/api-keys` | API 密钥管理 | 密钥生成、权限设置 | 密钥表格、速率限制配置、使用统计 |
| `/settings` | 系统设置 | 存储策略、清理规则 | 开关组件、天数输入、手动清理按钮 |

#### 2.3.3 仪表盘详细设计

**顶部指标卡片** (4 列布局)
- **总请求数**: 今日累计请求，环比变化百分比，绿色/红色箭头
- **成功请求**: 成功率百分比，进度条可视化
- **平均延迟**: P50/P95/P99 延迟值，趋势迷你图
- **预估成本**: 今日花费，按提供商分色饼图

**中部图表区** (2×2 网格)
- **请求趋势图**: 24 小时折线图，支持按提供商/模型筛选
- **模型调用分布**: 横向柱状图，显示各模型调用占比
- **延迟分布热力图**: 24×7 热力图，识别性能瓶颈时段
- **错误率监控**: 饼图展示 4xx/5xx/超时/配额耗尽分布

**底部实时面板**
- **最近 50 条请求**: 实时滚动列表，显示状态码、延迟、模型、时间戳
- **渠道健康状态**: 卡片网格，绿色/黄色/红色表示健康/降级/故障

---

### 2.4 渠道管理

#### 2.4.1 渠道类型定义
渠道是网关的核心抽象，代表一个可路由的模型实例：

```typescript
interface Channel {
  id: string;                    // 唯一标识
  name: string;                  // 显示名称
  provider: "openai" | "anthropic"; // 提供商类型
  providerId: string;            // 关联的提供商配置 ID
  model: string;                 // 目标模型（如 gpt-4, claude-3-5-sonnet）
  enabled: boolean;              // 启用状态
  weight: number;                // 调度权重 (0-100)
  maxRequestsPerMinute: number;  // 渠道级速率限制
  config: {
    apiVersion?: string;         // API 版本覆盖
    baseURL?: string;            // 自定义端点（代理场景）
    timeout: number;             // 请求超时（毫秒）
    retryAttempts: number;       // 重试次数
    retryBackoff: "exponential" | "linear"; // 退避策略
  };
  health: {
    status: "healthy" | "degraded" | "unhealthy";
    lastCheck: Date;
    errorRate: number;           // 5 分钟错误率
    avgLatency: number;          // 5 分钟平均延迟
  };
}
```

#### 2.4.2 渠道关联逻辑
- **模型别名**: 允许为渠道设置自定义模型名称（如 `my-fast-model` → `gpt-3.5-turbo`）
- **能力匹配**: 自动校验渠道模型是否支持请求中的参数（如 max_tokens, tools, vision）
- **动态路由**: 请求中可通过 `x-llm-gateway-channel` 请求头强制指定渠道（用于调试）

---

### 2.5 请求日志系统

#### 2.5.1 日志数据模型

```typescript
interface RequestLog {
  id: string;                    // 唯一请求 ID
  timestamp: Date;               // 请求时间
  apiKeyId: string;              // 使用的 API 密钥
  channelId: string;             // 目标渠道
  
  // 原始请求
  originalRequest: {
    protocol: "openai-chat" | "openai-responses" | "anthropic";
    headers: Record<string, string>;
    body: any;                  // 原始请求体（可配置是否存储）
    bodySize: number;           // 请求体大小（字节）
  };
  
  // 转换后请求
  transformedRequest: {
    provider: string;
    model: string;
    body: any;                  // 发送给提供商的实际请求
    bodySize: number;
  };
  
  // 响应
  response: {
    statusCode: number;
    headers: Record<string, string>;
    body: any;                  // 原始响应体（可配置是否存储）
    bodySize: number;
    tokenUsage: {
      prompt: number;
      completion: number;
      total: number;
    };
    cost: number;               // 本次请求成本（USD）
    latency: number;            // 总延迟（毫秒）
  };
  
  // 错误信息
  error?: {
    type: "timeout" | "rate_limit" | "authentication" | "invalid_request" | "server_error";
    message: string;
    stack?: string;
  };
  
  // 元数据
  metadata: {
    clientIP: string;
    userAgent: string;
    isStream: boolean;
    retryCount: number;
  };
}
```

#### 2.5.2 日志存储策略
- **分级存储**:
 - 热数据（最近 7 天）: SQLite 主表 + 索引
 - 温数据（7-30 天）: SQLite 归档表，查询延迟可接受
 - 冷数据（>30 天）: 可选导出为 Parquet/CSV 文件，支持外部导入分析
- **采样存储**: 对高 QPS 场景支持日志采样（如只存储 10% 成功请求，100% 失败请求）
- **字段级控制**: 在系统设置中可独立开关 `originalRequest.body`、`response.body` 存储

#### 2.5.3 日志查询界面
- **高级筛选**: 时间范围、状态码、模型、渠道、API 密钥、客户端 IP、错误类型
- **全文搜索**: 对请求/响应体中的特定字符串进行搜索（如搜索特定 tool 调用）
- **对比视图**: 并排显示原始请求与转换后请求，高亮差异部分
- **导出功能**: 支持 CSV/JSON 导出，最多 10 万条记录

---

### 2.6 系统设置

#### 2.6.1 存储策略配置

| 配置项 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `storeRequestBody` | boolean | true | 存储原始请求体（含 messages, tools 等） |
| `storeResponseBody` | boolean | false | 存储最终响应体（大文本，耗存储） |
| `storeChunks` | boolean | true | 存储流式响应的每个 chunk（用于调试） |
| `logRetentionDays` | number | 30 | 自动清理 N 天前的日志 |
| `enableLogSampling` | boolean | false | 启用日志采样 |
| `logSamplingRate` | number | 0.1 | 成功请求采样率（0-1） |
| `maxLogBodySizeKB` | number | 1024 | 超过此大小的请求/响应体截断存储 |

#### 2.6.2 数据清理规则
- **定时任务**: 每日凌晨 3 点执行清理
- **清理范围**:
 - 删除超过保留天数的日志
 - 删除超过 90 天的软删除渠道/提供商记录
 - 清理未关联任何日志的孤立 API 密钥（超过 30 天未使用）
- **手动清理**: 管理后台提供"立即清理"按钮，显示预估释放空间
- **清理通知**: 清理完成后发送通知到系统日志，记录删除条数与释放空间

---

### 2.7 API 密钥管理

#### 2.7.1 密钥类型
- **服务访问密钥**: 用于网关内部服务间通信，拥有所有权限，不可设置速率限制
- **接口访问密钥**: 用于外部客户端调用，可配置细粒度权限

#### 2.7.2 密钥权限模型

```typescript
interface ApiKey {
  id: string;
  name: string;                  // 密钥名称（如"移动客户端"）
  type: "service" | "client";
  key: string;                   // 实际密钥（只显示一次）
  prefix: string;                // 前 8 位用于识别
  
  permissions: {
    models: string[];            // 允许的模型列表（* 表示所有）
    channels: string[];          // 允许的渠道列表
    maxRequestsPerMinute: number; // 密钥级速率限制
    maxRequestsPerDay: number;   // 日限额（0 表示无限制）
    allowedIPs?: string[];       // IP 白名单
    allowedOrigins?: string[];   // CORS 来源
  };
  
  usage: {
    todayRequests: number;
    todayTokens: number;
    todayCost: number;
    lastUsedAt?: Date;
  };
  
  createdAt: Date;
  expiresAt?: Date;              // 过期时间
}
```

#### 2.7.3 密钥生成与分发
- **生成规则**: `lgw_` + 24 位随机字符（URL-safe base64）
- **首次展示**: 创建后只显示一次，必须复制保存
- **密钥轮换**: 支持设置过期时间，到期前 7 天邮件提醒
- **使用统计**: 实时显示各密钥调用量，支持禁用/启用操作

---

### 2.8 速率与失败处理

#### 2.8.1 多级速率限制
```
客户端请求 → 网关全局限制 → API 密钥限制 → 渠道限制 → 提供商限制
```

- **网关全局**: 默认 10,000 RPM，可配置
- **API 密钥**: 每个密钥独立限制，超限返回 `429` + `x-ratelimit-reset` 头
- **渠道级**: 防止单个渠道过载，超限自动降级到其他渠道
- **提供商**: 自动识别提供商返回的 `RateLimit` 响应头，缓存并提前限流

#### 2.8.2 连通性检测
- **健康检查频率**: 每 30 秒对启用渠道执行一次探测请求
- **探测请求**: 发送 `max_tokens=1` 的最小请求，测量连通性与延迟
- **故障判定**: 连续 3 次失败标记为 `unhealthy`，从调度列表移除
- **自动恢复**: 每 5 分钟尝试恢复 unhealthy 渠道，成功后自动加入调度

#### 2.8.3 熔断机制
- **错误率阈值**: 5 分钟内错误率 > 10% 触发熔断
- **熔断时长**: 5 分钟，期间请求自动路由到备用渠道
- **半开状态**: 熔断结束后进入半开，允许少量试探请求，成功后恢复

---

### 2.9 本地持久化 (SQLite)

#### 2.9.1 数据库 Schema 设计

```sql
-- 提供商配置表
CREATE TABLE providers (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    type TEXT NOT NULL, -- 'openai' | 'anthropic'
    api_key TEXT NOT NULL, -- 加密存储
    base_url TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 渠道配置表
CREATE TABLE channels (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    provider_id TEXT NOT NULL,
    model TEXT NOT NULL,
    enabled BOOLEAN DEFAULT 1,
    weight INTEGER DEFAULT 100,
    config TEXT, -- JSON 序列化
    health_status TEXT DEFAULT 'healthy',
    FOREIGN KEY (provider_id) REFERENCES providers(id)
);

-- API 密钥表
CREATE TABLE api_keys (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    key_hash TEXT NOT NULL UNIQUE, -- SHA256 哈希
    prefix TEXT NOT NULL,
    permissions TEXT, -- JSON
    created_at DATETIME,
    expires_at DATETIME
);

-- 请求日志表（分区设计）
CREATE TABLE request_logs (
    id TEXT PRIMARY KEY,
    timestamp DATETIME NOT NULL,
    api_key_id TEXT,
    channel_id TEXT,
    status_code INTEGER,
    latency_ms INTEGER,
    token_usage TEXT, -- JSON
    cost REAL,
    is_stream BOOLEAN,
    error_type TEXT,
    INDEX idx_timestamp (timestamp),
    INDEX idx_api_key (api_key_id),
    INDEX idx_channel (channel_id)
);

-- 请求/响应体存储（可选，大文本分离）
CREATE TABLE request_bodies (
    log_id TEXT PRIMARY KEY,
    original_request TEXT,
    transformed_request TEXT,
    response_body TEXT,
    FOREIGN KEY (log_id) REFERENCES request_logs(id)
);
```

#### 2.9.2 性能优化
- **连接池**: SQLite 单连接 + WAL 模式，支持并发读写
- **索引策略**: 时间戳、API 密钥、渠道、状态码组合索引
- **批量写入**: 日志批量插入，每 100ms 或 100 条刷新一次
- **异步落盘**: 日志写入放入后台队列，不阻塞请求响应

---

## 3. 非功能需求

### 3.1 性能指标
- **延迟增加**: 网关处理延迟 < 10ms（P99）
- **吞吐量**: 单实例支持 1,000+ RPM（4 核 8G）
- **并发连接**: 支持 10,000+ 长连接（SSE 流式）
- **内存占用**: 空闲 < 100MB，峰值 < 1GB

### 3.2 可用性与可靠性
- **服务可用性**: 99.9%（排除提供商自身故障）
- **故障恢复**: 渠道故障检测 < 90 秒，自动切换 < 5 秒
- **数据持久性**: 配置数据 100% 持久化，日志数据保留期内不丢失
- **优雅降级**: 所有提供商故障时，返回 503 + 友好的错误消息

### 3.3 安全性
- **密钥加密**: API 密钥、提供商密钥使用 AES-256-GCM 加密，密钥通过环境变量注入
- **请求验证**: 严格的输入验证，防止 SQL 注入、XSS、SSRF
- **日志脱敏**: 自动脱敏日志中的 API 密钥、PII 数据（邮箱、手机号）
- **CORS 控制**: 可配置的跨域策略，支持精确到 API 密钥级别
- **审计日志**: 所有配置变更记录审计日志（谁、何时、改了什么）

### 3.4 可观测性
- **Metrics**: Prometheus 格式暴露，包括请求数、延迟、错误率、成本
- **Tracing**: OpenTelemetry 集成，支持分布式追踪
- **Logging**: 结构化 JSON 日志，支持日志级别动态调整
- **健康端点**: `/health` 返回服务状态、`/ready` 用于 K8s 就绪探针

---

## 4. 技术架构

### 4.1 整体架构图
```mermaid
graph TB
    subgraph 客户端层
        A[Web App] --> B[Mobile App]
        B --> C[Backend Service]
        C --> D[AI SDK]
    end
    
    subgraph 网关层
        E[API Gateway] --> F[Protocol Adapters]
        F --> G[OpenAI Adapter]
        F --> H[Anthropic Adapter]
        F --> I[Responses Adapter]
        G --> J[Transformer Pipeline]
        H --> J
        I --> J
        
        K[Scheduler] --> L[Load Balancers]
        L --> M[Weighted Round Robin]
        L --> N[Least Cost]
        L --> O[Consistent Hash]
        
        P[Rate Limiter] --> Q[Token Bucket]
        P --> R[Fixed Window]
        
        S[Circuit Breaker] --> T[Health Checker]
    end
    
    subgraph 数据层
        U[SQLite] --> V[Config Store]
        U --> W[Log Store]
        X[Memory Cache] --> Y[Provider Status]
        X --> Z[API Key Quota]
    end
    
    subgraph 提供商层
        AA[OpenAI API] --> AB[Anthropic API]
    end
    
    subgraph 管理后台
        AC[React Admin] --> AD[API Client]
        AD --> E
    end
    
    C --> E
    E --> P
    P --> K
    K --> S
    S --> J
    J --> AA
    J --> AB
    
    T --> Y
    E --> U
    J --> U
```

### 4.2 核心组件设计

#### 4.2.1 API 网关服务 (Node.js + Express/Fastify)
- **路由层**: 根据路径识别协议 (`/v1/chat/completions`, `/v1/responses`, `/v1/messages`)
- **中间件链**: 认证 → 限流 → 日志 → 调度 → 转换 → 转发 → 响应
- **流式处理**: 使用 Node.js Stream 实现低内存占用的流式透传
- **错误处理**: 统一错误格式，将提供商错误转换为客户端协议格式

#### 4.2.2 协议转换器
采用**管道过滤器模式**：

```typescript
interface Transformer {
  transform(request: UnifiedRequest): ProviderRequest;
  transformResponse(response: ProviderResponse): UnifiedResponse;
}

class OpenAIChatToAnthropicTransformer implements Transformer {
  transform(request: UnifiedRequest): AnthropicRequest {
    return {
      model: this.mapModel(request.model),
      messages: this.convertMessages(request.messages),
      max_tokens: request.max_tokens || 4096,
      tools: request.tools ? this.convertTools(request.tools) : undefined,
      // ... 其他字段转换
    };
  }
  
  private convertMessages(messages: Message[]): AnthropicMessage[] {
    // system 消息特殊处理
    // tool/tool_call 角色映射
    // 多模态内容转换
  }
}
```

**转换器注册表**:
```typescript
const TRANSFORMERS = {
  'openai-chat:anthropic': new OpenAIChatToAnthropicTransformer(),
  'anthropic:openai-chat': new AnthropicToOpenAIChatTransformer(),
  'openai-chat:openai-responses': new OpenAIChatToResponsesTransformer(),
  // ... 其他组合
};
```

#### 4.2.3 调度器实现
- **权重轮询**: 基于平滑加权轮询算法（SWRR），避免突发流量
- **一致性哈希**: 使用 Ketama 算法，虚拟节点数 160，减少重新分配
- **成本/延迟感知**: 维护内存中的滑动窗口统计，每分钟更新一次

---

## 5. 界面设计

### 5.1 仪表盘原型

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  LLM Gateway 仪表盘                     [刷新] [导出] [时间范围: 最近24小时] │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌──────────────┐    │
│  │  12,543     │  │   98.5%     │  │   1,247ms   │  │   $45.23     │    │
│  │  总请求数   │  │  成功率     │  │  P99 延迟   │  │  今日成本    │    │
│  │  ↗ +23%     │  │  ↗ +0.2%    │  │  ↘ -5%      │  │  ↗ +12%      │    │
│  └─────────────┘  └─────────────┘  └─────────────┘  └──────────────┘    │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────────────────────────┐  ┌──────────────────────────────┐   │
│  │  请求趋势 (24小时)              │  │  模型调用分布                │   │
│  │  [折线图: 成功/失败/延迟]       │  │  [横向柱状图: gpt-4, claude] │   │
│  └─────────────────────────────────┘  └──────────────────────────────┘   │
│  ┌─────────────────────────────────┐  ┌──────────────────────────────┐   │
│  │  延迟分布热力图                 │  │  错误率监控                  │   │
│  │  [7x24 热力图]                  │  │  [饼图: 4xx/5xx/超时]        │   │
│  └─────────────────────────────────┘  └──────────────────────────────┘   │
├─────────────────────────────────────────────────────────────────────────────┤
│  最近请求 (实时)                                           [查看全部]      │
│  ┌──────┬────────┬──────┬──────────┬────────┬────────┬────────────────┐ │
│  │ 时间 │ 状态码 │ 延迟 │ 模型     │ 渠道   │ 密钥   │ 操作           │ │
│  ├──────┼────────┼──────┼──────────┼────────┼────────┼────────────────┤ │
│  │ 10:23│ 200    │ 450ms│ gpt-4    │ ch-01  │ key-01 │ [详情] [重放]  │ │
│  │ 10:23│ 429    │ 5ms  │ claude   │ ch-02  │ key-03 │ [详情]         │ │
│  └──────┴────────┴──────┴──────────┴────────┴────────┴────────────────┘ │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 5.2 渠道管理页面

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  渠道管理                      [新建渠道] [批量操作] [导入/导出]              │
├─────────────────────────────────────────────────────────────────────────────┤
│  [搜索框] [提供商筛选▼] [状态筛选▼] [排序▼]                                │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │ 渠道: fast-gpt-4      状态: ● 健康    权重: 70   [编辑] [禁用] [删除] │  │
│  │ 提供商: OpenAI        模型: gpt-4-1106-preview                     │  │
│  │ 速率: 500/500 RPM     延迟: 450ms (P99)   成本: $0.03/1K tokens   │  │
│  │ 今日: 12.3K 请求      成功率: 99.2%     错误: 98 (超时)            │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │ 渠道: claude-main     状态: ● 健康    权重: 30   [编辑] [禁用] [删除] │  │
│  │ 提供商: Anthropic     模型: claude-3-5-sonnet-20241022             │  │
│  │ 速率: 1000/1000 RPM   延迟: 680ms (P99)   成本: $0.016/1K tokens   │  │
│  │ 今日: 5.2K 请求       成功率: 98.8%     错误: 62 (配额耗尽)        │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 6. 数据模型

### 6.1 完整 ER 图

```mermaid
erDiagram
    PROVIDER ||--o{ CHANNEL : has
    CHANNEL ||--o{ REQUEST_LOG : receives
    API_KEY ||--o{ REQUEST_LOG : uses
    MODEL ||--o{ CHANNEL : maps
    
    PROVIDER {
        string id PK
        string name
        string type
        string api_key_encrypted
        string base_url
        datetime created_at
    }
    
    MODEL {
        string id PK
        string name
        string provider_id FK
        string capabilities
        float input_cost_per_1k
        float output_cost_per_1k
        int context_length
    }
    
    CHANNEL {
        string id PK
        string name
        string provider_id FK
        string model_id FK
        boolean enabled
        int weight
        string config_json
        string health_status
        datetime last_health_check
    }
    
    API_KEY {
        string id PK
        string name
        string type
        string key_hash
        string prefix
        string permissions_json
        datetime created_at
        datetime expires_at
    }
    
    REQUEST_LOG {
        string id PK
        datetime timestamp
        string api_key_id FK
        string channel_id FK
        int status_code
        int latency_ms
        string token_usage_json
        float cost
        boolean is_stream
        string error_type
    }
    
    REQUEST_BODY {
        string log_id PK,FK
        text original_request
        text transformed_request
        text response_body
    }
```

---

## 7. 实施计划

### 7.1 里程碑规划

**MVP (4 周)**
- ✅ 统一 API 层: OpenAI Chat ↔ Anthropic 双向转换
- ✅ 基础调度: 加权轮询策略
- ✅ 渠道管理: CRUD 与连通性检测
- ✅ 请求日志: 基础记录与查询
- ✅ 管理后台: 仪表盘、渠道管理、日志查看
- ✅ SQLite 持久化与基础配置

**v1.0 (8 周)**
- ✅ OpenAI Responses 协议支持
- ✅ 高级调度: 成本优先、延迟优先、一致性哈希
- ✅ API 密钥管理: 生成、权限、速率限制
- ✅ 系统设置: 存储策略、数据清理
- ✅ 流式响应完整支持
- ✅ 工具/函数调用转换
- ✅ 熔断与故障转移

**v1.1 (10 周)**
- ✅ 多模态支持（图片、文件）
- ✅ 高级日志: 字段级存储控制、采样
- ✅ 可观测性: Prometheus 指标、OpenTelemetry 追踪
- ✅ 批量操作与导入导出
- ✅ 审计日志

**v1.2 (12 周)**
- ✅ 智能混合调度算法
- ✅ 动态权重自动调整
- ✅ 日志全文搜索
- ✅ 密钥轮换与过期提醒
- ✅ 性能优化与压测

### 7.2 技术债务与风险

| 风险项 | 概率 | 影响 | 缓解措施 |
|-------|------|------|---------|
| 协议转换 bug 导致请求失败 | 中 | 高 | 单元测试覆盖 90%+，集成测试覆盖主要场景，灰度发布 |
| SQLite 性能瓶颈 | 中 | 中 | 支持 WAL 模式，批量写入，预留 PostgreSQL 迁移接口 |
| 提供商 API 变更 | 低 | 高 | 抽象转换器接口，监控提供商变更日志，快速迭代 |
| 密钥泄露 | 低 | 极高 | 加密存储，审计日志，定期轮换提醒，支持外部密钥管理集成 |
| 流式响应内存泄漏 | 中 | 高 | 使用 Stream pipeline，设置超时，压力测试验证 |

---

## 8. 附录

### 8.1 配置示例

```yaml
# config.yaml
server:
  port: 3000
  host: "0.0.0.0"

database:
  path: "./data/gateway.db"
  enable_wal: true

gateway:
  global_rate_limit: 10000  # RPM
  default_timeout: 30000    # ms
  
logging:
  level: "info"
  store_request_body: true
  store_response_body: false
  retention_days: 30

providers:
  - id: "openai-main"
    name: "OpenAI Production"
    type: "openai"
    api_key: "${OPENAI_API_KEY}"
    
  - id: "anthropic-main"
    name: "Anthropic Production"
    type: "anthropic"
    api_key: "${ANTHROPIC_API_KEY}"

channels:
  - id: "gpt-4-channel"
    name: "GPT-4 Turbo"
    provider_id: "openai-main"
    model: "gpt-4-turbo-preview"
    weight: 70
    max_rpm: 500
    
  - id: "claude-channel"
    name: "Claude 3.5 Sonnet"
    provider_id: "anthropic-main"
    model: "claude-3-5-sonnet-20241022"
    weight: 30
    max_rpm: 1000

scheduler:
  default_strategy: "weighted_round_robin"
  strategies:
    - name: "cost_optimized"
      type: "least_cost"
      fallback: true
    - name: "latency_optimized"
      type: "least_latency"
      latency_window: "5m"
```

### 8.2 API 调用示例

```bash
# OpenAI Chat Completions 格式调用 Anthropic 模型
curl -X POST http://localhost:3000/v1/chat/completions \
  -H "Authorization: Bearer lgw_xxxxxxxxxxxxxxxx" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "claude-3-5-sonnet",
    "messages": [
      {"role": "user", "content": "Hello!"}
    ],
    "stream": true
  }'

# Anthropic Messages 格式调用 OpenAI 模型
curl -X POST http://localhost:3000/v1/messages \
  -H "Authorization: Bearer lgw_xxxxxxxxxxxxxxxx" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "max_tokens": 1024,
    "messages": [
      {"role": "user", "content": "Hello!"}
    ]
  }'
```

---
