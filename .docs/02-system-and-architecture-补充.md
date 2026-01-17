# 系统概述与架构图

**文档版本**: v1.0.0
**最后更新**: 2025-01-15
**文档类型**: 系统概述与架构图
**关联文档**: [产品需求MVP](01-product-requirements.md) | [系统架构MVP](02-system-architecture.md)

---

## 📋 文档说明

本文档为LLM Gateway项目的核心架构总览，面向以下读者：
- **技术决策者**: 了解项目整体架构和技术选型
- **开发者**: 快速理解系统结构和组件关系
- **运维人员**: 掌握部署架构和系统边界

---

## 1. 系统概述

### 1.1 项目定位

LLM Gateway是一个**面向个人开发者的多供应商大语言模型统一接入平台**，采用**分层单体架构**，基于Spring Boot 3.x + React 18技术栈构建。

**核心特性**:
- **开箱即用**: 10分钟内完成从下载到首次调用的全流程
- **统一接入**: 一套代码同时调用OpenAI和Anthropic模型，支持协议互转
- **智能调度**: 基于权重策略实现请求智能分发，优化成本与性能
- **可视运维**: 提供轻量级管理后台，降低配置和监控门槛

### 1.2 目标用户

**主要用户画像**: 独立开发者Alex

| 属性 | 描述 |
|------|------|
| **角色** | 独立全栈开发者 / 个人创业者 |
| **技术背景** | 3-5年开发经验，熟悉Java/JavaScript |
| **使用场景** | 开发AI应用，需要同时使用GPT-4和Claude模型 |
| **核心痛点** | 多模型接入复杂、成本控制困难、稳定性担忧、缺乏可视化管理 |

### 1.3 核心价值主张

| 价值维度 | 问题 | 解决方案 |
|---------|------|---------|
| **开发效率** | 每次对接新模型都要重新写适配代码 | 统一API接口，减少多模型对接代码量70%+ |
| **成本优化** | 无法在多个模型间智能调度 | 通过权重调度灵活控制模型使用比例，预期节省15-25%成本 |
| **稳定性保障** | 依赖单一提供商，故障时无备用方案 | 多渠道备份避免单点故障，自动故障转移 |
| **运维简化** | 没有可视化界面，只能看日志排查 | 可视化管理后台，监控、配置一体化 |

### 1.4 业务成功指标

| 指标类型 | 目标值 | 测量方式 |
|---------|--------|---------|
| **易用性** | 新用户从下载到成功调用 < 10分钟 | 用户测试 |
| **性能** | API响应延迟 < 100ms (P99) | 性能监控 |
| **可用性** | 系统稳定运行7天无重大bug | 运行监控 |
| **功能完整性** | 9个MVP功能100%可用 | 功能测试 |

---

## 2. 架构图

### 2.1 C4模型 - 系统上下文图 (Level 1)

```mermaid
C4Context
    title LLM Gateway - 系统上下文图

    Person(developer, "独立开发者 Alex", "使用LLM API构建AI应用")
    Person(admin, "管理员", "配置和监控系统")

    System(gateway, "LLM Gateway", "多供应商LLM统一接入平台\n- 协议转换\n- 智能调度\n- 可视管理")

    System_Ext(openai, "OpenAI API", "GPT-4, GPT-3.5")
    System_Ext(anthropic, "Anthropic API", "Claude 3.5, Claude 3 Opus")

    Rel(developer, gateway, "API调用\n- /v1/chat/completions\n- /v1/messages\n- /v1/models", "HTTPS")
    Rel(admin, gateway, "管理后台\n- 配置提供商\n- 管理渠道\n- 查看日志", "HTTPS")

    Rel(gateway, openai, "请求转发\n(OpenAI协议)", "HTTPS")
    Rel(gateway, anthropic, "请求转发\n(Anthropic协议)", "HTTPS")
```

