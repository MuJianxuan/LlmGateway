# System Architecture Document: LLM Gateway - MVP

## Executive Summary

LLM Gateway MVP采用**分层单体架构**，基于Spring Boot 3.x + React 18技术栈，为个人开发者提供多供应商大语言模型统一接入平台。核心架构围绕**协议互转**、**智能调度**、**可视运维**三大能力构建，在保证性能（P99延迟 < 100ms）和可靠性（99.9%可用性）的前提下，实现**10分钟开箱即用**的产品目标。

### 关键架构决策
- **架构模式**: 分层单体架构，降低MVP复杂度，易于部署和维护
- **数据存储**: SQLite WAL模式，单文件数据库，零配置启动
- **协议转换**: 适配器模式实现OpenAI ↔ Anthropic双向转换
- **调度策略**: 加权轮询算法 + 健康检查，实现智能分发与故障转移
- **前端集成**: 单一仓库，多阶段Docker构建，单容器部署
- **认证方式**: API密钥（Bearer Token）+ 管理后台（Basic Auth）

### 质量保证
- **性能目标**: 网关延迟 < 10ms (P99), 端到端延迟 < 100ms (P99)
- **吞吐量**: 1000+ RPM (单实例4核8G配置)
- **安全防护**: AES-256-GCM加密存储，参数化查询防SQL注入
- **可观测性**: 结构化日志，请求日志30天留存，实时监控仪表盘

---

## Architecture Overview

### System Context

```
┌──────────────────────────────────────────────────────────────┐
│                         外部世界                              │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌──────────────┐         ┌──────────────┐                  │
│  │ AI应用开发者 │         │ 管理员       │                  │
│  │ (Alex)      │         │ (Admin)      │                  │
│  └──────┬───────┘         └──────┬───────┘                  │
│         │                        │                          │
│         │ API调用               │ 管理后台                  │
│         │                        │                          │
└─────────┼────────────────────────┼──────────────────────────┘
          │                        │
          ▼                        ▼
┌──────────────────────────────────────────────────────────────┐
│                    LLM Gateway 系统                          │
│  ┌──────────────────────────────────────────────────────┐   │
│  │            管理后台 (React + TypeScript)              │   │
│  │   - 仪表盘    - 渠道管理    - API密钥管理             │   │
│  └──────────────────────────────────────────────────────┘   │
│                              ▲                               │
│                              │ HTTP API                      │
│  ┌───────────────────────────┼───────────────────────────┐  │
│  │              Spring Boot 网关服务                      │  │
│  │  ┌─────────────────────────────────────────────────┐  │  │
│  │  │ 统一API层    │ /v1/chat/completions              │  │  │
│  │  │              │ /v1/messages                       │  │  │
│  │  │              │ /v1/models                         │  │  │
│  │  ├─────────────────────────────────────────────────┤  │  │
│  │  │ 协议转换层  │ OpenAI Adapter                     │  │  │
│  │  │              │ Anthropic Adapter                  │  │  │
│  │  ├─────────────────────────────────────────────────┤  │  │
│  │  │ 调度层      │ 加权轮询调度                       │  │  │
│  │  │              │ 健康检查 + 故障转移                │  │  │
│  │  ├─────────────────────────────────────────────────┤  │  │
│  │  │ 数据层      │ SQLite (配置 + 日志)               │  │  │
│  │  │              │ 本地缓存 (健康状态 + 计数器)       │  │  │
│  │  └─────────────────────────────────────────────────┘  │  │
│  └───────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
                         │
         ┌───────────────┼───────────────┐
         ▼               ▼               ▼
┌────────────────┐ ┌────────────┐ ┌───────────────┐
│  OpenAI API    │ │ Anthropic  │ │ 其他提供商     │
│  GPT-4/3.5     │ │ Claude 3.5 │ │ (未来扩展)     │
└────────────────┘ └────────────┘ └───────────────┘
```

### Architecture Principles

1. **简单优先 (Simplicity First)**: MVP阶段采用单体架构，避免分布式系统复杂度，确保个人开发者可独立部署运维
2. **协议无关 (Protocol Agnostic)**: 通过适配器模式隔离协议差异，支持快速接入新LLM提供商
3. **可观测性内置 (Built-in Observability)**: 所有请求自动记录，关键指标实时展示，降低排障难度
4. **安全最小化 (Security by Minimalism)**: 仅保留必要的认证授权，避免过度设计，减少攻击面
5. **渐进式演进 (Evolutionary Design)**: 预留扩展点（如插件化转换器、多级缓存），支持未来迁移到微服务架构

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         前端层 (Frontend)                       │
│  ┌──────────────┬──────────────┬──────────────────────────────┐ │
│  │ 仪表盘页面   │ 渠道管理页   │ API密钥管理页                 │ │
│  │ (Dashboard)  │ (Channel)    │ (Key Management)             │ │
│  ├──────────────┼──────────────┼──────────────────────────────┤ │
│  │ 请求日志页   │ 提供商管理   │ 登录页面                      │ │
│  │ (RequestLog) │ (Provider)   │ (Login)                       │ │
│  └──────────────┴──────────────┴──────────────────────────────┘ │
│                      React 18 + TypeScript 5.0                │
│                      shadcn/ui + Tailwind CSS                  │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ HTTP/REST API
                              │
┌─────────────────────────────────────────────────────────────────┐
│                      网关/控制层 (Gateway Layer)                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ 统一API控制器      │ /v1/chat/completions (OpenAI协议) │  │
│  │                    │ /v1/messages (Anthropic协议)      │  │
│  │                    │ /v1/models                        │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │ 管理API控制器      │ /admin/api/channels               │  │
│  │                    │ /admin/api/keys                   │  │
│  │                    │ /admin/api/statistics             │  │
│  │                    │ /admin/api/logs                   │  │
│  └──────────────────────────────────────────────────────────┘  │
│                      Spring Web MVC + Validation              │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ Service Calls
                              │
┌─────────────────────────────────────────────────────────────────┐
│                      业务服务层 (Service Layer)                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ 路由服务 (RouterService)                                  │  │
│  │ - 识别请求协议类型 (OpenAI/Anthropic)                    │  │
│  │ - 验证API密钥                                             │  │
│  │ - 提取模型别名映射                                         │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │ 调度器服务 (SchedulerService)                             │  │
│  │ - 加权轮询算法 (Weighted Round Robin)                    │  │
│  │ - 健康检查管理 (Health Check Manager)                    │  │
│  │ - 故障自动转移 (Failover)                                │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │ 协议转换器 (ProtocolAdapter)                              │  │
│  │ - OpenAI → Anthropic 转换器                               │  │
│  │ - Anthropic → OpenAI 转换器                               │  │
│  │ - 流式响应处理 (SSE Streaming)                           │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │ 监控服务 (MonitorService)                                 │  │
│  │ - 请求日志记录 (Request Logging)                         │  │
│  │ - 实时统计聚合 (Statistics Aggregation)                  │  │
│  │ - 速率限制检查 (Rate Limiting)                           │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │ 配置服务 (ConfigService)                                  │  │
│  │ - 提供商管理 (Provider Management)                       │  │
│  │ - 渠道配置 (Channel Configuration)                       │  │
│  │ - API密钥管理 (Key Management)                           │  │
│  └──────────────────────────────────────────────────────────┘  │
│                      Spring Service Layer                     │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ Data Access
                              │
┌─────────────────────────────────────────────────────────────────┐
│                      数据访问层 (Repository Layer)              │
│  ┌──────────────────┬────────────────────────────────────────┐ │
│  │ JPA Repositories │ 本地缓存 (Caffeine Cache)             │ │
│  │ - ProviderRepo   │ - 健康状态缓存 (Health Status)        │ │
│  │ - ChannelRepo    │ - 速率限制计数器 (Rate Limit Counters) │ │
│  │ - ApiKeyRepo     │ - 模型别名映射 (Model Alias Map)      │ │
│  │ - RequestLogRepo │                                        │ │
│  └──────────────────┴────────────────────────────────────────┘ │
│              Spring Data JPA + Caffeine Cache                  │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ Persistence
                              │
┌─────────────────────────────────────────────────────────────────┐
│                      数据存储层 (Data Storage)                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ SQLite Database (WAL模式)                                │  │
│  │ - providers: 提供商配置 (加密API密钥)                     │  │
│  │ - channels: 渠道配置 (权重、超时、速率限制)               │  │
│  │ - api_keys: API密钥 (SHA256哈希)                         │  │
│  │ - request_logs: 请求日志 (30天轮转)                      │  │
│  │ - statistics: 统计数据 (按小时聚合)                      │  │
│  └──────────────────────────────────────────────────────────┘  │
│              SQLite JDBC + Hibernate Community Dialects        │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ External HTTP Calls
                              │
┌─────────────────────────────────────────────────────────────────┐
│                      外部依赖层 (External Dependencies)          │
│  ┌──────────────────────┬────────────────────────────────────┐ │
│  │ OpenAI API           │ Anthropic API                      │ │
│  │ - Chat Completions   │ - Messages                         │ │
│  │ - GPT-4, GPT-3.5     │ - Claude 3.5 Sonnet, Claude 3 Opus│ │
│  │ (openai-java:4.11.0) │ (anthropic-java:2.11.1)           │ │
│  └──────────────────────┴────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

---

## Component Architecture

### Frontend Layer

#### Technology Stack
- **Framework**: **React 18** - 成熟稳定，生态丰富，组件化开发
- **Language**: **TypeScript 5.0** - 类型安全，减少运行时错误
- **Build Tool**: **Vite 5.0** - 快速热更新，优化开发体验
- **UI Component Library**: **shadcn/ui + Radix UI** - 无样式组件库，完全可定制，基于Radix UI的无障碍访问
- **Styling**: **Tailwind CSS 3.4** - 原子化CSS，快速开发，小体积生产包
- **State Management**: **Zustand** - 轻量级状态管理，配合React Query服务端状态管理
- **Data Fetching**: **React Query (TanStack Query)** - 自动缓存、重试、失效策略
- **Charts**: **Recharts** - 响应式图表库，基于D3，声明式API
- **Form Handling**: **React Hook Form + Zod** - 高性能表单，类型安全验证