**说明**:
- **独立开发者**通过统一的API调用不同LLM模型，无需关心底层提供商差异
- **管理员**通过Web管理后台配置提供商、渠道和API密钥
- **网关**负责协议转换、请求调度和监控记录
- **外部提供商**OpenAI和Anthropic作为实际LLM服务提供方

---

### 2.2 C4模型 - 容器图 (Level 2)

```mermaid
C4Container
    title LLM Gateway - 容器图

    Person(developer, "独立开发者 Alex")
    Person(admin, "管理员")

    System_Boundary(gateway_boundary, "LLM Gateway") {
        Container(web_app, "管理后台", "React 18 + TypeScript", "Web UI界面\n- 仪表盘\n- 渠道管理\n- 日志查询\n- 密钥管理")
        Container(api_gateway, "网关服务", "Spring Boot 3.5.8 + Java 21", "统一API层\n- 协议转换\n- 调度路由\n- 监控记录\n- 认证授权")
        ContainerDb(database, "SQLite数据库", "SQLite 3.45.1.0 (WAL模式)", "配置数据\n请求日志\n统计数据")
    }

    System_Ext(openai, "OpenAI API")
    System_Ext(anthropic, "Anthropic API")

    Rel(admin, web_app, "访问管理后台", "HTTPS")
    Rel(web_app, api_gateway, "REST API调用\n/admin/api/*", "HTTPS")
    Rel(developer, api_gateway, "API调用\n/v1/chat/completions\n/v1/messages\n/v1/models", "HTTPS")

    Rel(api_gateway, database, "JPA + JDBC", "TCP/IP")
    Rel(api_gateway, openai, "OpenAI SDK调用", "HTTPS")
    Rel(api_gateway, anthropic, "Anthropic SDK调用", "HTTPS")
```

**容器说明**:

| 容器 | 技术栈 | 职责 |
|------|--------|------|
| **管理后台** | React 18 + TypeScript + shadcn/ui | Web前端界面，提供可视化的配置和监控能力 |
| **网关服务** | Spring Boot 3.5.8 + Java 21 | 核心后端服务，处理API调用、协议转换、调度逻辑 |
| **SQLite数据库** | SQLite 3.45.1.0 (WAL模式) | 持久化存储提供商配置、渠道配置、请求日志和统计数据 |

---

### 2.3 C4模型 - 组件图 (Level 3)

```mermaid
graph TB
    subgraph "网关服务 Spring Boot"
        router["路由控制器<br/>Spring MVC"]
        scheduler["调度器<br/>加权轮询算法"]
        adapter_openai["OpenAI适配器<br/>ProtocolAdapter"]
        adapter_anthropic["Anthropic适配器<br/>ProtocolAdapter"]
        monitor["监控服务<br/>Spring Service"]
        config["配置服务<br/>Spring Service"]
        repo_layer["数据访问层<br/>JPA Repository + Caffeine Cache"]
    end

    web_app["管理后台<br/>React 18"]
    database[("SQLite数据库")]
    openai["OpenAI API"]
    anthropic["Anthropic API"]

    web_app -->|"/admin/api/*"| router
    router -->|"路由请求"| scheduler
    scheduler -->|"转换请求"| adapter_openai
    scheduler -->|"转换请求"| adapter_anthropic
    adapter_openai -->|"HTTPS"| openai
    adapter_anthropic -->|"HTTPS"| anthropic
    router -->|"记录请求"| monitor
    web_app -->|"配置API"| config
    config -->|"数据操作"| repo_layer
    repo_layer -->|"JDBC"| database

    style router fill:#fff3e0
    style scheduler fill:#fff3e0
    style adapter_openai fill:#fff3e0
    style adapter_anthropic fill:#fff3e0
    style monitor fill:#fff3e0
    style config fill:#fff3e0
    style repo_layer fill:#fff3e0
```

**核心组件职责**:

| 组件 | 职责 | 关键技术 |
|------|------|---------|
| **路由控制器** | 解析请求协议、验证API密钥、提取模型别名 | Spring MVC, Validation |
| **调度器** | 加权轮询分发、健康检查、故障转移 | 加权轮询算法, 定时任务 |
| **OpenAI适配器** | Anthropic协议→OpenAI协议转换 | openai-java SDK |
| **Anthropic适配器** | OpenAI协议→Anthropic协议转换 | anthropic-sdk-java |
| **监控服务** | 异步日志记录、统计聚合、速率限制 | Spring @Async, Caffeine |
| **配置服务** | 提供商、渠道、密钥的CRUD操作 | Spring Data JPA |
| **数据访问层** | 持久化操作、本地缓存 | JPA Repository, Caffeine |

---

### 2.4 高层架构图

```mermaid
graph TB
    subgraph "前端层 Frontend Layer"
        D[仪表盘 Dashboard]
        CH[渠道管理 Channels]
        KM[密钥管理 Keys]
        RL[请求日志 Logs]
    end

    subgraph "网关/控制层 Gateway Layer"
        API1["/v1/chat/completions<br/>(OpenAI协议)"]
        API2["/v1/messages<br/>(Anthropic协议)"]
        API3["/v1/models"]
        ADMIN["/admin/api/*<br/>(管理API)"]
    end

    subgraph "业务服务层 Service Layer"
        RS[路由服务<br/>RouterService]
        SS[调度器服务<br/>SchedulerService]
        PA[协议转换器<br/>ProtocolAdapter]
        MS[监控服务<br/>MonitorService]
        CS[配置服务<br/>ConfigService]
    end

    subgraph "数据访问层 Repository Layer"
        JPA[JPA Repositories]
        CACHE[Caffeine Cache<br/>健康状态/计数器/别名]
    end

    subgraph "数据存储层 Data Storage"
        DB[(SQLite Database<br/>WAL模式)]
    end

    subgraph "外部依赖层 External Dependencies"
        OAI[OpenAI API]
        ANT[Anthropic API]
    end

    D --> API3
    CH --> ADMIN
    KM --> ADMIN
    RL --> ADMIN

    API1 --> RS
    API2 --> RS
    API3 --> RS
    ADMIN --> CS

    RS --> SS
    RS --> MS

    SS --> PA
    PA --> OAI
    PA --> ANT

    SS --> CACHE
    MS --> JPA
    CS --> JPA

    JPA --> DB

    classDef frontend fill:#e1f5fe
    classDef gateway fill:#fff3e0
    classDef service fill:#f3e5f5
    classDef data fill:#e8f5e9
    classDef storage fill:#fce4ec
    classDef external fill:#f5f5f5

    class D,CH,KM,RL frontend
    class API1,API2,API3,ADMIN gateway
    class RS,SS,PA,MS,CS service
    class JPA,CACHE data
    class DB storage
    class OAI,ANT external
```

**架构分层说明**:

1. **前端层**: React 18 + TypeScript + shadcn/ui，提供可视化管理界面
2. **网关/控制层**: Spring MVC控制器，暴露RESTful API端点
3. **业务服务层**: 核心业务逻辑，包括路由、调度、转换、监控、配置
4. **数据访问层**: JPA Repository + Caffeine缓存，负责数据持久化和内存缓存
5. **数据存储层**: SQLite WAL模式数据库，零配置单文件存储
6. **外部依赖层**: OpenAI和Anthropic官方Java SDK

---

### 2.5 数据流图 - 典型请求处理流程