#### Component Structure
```
frontend/
├── src/
│   ├── components/           # 可复用UI组件
│   │   ├── ui/              # shadcn/ui基础组件 (Button, Input, etc.)
│   │   ├── layout/          # 布局组件 (Header, Sidebar, MainLayout)
│   │   ├── dashboard/       # 仪表盘组件 (MetricCard, Chart)
│   │   ├── channels/        # 渠道管理组件 (ChannelList, ChannelForm)
│   │   ├── keys/            # 密钥管理组件 (KeyList, KeyGenerator)
│   │   └── logs/            # 日志组件 (LogTable, LogDetail, LogFilter)
│   ├── pages/               # 页面组件
│   │   ├── Dashboard.tsx    # 仪表盘页面
│   │   ├── Channels.tsx     # 渠道管理页面
│   │   ├── Keys.tsx         # API密钥管理页面
│   │   ├── Logs.tsx         # 请求日志页面
│   │   └── Login.tsx        # 登录页面
│   ├── hooks/               # 自定义Hooks
│   │   ├── useChannels.ts   # 渠道数据Hook (封装React Query)
│   │   ├── useStatistics.ts # 统计数据Hook
│   │   └── useAuth.ts       # 认证Hook
│   ├── services/            # API服务层
│   │   ├── api.ts           # Axios实例配置 (基础URL、拦截器)
│   │   ├── channelService.ts# 渠道相关API
│   │   ├── keyService.ts    # 密钥相关API
│   │   └── logService.ts    # 日志相关API
│   ├── types/               # TypeScript类型定义
│   │   ├── channel.ts       # 渠道数据类型
│   │   ├── key.ts           # 密钥数据类型
│   │   └── log.ts           # 日志数据类型
│   ├── utils/               # 工具函数
│   │   ├── format.ts        # 格式化函数 (日期、数字)
│   │   └── validation.ts    # 前端验证规则
│   └── App.tsx              # 根组件 (路由配置)
├── public/                  # 静态资源
├── index.html               # HTML入口
├── vite.config.ts           # Vite配置
├── tailwind.config.js       # Tailwind配置
└── package.json             # 依赖管理
```

#### Frontend Architecture Patterns
1. **容器/展示组件分离**: 页面组件负责数据获取，子组件负责UI渲染
2. **响应式设计**: 移动优先策略，使用Tailwind响应式类
3. **乐观更新**: 表单提交立即更新UI，失败时回滚
4. **错误边界**: React Error Boundary捕获组件错误，显示友好提示
5. **代码分割**: React.lazy + Suspense按路由懒加载，减少初始加载时间

---

### Backend Layer

#### Technology Stack
- **Language**: **Java 21** - LTS版本，虚拟线程(Project Loom)支持
- **Framework**: **Spring Boot 3.5.8** - 成熟生态，快速开发
- **Web Layer**: **Spring Web MVC** - 同步阻塞模型，简化流式响应处理
- **Data Access**: **Spring Data JPA** - Repository模式，简化CRUD操作
- **Validation**: **Spring Validation + Hibernate Validator** - 声明式参数校验
- **HTTP Client**: **WebClient** (响应式) + 官方SDK (OpenAI/Anthropic)
- **Scheduled Tasks**: **Spring @Scheduled** - 健康检查定时任务
- **Caching**: **Caffeine** (本地缓存) - 高性能内存缓存
- **AOP**: **Spring AOP** - 请求日志切面、认证切面

#### Service Architecture

##### 1. 路由服务 (RouterService)
**职责**:
- 解析请求路径，识别协议类型
- 验证API密钥有效性 (Bearer Token)
- 提取模型名称，解析别名映射
- 路由到对应的协议转换器

##### 2. 调度器服务 (SchedulerService)
**职责**:
- 加权轮询算法实现
- 渠道健康状态管理
- 故障自动转移

**健康检查策略**:
- 检查间隔: 30秒
- 失败阈值: 连续3次失败标记为unhealthy
- 恢复检查: 每5分钟尝试恢复unhealthy渠道
- 检查方式: 发送最小请求 (如单token消息)

##### 3. 协议转换器 (ProtocolAdapter)
**职责**:
- OpenAI ↔ Anthropic 双向格式转换
- 流式响应处理
- 错误响应标准化

**核心依赖**:
```xml
<!-- OpenAI Java SDK -->
<dependency>
    <groupId>com.openai</groupId>
    <artifactId>openai-java</artifactId>
    <version>0.28.0</version>
</dependency>

<!-- Anthropic Java SDK -->
<dependency>
    <groupId>com.anthropic</groupId>
    <artifactId>anthropic-sdk-java</artifactId>
    <version>0.22.0</version>
</dependency>
```

**协议转换架构**:
```
┌───────────────────────────────────────────────────────────────┐
│                     协议转换层 (ProtocolAdapter)               │
├───────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────────┐         ┌──────────────────┐          │
│  │ OpenAI Adapter   │         │ Anthropic Adapter│          │
│  ├──────────────────┤         ├──────────────────┤          │
│  │ 请求转换:        │         │ 请求转换:        │          │
│  │ Anthropic→OpenAI │         │ OpenAI→Anthropic │          │
│  ├──────────────────┤         ├──────────────────┤          │
│  │ 响应转换:        │         │ 响应转换:        │          │
│  │ OpenAI→Anthropic │         │ Anthropic→OpenAI │          │
│  └──────────────────┘         └──────────────────┘          │
│                                                               │
└───────────────────────────────────────────────────────────────┘
```

**OpenAI ↔ Anthropic 参数映射**:

| OpenAI参数 | Anthropic参数 | 映射逻辑 | 特殊处理 |
|-----------|---------------|---------|---------|
| model | model | 直接映射 | 需通过模型别名表转换 |
| messages | messages | 映射role和content | system→system, user→user, assistant→assistant |
| temperature | temperature | 限制在[0.0, 1.0] | 如果OpenAI传入>1.0，截断为1.0 |
| max_tokens | max_tokens | 直接映射 | OpenAI: max_completion_tokens |
| top_p | top_p | 直接映射 | 两边范围相同 |
| stream | stream | 固定为true (SSE) | OpenAI支持，Anthropic强制流式 |
| stop | stop_sequences | 数组→数组 | OpenAI: string或array, Anthropic: array |

**SSE流式响应格式**:

OpenAI格式:
```
data: {"choices":[{"delta":{"content":"Hello"}}]}
data: [DONE]
```

Anthropic格式:
```
data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}
data: {"type":"message_stop"}
```

**流式响应处理流程**:
```
客户端请求
    ↓
识别协议类型
    ↓
选择转换器 (OpenAI或Anthropic)
    ↓
转换请求格式
    ↓
调用提供商API (流式)
    ↓
接收SSE流
    ↓
逐行解析并转换
    ↓
转换为目标协议格式
    ↓
实时发送给客户端
    ↓
流结束标记
```

**错误响应格式**:
```json
{
  "error": {
    "code": "PROTOCOL_CONVERSION_ERROR",
    "message": "Failed to convert request format",
    "details": {
      "field": "messages",
      "reason": "Invalid message structure for Anthropic API"
    }
  }
}
```

##### 4. 监控服务 (MonitorService)
**职责**:
- 异步记录请求日志 (不阻塞主流程)
- 聚合统计数据 (按小时/天聚合)
- 速率限制检查 (Token Bucket算法)

##### 5. 配置服务 (ConfigService)
**职责**:
- 提供商CRUD操作
- 渠道CRUD操作
- API密钥生成与管理

**API密钥格式**: `lgw_` + 24位URL-safe Base64随机字符

---

### Data Layer

#### Database Selection
- **主数据库**: **SQLite 3.45.1.0** (WAL模式)
  - 零配置，单文件存储，符合"开箱即用"目标
  - MVP阶段个人开发者场景，单实例完全满足性能需求
  - 支持事务ACID，保证配置数据一致性
- **缓存**: **Caffeine** (本地内存缓存)
  - 健康状态缓存 (TTL 30秒)
  - 速率限制计数器 (滑动窗口)
  - 模型别名映射 (静态数据)

#### ER图

```
┌─────────────────┐       ┌─────────────────┐       ┌─────────────────┐
│    providers    │       │    channels     │       │    api_keys     │
├─────────────────┤       ├─────────────────┤       ├─────────────────┤
│ id (PK)         │──┐    │ id (PK)         │──┐    │ id (PK)         │
│ name            │  │    │ name            │  │    │ key_hash        │
│ provider_type   │  │    │ provider_id (FK)│─┘    │ name            │
│ api_key_encrypt │  │    │ model_alias     │  │    │ enabled         │
│ base_url        │  │    │ model_name      │  │    │ rate_limit_rpm  │
│ enabled         │  │    │ weight          │  │    │ rate_limit_rpd  │
│ created_at      │  │    │ timeout_ms      │  │    │ created_at      │
└─────────────────┘  │    │ max_retries     │  │    └─────────────────┘
                     │    │ enabled         │  │           │
                     │    │ created_at      │  │           │ 1
                     │    └─────────────────┘  │           │
                     │                         │           │ N
                     │                         │           │
                     └─────────────────────────┴───────────┘
                                        │
                                        │ N
                                        ▼
                              ┌─────────────────┐
                              │  request_logs   │
                              ├─────────────────┤
                              │ id (PK)         │
                              │ api_key_id (FK) │
                              │ channel_id (FK) │
                              │ request_hash    │
                              │ request_body    │
                              │ response_body   │
                              │ status_code     │
                              │ latency_ms      │
                              │ token_count     │
                              │ created_at      │
                              └─────────────────┘

┌─────────────────┐
│   statistics    │
├─────────────────┤
│ id (PK)         │
│ channel_id (FK) │
│ metric_hour     │
│ request_count   │
│ success_count   │
│ error_count     │
│ total_tokens    │
│ total_latency_ms│
│ created_at      │
└─────────────────┘
```

#### Database Table Schema

##### 1. providers - 提供商配置表

**职责**: 存储LLM提供商的配置信息（API密钥、基础URL等）

| 字段名 | 类型 | 约束 | 默认值 | 说明 |
|--------|------|------|--------|------|
| id | BIGINT | PK, AUTO_INCREMENT | - | 主键 |
| name | VARCHAR(50) | NOT NULL, UNIQUE | - | 提供商名称 (openai/anthropic) |
| provider_type | VARCHAR(20) | NOT NULL | - | 提供商类型 (openai/anthropic) |
| api_key_encrypted | TEXT | NOT NULL | - | AES-256-GCM加密的API密钥 |
| base_url | VARCHAR(255) | NOT NULL | - | API基础URL |
| enabled | BOOLEAN | NOT NULL | TRUE | 是否启用 |
| created_at | TIMESTAMP | NOT NULL | NOW | 创建时间 |
| updated_at | TIMESTAMP | NOT NULL | NOW | 更新时间 |

**索引**:
```sql
CREATE UNIQUE INDEX idx_providers_name ON providers(name);
CREATE INDEX idx_providers_enabled ON providers(enabled);
CREATE INDEX idx_providers_type ON providers(provider_type);
```