```mermaid
sequenceDiagram
    participant Dev as 独立开发者
    participant Gateway as 网关服务
    participant Router as 路由服务
    participant Scheduler as 调度器
    participant Adapter as 协议转换器
    participant LLM as LLM提供商

    Dev->>Gateway: POST /v1/chat/completions<br/>Authorization: Bearer lgw_xxx
    Gateway->>Router: 验证API密钥<br/>识别协议类型
    Router->>Router: 提取模型别名<br/>解析请求参数
    Router->>Scheduler: 路由请求<br/>(模型: gpt-4)
    Scheduler->>Scheduler: 加权轮询选择渠道<br/>检查健康状态
    Scheduler->>Adapter: 转换请求格式<br/>OpenAI → Anthropic
    Adapter->>LLM: 调用Claude API<br/>HTTPS请求
    LLM-->>Adapter: SSE流式响应
    Adapter->>Adapter: 逐行转换<br/>Anthropic → OpenAI格式
    Adapter-->>Gateway: SSE流式响应<br/>(OpenAI格式)
    Gateway-->>Dev: SSE流式响应<br/>返回给客户端

    Note over Gateway,LLM: 流式响应全程透传<br/>不缓存完整内容
```

**关键路径说明**:

1. **认证阶段**: 验证Bearer Token (API密钥SHA256哈希校验)
2. **路由阶段**: 识别协议类型、解析模型别名映射
3. **调度阶段**: 加权轮询选择渠道、排除unhealthy渠道
4. **转换阶段**: 协议格式转换（OpenAI ↔ Anthropic）
5. **流式阶段**: SSE逐行转换并透传，无全量缓存

---

### 2.6 健康检查流程图

```mermaid
stateDiagram-v2
    [*] --> 检查中: 定时任务触发<br/>(每30秒)
    检查中 --> 健康: 发送最小请求成功
    检查中 --> 不健康1: 第1次失败
    不健康1 --> 检查中: 第2次检查<br/>(立即重试)
    不健康1 --> 不健康2: 第2次失败
    不健康2 --> 检查中: 第3次检查<br/>(立即重试)
    不健康2 --> 不健康: 第3次失败
    健康 --> 检查中: 定时检查继续
    不健康 --> 恢复检查中: 5分钟后<br/>尝试恢复
    恢复检查中 --> 健康: 恢复成功
    恢复检查中 --> 不健康: 恢复失败<br/>等待下次尝试

    note right of 检查中
        检查方式：
        发送单token最小请求
        验证连通性
    end note

    note right of 不健康
        标记为unhealthy后
        从调度列表中移除
        不接受新请求
    end note
```

**健康检查策略**:
- **检查间隔**: 30秒
- **失败阈值**: 连续3次失败标记为unhealthy
- **恢复检查**: 每5分钟尝试恢复unhealthy渠道
- **检查方式**: 发送最小请求（单token消息）
- **影响范围**: unhealthy渠道自动从调度列表移除

---

### 2.7 协议转换映射表

| OpenAI参数 | Anthropic参数 | 映射逻辑 | 特殊处理 |
|-----------|---------------|---------|---------|
| `model` | `model` | 直接映射 | 需通过模型别名表转换 |
| `messages` | `messages` | 映射role和content | `system→system`, `user→user`, `assistant→assistant` |
| `temperature` | `temperature` | 限制在[0.0, 1.0] | 如果OpenAI传入>1.0，截断为1.0 |
| `max_tokens` | `max_tokens` | 直接映射 | OpenAI: `max_completion_tokens` |
| `top_p` | `top_p` | 直接映射 | 两边范围相同 |
| `stream` | `stream` | 固定为true (SSE) | OpenAI支持，Anthropic强制流式 |
| `stop` | `stop_sequences` | 数组→数组 | OpenAI: string或array, Anthropic: array |

**SSE流式响应格式对比**:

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

---

## 3. 技术栈总览

### 3.1 后端技术栈

| 类别 | 技术 | 版本 | 用途 |
|------|------|------|------|
| **语言** | Java | 21 | LTS版本，虚拟线程支持 |
| **框架** | Spring Boot | 3.5.8 | 应用框架 |
| **Web层** | Spring Web MVC | - | 同步阻塞模型 |
| **数据访问** | Spring Data JPA | - | Repository模式 |
| **验证** | Spring Validation | - | 参数校验 |
| **HTTP客户端** | WebClient + SDKs | - | 响应式HTTP + 官方SDK |
| **数据库** | SQLite | 3.45.1.0 | WAL模式，零配置 |
| **缓存** | Caffeine | - | 本地内存缓存 |
| **OpenAI SDK** | openai-java | 0.28.0 | OpenAI API集成 |
| **Anthropic SDK** | anthropic-sdk-java | 0.22.0 | Anthropic API集成 |