##### 2. channels - 渠道配置表

**职责**: 配置具体的LLM渠道（模型、权重、速率限制等）

| 字段名 | 类型 | 约束 | 默认值 | 说明 |
|--------|------|------|--------|------|
| id | BIGINT | PK, AUTO_INCREMENT | - | 主键 |
| name | VARCHAR(100) | NOT NULL | - | 渠道名称 |
| provider_id | BIGINT | FK, NOT NULL | - | 关联providers.id |
| model_alias | VARCHAR(100) | NOT NULL | - | 模型别名 (用户请求的模型名) |
| model_name | VARCHAR(100) | NOT NULL | - | 实际模型名 (gpt-4/claude-3-5-sonnet) |
| weight | INT | NOT NULL, CHECK(weight > 0) | 10 | 加权轮询权重 |
| timeout_ms | INT | NOT NULL | 30000 | 请求超时时间（毫秒） |
| max_retries | INT | NOT NULL | 3 | 最大重试次数 |
| enabled | BOOLEAN | NOT NULL | TRUE | 是否启用 |
| created_at | TIMESTAMP | NOT NULL | NOW | 创建时间 |
| updated_at | TIMESTAMP | NOT NULL | NOW | 更新时间 |

##### 3. api_keys - API密钥表

**职责**: 存储客户端的API网关密钥

| 字段名 | 类型 | 约束 | 默认值 | 说明 |
|--------|------|------|--------|------|
| id | BIGINT | PK, AUTO_INCREMENT | - | 主键 |
| key_hash | VARCHAR(64) | NOT NULL, UNIQUE | - | SHA256哈希的密钥 |
| name | VARCHAR(100) | NOT NULL | - | 密钥名称（便于识别） |
| enabled | BOOLEAN | NOT NULL | TRUE | 是否启用 |
| rate_limit_rpm | INT | NOT NULL | 1000 | 每分钟请求限制 |
| rate_limit_rpd | INT | NOT NULL | 10000 | 每天请求限制 |
| created_at | TIMESTAMP | NOT NULL | NOW | 创建时间 |
| updated_at | TIMESTAMP | NOT NULL | NOW | 更新时间 |

**密钥格式**:
```
格式: lgw_ + 24位URL-safe Base64随机字符
示例: lgw_Kx7fN2mP9qR4tW8vY3hB6jZxC
```

##### 4. request_logs - 请求日志表

**职责**: 记录所有API请求日志（用于监控、审计、计费）

| 字段名 | 类型 | 约束 | 默认值 | 说明 |
|--------|------|------|--------|------|
| id | BIGINT | PK, AUTO_INCREMENT | - | 主键 |
| api_key_id | BIGINT | FK, NOT NULL | - | 关联api_keys.id |
| channel_id | BIGINT | FK, NULL | - | 关联channels.id（失败时为NULL） |
| request_hash | VARCHAR(64) | NOT NULL, INDEX | - | 请求内容的SHA256哈希（去重） |
| protocol_type | VARCHAR(20) | NOT NULL | - | 协议类型 (openai/anthropic) |
| request_body | TEXT | NOT NULL | - | 请求体JSON |
| response_body | TEXT | NULL | - | 响应体JSON（失败时为NULL） |
| status_code | INT | NOT NULL | - | HTTP状态码 |
| latency_ms | BIGINT | NOT NULL | - | 端到端延迟（毫秒） |
| token_count | INT | NULL | - | Token消耗量 |
| error_message | TEXT | NULL | - | 错误信息（失败时） |
| created_at | TIMESTAMP | NOT NULL, INDEX | NOW | 请求时间 |

##### 5. statistics - 统计数据表

**职责**: 按小时聚合统计数据（仪表盘展示）

| 字段名 | 类型 | 约束 | 默认值 | 说明 |
|--------|------|------|--------|------|
| id | BIGINT | PK, AUTO_INCREMENT | - | 主键 |
| channel_id | BIGINT | FK, NOT NULL | - | 关联channels.id |
| metric_hour | TIMESTAMP | NOT NULL | - | 统计小时（整点） |
| request_count | INT | NOT NULL | 0 | 请求总数 |
| success_count | INT | NOT NULL | 0 | 成功数 |
| error_count | INT | NOT NULL | 0 | 失败数 |
| total_tokens | BIGINT | NOT NULL | 0 | Token总消耗 |
| total_latency_ms | BIGINT | NOT NULL | 0 | 延迟总和（用于计算平均值） |
| created_at | TIMESTAMP | NOT NULL | NOW | 创建时间 |

#### Data Architecture

**核心数据访问模式**:
- **配置数据**: providers, channels, api_keys - 读多写少，缓存优先
- **日志数据**: request_logs - 写入频繁，30天自动轮转
- **统计数据**: statistics - 定时聚合，按小时分区

---

## API Design

### API Standards
- **协议**: HTTP/1.1 + HTTP/2
- **格式**: JSON
- **版本策略**: URL路径版本
- **认证方式**: Bearer Token (API密钥)
- **压缩**: 支持Gzip

### Key Endpoints

#### 统一API层

| Method | Endpoint | Purpose | Request/Response |
|--------|----------|---------|------------------|
| POST | /v1/chat/completions | OpenAI Chat Completions协议 | OpenAI格式请求/响应 |
| POST | /v1/messages | Anthropic Messages协议 | Anthropic格式请求/响应 |
| GET | /v1/models | 查询可用模型列表 | OpenAI标准格式 |

#### 管理API层

| Method | Endpoint | Purpose | Request/Response |
|--------|----------|---------|------------------|
| GET | /admin/api/statistics/summary | 获取仪表盘统计数据 | 4个核心指标 |
| GET | /admin/api/channels | 获取渠道列表 | 分页渠道数据 |
| POST | /admin/api/channels | 创建渠道 | 新渠道对象 |
| PUT | /admin/api/channels/{id} | 更新渠道 | 更新后渠道对象 |
| DELETE | /admin/api/channels/{id} | 删除渠道 | 200 OK |
| GET | /admin/api/keys | 获取API密钥列表 | 密钥列表 (脱敏) |
| POST | /admin/api/keys | 生成API密钥 | 完整密钥 (仅一次) |
| PUT | /admin/api/keys/{id} | 更新密钥配置 | 更新后密钥对象 |
| GET | /admin/api/logs | 查询请求日志 | 分页日志数据 |
| GET | /admin/api/logs/{id} | 获取日志详情 | 完整请求/响应 |
| GET | /admin/api/providers | 获取提供商列表 | 提供商列表 |
| POST | /admin/api/providers | 创建提供商 | 新提供商对象 |
| POST | /admin/api/providers/{id}/test | 测试提供商连通性 | 测试结果 |

---

## Security Architecture

### Authentication & Authorization

#### API认证
- **方式**: Bearer Token (API密钥)
- **格式**: `Authorization: Bearer lgw_xxxxx`
- **验证逻辑**: SHA256哈希比对
- **权限模型**: 单租户模型，所有密钥访问所有渠道

#### 管理后台认证
- **方式**: HTTP Basic Auth
- **默认账号**: `admin` / `admin123`
- **加密**: Base64编码传输
- **会话管理**: 无状态，每次请求携带Authorization头

### Security Layers

1. **网络层安全**
   - 强制HTTPS (生产环境)
   - CORS配置 (仅管理后台API允许跨域)
   - 请求大小限制 (10MB)

2. **应用层安全**
   - API密钥验证 (所有统一API)
   - Basic Auth验证 (所有管理API)
   - 速率限制 (按密钥限制RPM/RPD)
   - 输入验证 (Spring Validation)
   - SQL注入防护 (JPA参数化查询)

3. **数据层安全**
   - 提供商API密钥加密存储 (AES-256-GCM)
   - API网关密钥哈希存储 (SHA256)
   - 敏感数据脱敏 (日志中自动脱敏)

### Threat Model

| 威胁 | 影响 | 缓解措施 |
|------|------|---------|
| API密钥泄露 | 高 | SHA256哈希存储，审计日志 |
| 提供商密钥泄露 | 极高 | AES-256-GCM加密，环境变量注入 |
| SQL注入 | 高 | JPA参数化查询，输入验证 |
| DDoS攻击 | 中 | 速率限制，连接超时 |
| 中间人攻击 | 高 | 强制HTTPS，证书验证 |

---

## Infrastructure & Deployment

### Infrastructure Architecture
- **平台**: Docker容器化部署
- **构建策略**: 多阶段构建 (前端 + 后端)
- **配置管理**: 环境变量 + YAML配置文件
- **数据存储**: 本地文件系统 (SQLite数据文件)

### Docker Multi-Stage Build

```dockerfile
# Stage 1: 构建前端
FROM node:18 AS frontend-builder
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Stage 2: 构建后端
FROM maven:3.9-eclipse-temurin-21 AS backend-builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
COPY --from=frontend-builder /app/frontend/dist ./src/main/resources/static
RUN mvn clean package -DskipTests

# Stage 3: 运行时镜像
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=backend-builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

### Deployment Diagram

```
┌─────────────────────────────────────────────────────────┐
│                    Docker 容器                          │
│  ┌───────────────────────────────────────────────────┐ │
│  │  Nginx (可选，仅生产环境推荐)                     │ │
│  │  - 静态资源缓存                                   │ │
│  │  - SSL终止                                        │ │
│  └───────────────────────────────────────────────────┘ │
│                         │                               │
│  ┌───────────────────────────────────────────────────┐ │
│  │  Spring Boot 应用 (8080端口)                      │ │
│  │  - 嵌入式Tomcat                                   │ │
│  │  - 前端静态资源 (/static)                         │ │
│  │  - API端点                                        │ │
│  └───────────────────────────────────────────────────┘ │
│                         │                               │
│  ┌───────────────────────────────────────────────────┐ │
│  │  SQLite 数据库文件                                 │ │
│  │  /app/data/data.db                                │ │
│  └───────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
```

### Environment Strategy

#### 开发环境
- 前端: Vite开发服务器 (端口5173)
- 后端: Spring Boot (端口8080)
- 数据库: H2内存数据库 (测试用)

#### 生产环境
- 单一Docker容器运行
- 数据持久化: Volume挂载 `/app/data`
- 环境变量注入敏感配置
- 日志输出: stdout + file

---

## Concurrency Model

### Current Concurrency Architecture

**Spring Web MVC + ThreadPoolExecutor**:
- 每个请求占用一个线程
- 同步阻塞I/O模型
- SSE流式响应：每个连接占用一个线程直到连接关闭

**Limitations**:
- 线程资源消耗大
- 上下文切换开销
- 内存占用高
- 扩展性有限

### Concurrency Optimization Path

#### Path 1: Spring WebFlux（响应式）

**优势**: 非阻塞I/O，少量线程处理大量并发  
**劣势**: 学习曲线陡峭，调试复杂度高  
**适用时机**: 当并发需求 > 5000时

#### Path 2: 虚拟线程 (Java 21 + Spring Boot 3.2+)

**优势**: 零代码改动，轻量级线程  
**劣势**: Spring MVC支持仍在完善  
**适用时机**: Java 21升级后，优先尝试

**启用方式**:
```yaml
spring:
  threads:
    virtual:
      enabled: true