### 3.2 前端技术栈

| 类别 | 技术 | 版本 | 用途 |
|------|------|------|------|
| **框架** | React | 18 | UI框架 |
| **语言** | TypeScript | 5.0 | 类型安全 |
| **构建工具** | Vite | 5.0 | 快速开发构建 |
| **UI组件库** | shadcn/ui + Radix UI | - | 无样式组件 |
| **样式** | Tailwind CSS | 3.4 | 原子化CSS |
| **状态管理** | Zustand | - | 轻量状态管理 |
| **数据获取** | React Query | - | 服务端状态 |
| **图表** | Recharts | - | 数据可视化 |
| **表单** | React Hook Form + Zod | - | 表单验证 |

### 3.3 性能指标

| 指标 | 目标值 | 测量方式 |
|------|--------|---------|
| **网关处理延迟** | < 10ms (P99) | 从接收到转发的时间 |
| **端到端延迟增加** | < 100ms (P99) | 客户端感知的总延迟 |
| **吞吐量** | 1000+ RPM | 单实例4核8G配置 |
| **并发连接** | 1000+ 长连接 | SSE流式响应 |
| **内存占用** | < 500MB (峰值) | 生产环境监控 |

---

## 4. 架构原则与决策

### 4.1 核心架构原则

| 原则 | 说明 |
|------|------|
| **简单优先** | MVP阶段采用单体架构，避免分布式系统复杂度 |
| **协议无关** | 适配器模式隔离协议差异，支持快速接入新提供商 |
| **可观测性内置** | 所有请求自动记录，关键指标实时展示 |
| **安全最小化** | 仅保留必要的认证授权，减少攻击面 |
| **渐进式演进** | 预留扩展点，支持未来迁移到微服务架构 |

### 4.2 关键架构决策 (ADR)

| 决策 | 选项 | 选择理由 |
|------|------|---------|
| **架构模式** | 单体 vs 微服务 | MVP阶段选择单体，降低部署复杂度，符合"10分钟开箱即用"目标 |
| **数据库** | SQLite vs PostgreSQL | MVP阶段个人开发者场景，SQLite零配置、单文件存储 |
| **前端技术** | React vs Vue | 选择React，生态更成熟，配合shadcn/ui快速开发 |
| **缓存策略** | 本地缓存 vs Redis | MVP阶段本地缓存足够，避免引入外部依赖 |
| **流式处理** | SSE vs WebSocket | 选择SSE，单向数据流更简单，符合HTTP语义 |

---

## 5. 扩展性考虑

### 5.1 预留扩展点

1. **插件化协议转换器**: 通过接口抽象，支持接入新的LLM提供商
2. **多级缓存架构**: 预留Redis接入点，支持分布式缓存
3. **消息队列解耦**: 预留异步日志处理接口，支持高吞吐场景
4. **微服务拆分路径**: 服务边界清晰，可拆分为独立的调度服务、转换服务

### 5.2 未来演进方向

- **多租户支持**: 从个人工具扩展到团队协作
- **企业级特性**: RBAC权限控制、审计日志、合规性
- **高级调度策略**: 基于成本、延迟、Token限制的智能调度
- **分布式部署**: 支持水平扩展、负载均衡

---

## 6. 相关文档

- [产品需求MVP](01-product-requirements.md) - 详细的功能需求和用户故事
- [系统架构MVP](02-system-architecture.md) - 深度的技术架构和实现细节
- [AGENTS贡献者指南](../AGENTS.md) - 项目结构和开发规范

---

**文档维护**: 本文档应与代码实现同步更新，架构变更时需及时更新图表。