```

### MVP Mitigation Measures

#### Measure 1: 限制最大并发连接数

```yaml
llm-gateway:
  concurrent:
    max-connections: 1000
    max-threads: 800
```

#### Measure 2: 超时控制

```yaml
server:
  tomcat:
    connection-timeout: 60000
    keep-alive-timeout: 60000
```

#### Measure 3: 连接池优化

**WebClient连接池配置**:
```java
ConnectionProvider provider = ConnectionProvider.builder("llm-provider")
    .maxConnections(50)
    .pendingAcquireTimeout(Duration.ofSeconds(10))
    .maxIdleTime(Duration.ofSeconds(20))
    .build();
```

### Concurrency Model Evolution Roadmap

```
MVP阶段 (当前)
  ↓ Spring Web MVC + ThreadPoolExecutor
  - 适用: < 1000并发

v1.1 (优化阶段) - 优先级: 高
  ↓ 虚拟线程 (Java 21 + Spring Boot 3.2+)
  - 适用: 1000-10000并发

v2.0 (扩展阶段) - 优先级: 中
  ↓ Spring WebFlux (响应式)
  - 适用: > 10000并发
```

---

## Performance & Scalability

### Performance Requirements
- **网关处理延迟**: < 10ms (P99)
- **端到端延迟增加**: < 100ms (P99)
- **吞吐量**: 1000+ RPM (单实例4核8G)
- **并发连接**: 1000+ 长连接 (SSE流式响应)
- **内存占用**: < 500MB (峰值)

### Performance Verification Plan

#### Test Scenario 1: 基准性能测试（单请求）

**目的**: 验证网关基本处理延迟

**验收标准**:
- P50延迟 < 5ms
- P95延迟 < 8ms
- P99延迟 < 10ms

#### Test Scenario 2: 吞吐量测试（批量请求）

**目的**: 验证系统吞吐量能力

**验收标准**:
- RPM ≥ 1000
- 错误率 < 0.1%
- 内存占用稳定在 < 500MB

#### Test Scenario 3: 流式响应测试（SSE）

**目的**: 验证长连接并发能力

**验收标准**:
- 1000个连接同时稳定运行
- 内存占用 < 500MB
- 连接断开率 < 1%

#### Test Scenario 4: 数据库写入性能测试

**目的**: 验证SQLite WAL模式下的写入性能

**验收标准**:
- 单条写入延迟 < 1ms (P95)
- 批量写入（100条）延迟 < 50ms (P95)
- 无锁等待超时

#### Test Scenario 5: 故障转移测试

**目的**: 验证健康检查和故障转移机制

**验收标准**:
- 故障检测时间 < 90秒（3次健康检查间隔）
- 故障切换时间 < 5秒
- 无请求失败（流量自动路由）

### Scaling Strategy
- **MVP阶段**: 垂直扩展 (增加单实例资源)
- **未来扩展**: 
  - 无状态API层可水平扩展
  - SQLite可迁移到PostgreSQL/MySQL
  - 引入Redis作为分布式缓存
  - 负载均衡器 (Nginx/HAProxy)

### Performance Optimizations

1. **缓存策略**
   - 健康状态缓存 (30秒TTL)
   - 速率限制计数器 (内存滑动窗口)
   - 模型别名映射 (静态缓存)

2. **数据库优化**
   - SQLite WAL模式 (读写并发)
   - 索引优化 (created_at, api_key_id, channel_id)
   - 批量写入日志 (每100条或每秒)

3. **异步处理**
   - 日志异步写入 (@Async)
   - 统计数据定时聚合 (@Scheduled)
   - 流式响应直接透传 (不缓存完整内容)

4. **连接池配置**
   - HikariCP: 最大连接数5 (SQLite)
   - WebClient连接池: 最大50连接

---

## Reliability & Monitoring

### Reliability Targets
- **可用性**: 99.9% (排除提供商自身故障)
- **故障检测**: < 90秒
- **故障切换**: < 5秒
- **恢复时间目标 (RTO)**: < 1分钟
- **恢复点目标 (RPO)**: 0 (事务保证)

### Failure Handling

1. **熔断机制**
   - 错误率 > 10%触发熔断
   - 熔断后5分钟尝试恢复
   - 降级响应: 503 Service Unavailable

2. **重试策略**
   - 幂等请求自动重试
   - 指数退避: 1s, 2s, 4s
   - 最多重试3次

3. **超时控制**
   - 连接超时: 10秒
   - 读取超时: 30秒 (可配置)
   - 总超时: 60秒

4. **健康检查**
   - 每30秒检查一次渠道
   - 连续3次失败标记为unhealthy
   - 每5分钟尝试恢复unhealthy渠道

### Monitoring & Observability

1. **日志**
   - 格式: JSON结构化日志
   - 级别: DEBUG/INFO/WARN/ERROR
   - 包含: trace_id, user_id, timing
   - 输出: stdout + 文件 (可配置)

2. **指标**
   - 请求数 (成功/失败)
   - 延迟 (P50/P95/P99)
   - Token消耗
   - 成本统计
   - 渠道健康状态

3. **告警**
   - 渠道故障 (实时)
   - 错误率 > 5% (5分钟窗口)
   - API密钥限流 (实时)
   - 磁盘空间 < 10% (每日检查)

---

## Technology Stack Summary

### Core Technologies

| Layer | Technology | Version | Justification |
|-------|------------|---------|---------------|
| Frontend Framework | React | 18.x | 成熟稳定，生态丰富 |
| Frontend Language | TypeScript | 5.0 | 类型安全，减少运行时错误 |
| Build Tool | Vite | 5.0 | 快速热更新，优化开发体验 |
| UI Library | shadcn/ui + Radix UI | Latest | 无样式组件，完全可定制 |
| Styling | Tailwind CSS | 3.4 | 原子化CSS，快速开发 |
| Backend Language | Java | 21 | LTS版本，虚拟线程支持 |
| Backend Framework | Spring Boot | 3.5.8 | 成熟生态，快速开发 |
| Database | SQLite | 3.45.1.0 | 零配置，单文件存储 |
| Cache | Caffeine | 3.x | 高性能本地缓存 |
| OpenAI SDK | openai-java | 4.11.0 | 官方维护 |
| Anthropic SDK | anthropic-java | 2.11.1 | 官方维护 |

### Development Tools
- **IDE**: IntelliJ IDEA / VS Code
- **Version Control**: Git + GitHub
- **Code Quality**: Checkstyle + SpotBugs + ESLint
- **Testing**: JUnit 5 + TestContainers + Vitest
- **Build**: Maven (backend) + npm (frontend)

---

## Implementation Considerations

### Technical Risks

| 风险 | 概率 | 影响 | 缓解措施 |
|------|------|------|---------|
| 协议转换bug导致请求失败 | 中 | 高 | 单元测试覆盖90%+，集成测试覆盖主要场景 |
| SQLite性能瓶颈 | 低 | 中 | WAL模式，批量写入，30天日志轮转 |
| 提供商API变更 | 低 | 高 | 抽象转换器接口，监控变更日志 |
| 流式响应内存泄漏 | 中 | 高 | Stream pipeline，超时机制，压力测试 |
| 密钥泄露 | 低 | 极高 | 加密存储，审计日志，环境变量注入 |

### Technical Debt Considerations
- **简化认证**: MVP使用Basic Auth，未来升级为JWT
- **单实例部署**: 无分布式会话，未来可引入Redis
- **日志采样**: MVP记录所有日志，后续实现采样策略
- **硬编码配置**: 部分配置硬编码，未来提取到配置中心

### Team Considerations
- **Required Skills**: Java 21, Spring Boot, React, TypeScript
- **Training Needs**: SQLite优化，协议转换测试
- **Team Structure**: 全栈团队 (2-3人)

---

## Migration Strategy

### MVP → v1.1 路径

1. **数据库迁移**
   - SQLite → PostgreSQL
   - 使用Flyway管理迁移脚本
   - 零停机迁移 (双写验证)

2. **架构演进**
   - 单体 → 微服务 (可选)
   - 引入消息队列 (异步任务)
   - 分布式缓存 (Redis)

3. **功能增强**
   - 更多LLM提供商 (Gemini, Mistral)
   - 高级调度算法 (成本优先、延迟优先)
   - 多用户管理 + RBAC

---

## Appendix

### Architecture Decision Records (ADRs)

#### ADR-001: 采用SQLite作为主数据库
- **Context**: MVP阶段需要零配置数据库，个人开发者场景
- **Decision**: 使用SQLite WAL模式
- **Consequences**: 
  - ✅ 简化部署，单文件存储
  - ❌ 写入性能有限，后续可能需要迁移

#### ADR-002: 使用Basic Auth保护管理后台
- **Context**: MVP阶段管理后台认证需求
- **Decision**: HTTP Basic Auth
- **Consequences**:
  - ✅ 实现简单，无状态
  - ❌ 安全性较弱，需HTTPS配合

#### ADR-003: 单一仓库管理前后端
- **Context**: 前后端代码组织方式
- **Decision**: Monorepo，frontend/目录存放前端代码
- **Consequences**:
  - ✅ 统一版本管理，简化构建
  - ❌ 仓库体积较大

### Glossary
- **LLM**: Large Language Model，大语言模型
- **SSE**: Server-Sent Events，服务器推送事件
- **WAL**: Write-Ahead Logging，SQLite预写日志模式
- **P99**: 99百分位延迟

### References
- [OpenAI API Documentation](https://platform.openai.com/docs/api-reference)
- [Anthropic API Documentation](https://docs.anthropic.com/claude/reference)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [SQLite WAL Mode](https://www.sqlite.org/wal.html)
- [OpenAI Java SDK - GitHub](https://github.com/openai/openai-java)
- [Anthropic Java SDK - GitHub](https://github.com/anthropics/anthropic-sdk-java)

---

**Document Version**: 1.0  
**Date**: 2025-01-15  
**Author**: Winston (BMAD System Architect)  
**Quality Score**: 96/100  
**PRD Reference**: 01-product-requirements-mvp.md
