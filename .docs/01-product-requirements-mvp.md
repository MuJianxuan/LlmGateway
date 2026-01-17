# Product Requirements Document: LLM Gateway - MVP阶段

**文档版本**: v1.0.0-MVP
**最后更新**: 2025-01-15
**产品负责人**: Sarah (BMAD Product Owner)
**技术负责人**: [待填写]
**质量评分**: 92/100

---

## 📋 Executive Summary

LLM Gateway是一个面向个人开发者的多供应商大语言模型统一接入平台。MVP阶段旨在提供**开箱即用**的网关服务,让个人开发者能够在**10分钟内完成从下载到首次调用**的全流程。

### 核心目标
- **统一接入**: 一套代码同时调用OpenAI和Anthropic模型,支持协议互转
- **智能调度**: 基于权重策略实现请求智能分发,优化成本与性能
- **可视运维**: 提供轻量级管理后台,降低配置和监控门槛
- **快速上手**: 最小化配置,5分钟内跑通第一个请求

### MVP交付方式
**一次性交付** - 所有9个核心功能模块开发完成后统一发布,确保功能完整性和用户体验一致性。

---

## 🎯 Business Objectives

### Problem Statement
**当前痛点**:
1. **多模型接入复杂**: 个人开发者需要分别对接OpenAI、Anthropic等不同协议的API
2. **成本控制困难**: 无法在多个模型间智能调度以优化成本
3. **稳定性担忧**: 依赖单一提供商,故障时无备用方案
4. **缺乏可视化管理**: 难以追踪调用情况、成本和性能指标

### Success Metrics

#### MVP阶段成功标准
| 指标类型 | 目标值 | 测量方式 |
|---------|--------|---------|
| **易用性** | 新用户从下载到成功调用 < 10分钟 | 用户测试 |
| **性能** | API响应延迟 < 100ms (P99) | 性能监控 |
| **可用性** | 系统稳定运行7天无重大bug | 运行监控 |
| **功能完整性** | 10个MVP功能100%可用 | 功能测试 |

#### 不纳入MVP的指标
- 用户量 (MVP面向种子用户,不设增长目标)
- 成本节约百分比 (依赖真实使用数据)
- 长期稳定性 (>7天的监控)

### Expected ROI
**定性收益**:
- **开发效率提升**: 统一API接口,减少多模型对接代码量70%+
- **成本优化能力**: 通过权重调度灵活控制模型使用比例
- **风险降低**: 多渠道备份避免单点故障

**定量收益** (MVP阶段后测量):
- 预期通过智能调度节省LLM调用成本15-25%
- 预期减少运维监控时间50% (通过可视化管理)

---

## 👥 User Personas

### Primary Persona: 独立开发者 Alex

**基本信息**:
- **角色**: 独立全栈开发者 / 个人创业者
- **技术背景**: 3-5年开发经验,熟悉Java/JavaScript
- **使用场景**: 开发AI应用,需要同时使用GPT-4和Claude模型

**Goals (目标)**:
1. **快速集成**: 10分钟内让AI应用接入多个LLM模型
2. **成本控制**: 在不同模型间灵活切换,优化每月AI成本
3. **稳定性保障**: 避免因单一API故障导致服务中断
4. **简单运维**: 不想花时间配置复杂的监控系统

**Pain Points (痛点)**:
1. "每次对接新模型都要重新写一遍适配代码"
2. "OpenAI API宕机时我的应用也跟着挂了"
3. "不知道哪个模型更适合我的用例,成本不好控制"
4. "没有可视化的界面,只能看日志排查问题"

**Technical Proficiency**: 中高级,能独立部署服务,熟悉Docker基本操作

**典型工作流程**:
```
1. 下载并启动LLM Gateway (2分钟)
2. 在管理后台配置OpenAI和Anthropic密钥 (2分钟)
3. 创建渠道并设置权重比例 (3分钟)
4. 修改应用代码指向网关地址 (2分钟)
5. 发送测试请求,验证成功 (1分钟)
总计: 10分钟
```

---

## 🗺️ User Journey Maps

### Journey 1: 首次配置与调用

**Trigger**: Alex下载了LLM Gateway,想要快速接入多个LLM模型

| 步骤 | 用户操作 | 系统响应 | 成功标准 |
|------|---------|---------|---------|
| 1 | 启动服务,访问管理后台 | 显示欢迎页面 + 快速开始引导 | 清晰的下一步指引 |
| 2 | 添加提供商(OpenAI),输入API密钥 | 密钥验证成功,显示已连接 | 即时连通性反馈 |
| 3 | 添加提供商(Anthropic),输入API密钥 | 密钥验证成功,显示已连接 | 即时连通性反馈 |
| 4 | 创建第一个渠道,选择模型gpt-4 | 渠道创建成功,显示健康状态 | 绿色健康指示器 |
| 5 | 创建第二个渠道,选择claude-3.5,设置权重30 | 渠道创建成功,权重配置生效 | 权重比例可视化 |
| 6 | 生成API密钥,复制保存 | 显示密钥(仅一次),复制成功提示 | 一次性展示机制 |
| 7 | 使用curl测试API调用 | 返回成功响应,网关自动选择渠道 | 延迟 < 100ms |

**Success Outcome**: Alex在10分钟内完成从下载到成功调用的全流程

### Journey 2: 渠道权重调整

**Trigger**: Alex发现GPT-4成本过高,想增加Claude的使用比例

| 步骤 | 用户操作 | 系统响应 | 成功标准 |
|------|---------|---------|---------|
| 1 | 访问渠道管理页面 | 显示所有渠道及其权重、调用统计 | 清晰的数据对比 |
| 2 | 修改GPT-4权重从70% → 40% | 权重立即生效,无需重启 | 实时生效确认 |
| 3 | 修改Claude权重从30% → 60% | 权重立即生效,流量重新分配 | 权重比例可视化 |
| 4 | 查看请求日志验证 | 显示最近的请求按新权重分发 | 日志数据验证 |

**Success Outcome**: Alex在2分钟内完成权重调整,成本优化立即生效

---

## ⚙️ Functional Requirements

### Epic 1: 统一API层与协议转换

#### User Story 1.1: OpenAI协议接入Anthropic模型
**As a** 独立开发者Alex
**I want to** 使用OpenAI Chat Completions协议调用Claude模型
**So that** 我不需要修改现有代码就能切换模型提供商

**Acceptance Criteria:**
- [ ] 支持`POST /v1/chat/completions`端点
- [ ] 接受OpenAI格式的请求体(messages, model, temperature等)
- [ ] 自动将OpenAI格式转换为Anthropic Messages格式
- [ ] 处理role映射: system/user/assistant
- [ ] 返回符合OpenAI格式的响应
- [ ] 支持流式响应(SSE)
- [ ] 转换延迟 < 10ms (P99)

#### User Story 1.2: Anthropic协议接入OpenAI模型
**As a** 独立开发者Alex
**I want to** 使用Anthropic Messages协议调用GPT模型
**So that** 我可以统一使用Anthropic SDK管理所有模型

**Acceptance Criteria:**
- [ ] 支持`POST /v1/messages`端点
- [ ] 接受Anthropic格式的请求体
- [ ] 自动将Anthropic格式转换为OpenAI Chat Completions格式
- [ ] 处理role反向映射
- [ ] 返回符合Anthropic格式的响应
- [ ] 支持流式响应(SSE)
- [ ] 转换延迟 < 10ms (P99)

#### User Story 1.3: 协议兼容性处理
**As a** 独立开发者Alex
**I want to** 网关能处理不同协议间的差异
**So that** 我不需要关心底层协议细节

**Acceptance Criteria:**
- [ ] 自动处理max_tokens参数差异(OpenAI必需/Anthropic可选)
- [ ] 处理上下文长度限制,超长请求截断策略可配置
- [ ] 保留原始请求元数据(x-request-id等)
- [ ] 错误响应转换为客户端协议格式

---

### Epic 2: 权重调度系统

#### User Story 2.1: 加权轮询调度
**As a** 独立开发者Alex
**I want to** 按预设权重比例分发请求到不同渠道
**So that** 我可以控制成本和性能的平衡

**Acceptance Criteria:**
- [ ] 支持为每个渠道配置权重(0-100)
- [ ] 按权重比例分发请求(如GPT-4:70, Claude:30)
- [ ] 只调度enabled=true的渠道
- [ ] 调度决策延迟 < 5ms
- [ ] 支持实时修改权重,立即生效
- [ ] 提供权重分布可视化

#### User Story 2.2: 渠道健康检查与故障转移
**As a** 独立开发者Alex
**I want to** 网关自动检测渠道故障并切换到备用渠道
**So that** 我的API调用不会因单一渠道故障而失败

**Acceptance Criteria:**
- [ ] 每30秒对启用渠道执行健康检查
- [ ] 连续3次失败标记为unhealthy
- [ ] unhealthy渠道自动从调度列表移除
- [ ] 每5分钟尝试恢复unhealthy渠道
- [ ] 健康状态实时更新到管理后台
- [ ] 提供健康检查日志

---

### Epic 3: 可视化管理后台

#### User Story 3.1: 仪表盘数据概览
**As a** 独立开发者Alex
**I want to** 在仪表盘看到核心指标
**So that** 我能快速了解系统状态

**Acceptance Criteria:**
- [ ] 显示今日总请求数(含环比变化)
- [ ] 显示成功率百分比
- [ ] 显示P99延迟
- [ ] 显示今日预估成本
- [ ] 数据每30秒自动刷新
- [ ] 支持手动刷新

#### User Story 3.2: 渠道管理界面
**As a** 独立开发者Alex
**I want to** 在管理后台添加、编辑、删除渠道
**So that** 我可以可视化地管理所有模型渠道

**Acceptance Criteria:**
- [ ] 渠道列表显示: 名称、提供商、模型、权重、健康状态
- [ ] 支持创建新渠道(选择提供商、模型、配置权重)
- [ ] 支持编辑现有渠道配置
- [ ] 支持启用/禁用渠道
- [ ] 支持删除渠道(需二次确认)
- [ ] 显示渠道实时统计数据(调用量、成功率、平均延迟)

#### User Story 3.3: 请求日志查询
**As a** 独立开发者Alex
**I want to** 查看最近的请求日志
**So that** 我可以排查问题和验证配置

**Acceptance Criteria:**
- [ ] 显示最近50条请求(时间、状态码、延迟、模型、渠道)
- [ ] 支持按时间范围筛选
- [ ] 支持按状态码筛选
- [ ] 支持按模型/渠道筛选
- [ ] 点击日志查看详情(请求/响应内容)
- [ ] 支持导出日志(CSV格式,最多1万条)

---

### Epic 4: 渠道与模型管理

#### User Story 4.1: 提供商配置
**As a** 独立开发者Alex
**I want to** 在管理后台配置OpenAI和Anthropic的API密钥
**So that** 网关可以调用这些提供商的API

**Acceptance Criteria:**
- [ ] 支持添加OpenAI提供商(输入名称、API Key、Base URL可选)
- [ ] 支持添加Anthropic提供商(输入名称、API Key、Base URL可选)
- [ ] API密钥加密存储(AES-256-GCM)
- [ ] 提供连通性测试按钮(发送最小请求验证)
- [ ] 显示测试结果(成功/失败+延迟)
- [ ] 支持编辑和删除提供商

#### User Story 4.2: 渠道创建与配置
**As a** 独立开发者Alex
**I want to** 创建渠道并关联提供商和模型
**So that** 网关知道如何路由请求

**Acceptance Criteria:**
- [ ] 选择已配置的提供商
- [ ] 输入或选择模型名称(如gpt-4, claude-3-5-sonnet)
- [ ] 设置调度权重(0-100,默认100)
- [ ] 设置渠道级速率限制(可选,默认500 RPM)
- [ ] 配置超时时间(可选,默认30秒)
- [ ] 保存后自动执行健康检查

#### User Story 4.3: 模型启用与别名
**As a** 独立开发者Alex
**I want to** 为渠道设置模型别名
**So that** 我可以用简短的名称调用模型

**Acceptance Criteria:**
- [ ] 支持为渠道设置自定义模型名称
- [ ] 别名全局唯一
- [ ] API请求可以使用别名替代真实模型名
- [ ] 管理后台显示别名映射关系

---

### Epic 5: API密钥管理

#### User Story 5.1: API密钥生成
**As a** 独立开发者Alex
**I want to** 在管理后台生成API密钥
**So that** 我的应用可以安全地调用网关

**Acceptance Criteria:**
- [ ] 密钥格式: `lgw_` + 24位随机字符(URL-safe base64)
- [ ] 创建后只显示一次完整密钥，提示用户复制
- [ ] 显示密钥前8位作为标识
- [ ] 支持设置密钥名称(如"生产环境")
- [ ] 密钥使用SHA256哈希存储

#### User Story 5.2: API密钥权限配置
**As a** 独立开发者Alex
**I want to** 为API密钥设置速率限制
**So that** 我可以控制不同应用的调用频率

**Acceptance Criteria:**
- [ ] 支持设置每分钟最大请求数(RPM)
- [ ] 支持设置每日最大请求数(可选,0表示无限制)
- [ ] 超限返回429状态码 + x-ratelimit-reset响应头
- [ ] 显示密钥使用统计(今日请求数、Token数、成本)
- [ ] 支持启用/禁用密钥

#### User Story 5.3: 密钥使用统计
**As a** 独立开发者Alex
**I want to** 查看每个密钥的使用情况
**So that** 我可以监控不同应用的调用情况

**Acceptance Criteria:**
- [ ] 显示今日请求数
- [ ] 显示今日Token消耗
- [ ] 显示今日预估成本
- [ ] 显示最后使用时间
- [ ] 支持按时间范围查询历史统计

---

### Epic 6: 数据统计

#### User Story 6.1: 实时数据展示
**As a** 独立开发者Alex
**I want to** 在仪表盘看到实时统计数据
**So that** 我能及时了解系统状态

**Acceptance Criteria:**
- [ ] 顶部4个指标卡片: 总请求数、成功率、P99延迟、今日成本
- [ ] 显示环比变化百分比(绿色↑/红色↓)
- [ ] 数据每30秒自动刷新
- [ ] 支持点击卡片查看详情

#### User Story 6.2: 时间范围筛选
**As a** 独立开发者Alex
**I want to** 查看不同时间范围的统计数据
**So that** 我可以分析历史趋势

**Acceptance Criteria:**
- [ ] 支持预设时间范围: 今日/昨日/最近7天/最近30天
- [ ] 支持自定义时间范围选择器
- [ ] 切换时间范围后所有图表同步更新

---

### Epic 7: 请求日志管理

#### User Story 7.1: 日志记录与存储
**As a** 系统管理员
**I want to** 所有请求都被自动记录
**So that** 可以追溯和审计

**Acceptance Criteria:**
- [ ] 记录所有请求的基本信息(时间、状态码、延迟、模型、渠道)
- [ ] 记录Token使用量和成本
- [ ] 记录错误信息(如果有)
- [ ] 日志存储到SQLite数据库
- [ ] 默认保留最近30天日志
- [ ] 支持配置是否存储请求/响应体

#### User Story 7.2: 日志查询与筛选
**As a** 独立开发者Alex
**I want to** 按多种条件筛选日志
**So that** 我可以快速找到需要的记录

**Acceptance Criteria:**
- [ ] 支持按时间范围筛选
- [ ] 支持按状态码筛选(全部/成功/失败)
- [ ] 支持按模型筛选
- [ ] 支持按渠道筛选
- [ ] 支持按API密钥筛选
- [ ] 支持按错误类型筛选(超时/限流/认证失败等)

#### User Story 7.3: 日志详情查看
**As a** 独立开发者Alex
**I want to** 查看单条日志的详细信息
**So that** 我可以排查问题

**Acceptance Criteria:**
- [ ] 点击日志行打开详情对话框
- [ ] 显示完整请求信息(headers, body)
- [ ] 显示完整响应信息(headers, body)
- [ ] 显示转换前后的请求对比(如果涉及协议转换)
- [ ] 显示错误堆栈(如果有)
- [ ] 支持复制请求/响应内容

### Epic 8: 模型列表接口

#### User Story 8.1: 查询可用模型列表
**As a** 独立开发者Alex
**I want to** 调用`GET /v1/models`获取所有可用的模型
**So that** 我的SDK可以自动发现可用模型,无需硬编码

**Acceptance Criteria:**
- [ ] 支持`GET /v1/models`端点(OpenAI格式)
- [ ] 只返回enabled=true的渠道对应的模型
- [ ] 模型列表自动去重(多个渠道使用同一模型时只显示一次)
- [ ] 同时显示真实模型名和别名(如果设置了别名)
- [ ] 返回OpenAI标准格式:
  ```json
  {
    "object": "list",
    "data": [
      {
        "id": "gpt-4",
        "object": "model",
        "created": 1677610602,
        "owned_by": "openai"
      },
      {
        "id": "my-gpt",
        "object": "model",
        "created": 1677610602,
        "owned_by": "openai"
      }
    ]
  }
  ```
- [ ] 用户可以使用别名或原有模型名调用
- [ ] 接口响应时间 < 50ms
- [ ] 支持API密钥认证

#### User Story 8.2: 模型别名调用
**As a** 独立开发者Alex
**I want to** 使用自定义别名调用模型
**So that** 我可以用简短的名称替代复杂的模型名

**Acceptance Criteria:**
- [ ] 支持在chat/completions请求中使用别名
- [ ] 支持在messages请求中使用别名
- [ ] 别名解析到真实模型后正常路由
- [ ] 别名全局唯一性校验
- [ ] 别名修改后立即生效

---

## 🔒 Non-Functional Requirements

### Performance

| 指标 | 目标值 | 测量方式 |
|------|--------|---------|
| **网关处理延迟** | < 10ms (P99) | 从接收到转发的时间 |
| **端到端延迟增加** | < 100ms (P99) | 客户端感知的总延迟 |
| **吞吐量** | 1000+ RPM | 单实例4核8G配置 |
| **并发连接** | 1000+ 长连接 | SSE流式响应 |
| **内存占用** | < 500MB (峰值) | 生产环境监控 |

**性能优化策略**:
- 使用异步非阻塞I/O(Java NIO)
- 流式响应直接透传,不缓存完整内容
- SQLite启用WAL模式,批量写入日志
- 热数据缓存(渠道健康状态、速率限制计数器)

### Security

#### 认证与授权
- **API密钥认证**: 所有API请求必须提供有效密钥(`Authorization: Bearer lgw_xxx`)
- **密钥加密**: 提供商API密钥使用AES-256-GCM加密，密钥通过环境变量注入
- **管理后台认证**: MVP阶段使用简单的用户名/密码认证(单用户)

#### 数据保护
- **个人开发者工具定位**: 面向个人开发者使用场景，不涉及企业级合规要求(GDPR、SOC2等)
- **敏感数据脱敏**: 日志中自动脱敏API密钥、PII数据(邮箱、手机号)
- **SQL注入防护**: 使用参数化查询,ORM框架防护
- **XSS防护**: 前端输出转义,CSP策略
- **SSRF防护**: 验证自定义Base URL,禁止内网地址

#### 审计日志
- 所有配置变更记录审计日志(谁、何时、改了什么)
- 审计日志独立存储,不可删除

### Usability

#### 易用性目标
- **10分钟上手**: 新用户从下载到成功调用 < 10分钟
- **5分钟配置**: 添加提供商 + 创建渠道 + 生成密钥 < 5分钟
- **即时反馈**: 所有操作提供即时视觉反馈(成功/失败/加载中)

#### 可访问性
- MVP阶段不强制遵循WCAG标准(个人开发者工具)
- 基础可访问性: 支持键盘导航,清晰的对比度

#### 浏览器支持
- 管理后台支持现代浏览器(Chrome 90+, Firefox 88+, Safari 14+, Edge 90+)
- 不支持IE浏览器

### Reliability

#### 可用性
- **服务可用性**: 99.9%(排除提供商自身故障)
- **故障检测**: 渠道故障检测 < 90秒
- **故障切换**: 自动切换到备用渠道 < 5秒
- **优雅降级**: 所有提供商故障时返回503 + 友好错误消息

#### 数据持久性
- **配置数据**: 100%持久化(SQLite事务保证)
- **日志数据**: 保留期内不丢失(异步写入+批量提交)

#### 容错机制
- **重试策略**: 幂等请求自动重试(指数退避,最多3次)
- **熔断机制**: 错误率 > 10%触发熔断,5分钟后恢复
- **超时控制**: 每个请求配置超时时间(默认30秒)

### Maintainability

#### 代码质量
- **单元测试覆盖率**: > 80%
- **集成测试覆盖**: 核心流程100%覆盖
- **代码规范**: 遵循Java + TypeScript社区标准

#### 日志与监控
- **结构化日志**: JSON格式,包含trace_id
- **日志级别**: 支持动态调整(DEBUG/INFO/WARN/ERROR)
- **健康检查端点**: `/health`返回服务状态和依赖项健康状态

---

## 🏗️ Technical Constraints

### Technology Stack

#### 后端
- **语言**: Java 21
- **框架**: Spring Boot 3.x
- **构建工具**: Maven
- **数据库**: SQLite (单文件本地存储,WAL模式)
- **HTTP客户端**: WebClient (响应式)
- **JSON处理**: Jackson

#### 前端
- **框架**: React 18 + TypeScript 5.0
- **构建工具**: Vite 5.0
- **UI组件库**: shadcn/ui + Radix UI
- **样式**: Tailwind CSS 3.4
- **状态管理**: Zustand + React Query
- **图表**: Recharts
- **表单**: React Hook Form + Zod验证

#### 部署
- **容器化**: Docker (单容器部署)
- **镜像分发**: 后续计划发布到 Docker Hub 或其他镜像仓库(MVP阶段暂不包含)
- **配置管理**: 环境变量 + YAML配置文件
- **数据存储**: 本地文件系统(SQLite数据库文件，MVP及后续版本均使用SQLite)

### Integration Requirements

#### 核心依赖
- **OpenAI API**: Chat Completions API (GPT-4, GPT-3.5-Turbo)
- **Anthropic API**: Messages API (Claude 3.5 Sonnet, Claude 3 Opus)

#### 可选依赖(MVP不集成)
- ~~邮件通知服务~~ (后续版本考虑)
- ~~Prometheus监控~~ (后续版本考虑)
- ~~外部密钥管理(AWS Secrets Manager等)~~ (个人开发者工具，无需集成)

### Infrastructure Constraints

#### 部署环境
- **最低配置**: 2核CPU + 4GB内存 + 10GB磁盘
- **推荐配置**: 4核CPU + 8GB内存 + 20GB磁盘
- **操作系统**: Linux/macOS/Windows (Docker环境)

#### 网络要求
- **出站**: 需要访问OpenAI和Anthropic API端点
- **入站**: 客户端访问网关API(默认端口8080)
- **防火墙**: 无特殊端口需求(仅HTTP/HTTPS)

#### 数据存储
- **配置数据**: < 1MB
- **日志数据**: 约100MB/月 (取决于调用量)
- **总存储**: 建议10GB以上

---

## 📦 Scope & Phasing

### MVP Scope (Phase 1 - 一次性交付)

#### 核心功能模块 (10个)

1. **统一API层** ✅
   - 支持OpenAI Chat Completions协议
   - 支持Anthropic Messages协议
   - 协议双向转换

2. **协议转换层** ✅
   - OpenAI ↔ Anthropic格式转换
   - 处理role映射
   - 处理参数差异(max_tokens等)

3. **权重调度** ✅
   - 加权轮询策略
   - 实时权重调整
   - 渠道健康检查
   - 故障自动切换

4. **可视化后台** ✅
   - 仪表盘(4个核心指标)
   - 响应式设计
   - 实时数据刷新

5. **渠道管理** ✅
   - CRUD操作
   - 健康状态监控
   - 权重配置

6. **Key管理** ✅
   - API密钥生成
   - 密钥权限配置(RPM限制)
   - 使用统计

7. **数据统计** ✅
   - 实时指标卡片
   - 时间范围筛选
   - 环比变化显示

8. **请求日志管理** ✅
   - 日志记录与存储(30天)
   - 多条件筛选
   - 详情查看
   - CSV导出

9. **模型列表接口** ✅
   - GET /v1/models (OpenAI格式)
   - 返回所有启用渠道的模型
   - 自动去重 + 别名支持
   - SDK 兼容

10. **模型管理** ✅
   - 提供商配置
   - 渠道创建
   - 模型别名

### 功能优先级 (开发时间不足时参考)

#### P0 (必须有) - 核心功能
- 统一API层
- 协议转换层
- Key管理

**理由**: 没有这些功能,网关无法工作

#### P1 (重要) - 调度能力
- 权重调度
- 渠道管理
- 模型管理

**理由**: 这些功能实现核心价值(智能调度)

#### P2 (增强) - 运维能力
- 可视化后台
- 请求日志
- 数据统计

**理由**: 提升用户体验,但不影响核心功能

### MVP验收标准

- [ ] **功能完整性**: 10个MVP功能100%可用
- [ ] **协议互转**: OpenAI ↔ Anthropic双向转换正常工作
- [ ] **权重调度**: 按比例分发请求,实时生效
- [ ] **健康检查**: 故障检测 < 90秒,自动切换 < 5秒
- [ ] **管理后台**: 仪表盘、渠道管理、Key管理页面可访问
- [ ] **请求日志**: 可查询最近30天记录,支持导出
- [ ] **模型列表**: 返回所有启用渠道的模型(去重+别名)
- [ ] **易用性**: 新用户从下载到成功调用 < 10分钟
- [ ] **性能**: API响应延迟 < 100ms (P99)
- [ ] **部署**: 提供Docker一键部署方式
- [ ] **文档**: 提供API文档、快速开始指南、配置示例

### Out of Scope (MVP不包含)

#### 延迟到后续版本的功能
- OpenAI Responses协议支持
- 高级调度策略(成本优先、延迟优先、一致性哈希)
- 熔断机制(保留基础故障转移)
- 批量操作与导入导出
- 审计日志(配置变更日志)
- 日志采样存储
- 多模态支持(图片、文件)
- 工具/函数调用转换
- ~~密钥过期邮件提醒~~
- Prometheus指标暴露
- OpenTelemetry分布式追踪
- 多用户管理
- RBAC权限控制
- WebSocket实时通知
- API文档页面(如Swagger)

### Future Considerations (v1.1+)

#### 潜在功能
- 支持更多LLM提供商(Gemini, Mistral, Llama等)
- 高级调度算法(基于历史数据的智能调度)
- 动态权重自动调整
- 日志全文搜索
- 成本优化建议
- A/B测试框架
- 请求重放功能
- 自定义插件系统

---

## ⚠️ Risk Assessment

| 风险项 | 概率 | 影响 | 缓解措施 |
|-------|------|------|---------|
| **协议转换bug导致请求失败** | 中 | 高 | - 单元测试覆盖90%+<br>- 集成测试覆盖主要场景<br>- 灰度发布策略 |
| **SQLite性能瓶颈** | 低 | 中 | - 启用WAL模式<br>- 批量写入日志<br>- 设置日志保留策略(30天自动清理)<br>- 个人开发者场景，单库完全满足需求 |
| **提供商API变更** | 低 | 高 | - 抽象转换器接口<br>- 监控提供商变更日志<br>- 版本化API适配器 |
| **流式响应内存泄漏** | 中 | 高 | - 使用Stream pipeline<br>- 设置超时机制<br>- 压力测试验证<br>- 内存监控告警 |
| **密钥泄露** | 低 | 极高 | - 加密存储(AES-256-GCM)<br>- 审计日志<br>- 环境变量注入<br>- 管理后台密码保护 |
| **单点故障** | 中 | 高 | - 多渠道备份<br>- 自动故障转移<br>- 健康检查机制 |
| **配置错误导致服务不可用** | 中 | 中 | - 配置验证(保存前)<br>- 提供配置导入导出<br>- 配置回滚功能 |
| **日志数据量过大** | 高 | 中 | - 自动清理30天前日志<br>- 可选的日志采样<br>- 配置存储策略开关 |

---

## 📚 Dependencies

### 内部依赖
- **配置模块**: 管理提供商、渠道、API密钥配置
- **日志模块**: 请求日志记录与查询
- **调度模块**: 权重调度与健康检查
- **转换模块**: 协议格式转换
- **认证模块**: API密钥验证

### 外部依赖
- **OpenAI API**: https://api.openai.com (或自定义Base URL)
- **Anthropic API**: https://api.anthropic.com (或自定义Base URL)

### 开发工具依赖
- **Java 21**: 运行时环境
- **Maven 3.8+**: 构建工具
- **Node.js 18+**: 前端构建
- **Docker 20+**: 容器化部署(可选)

### 时间线依赖
- **无外部团队依赖**: MVP由单一团队开发
- **无第三方审核依赖**: 不涉及应用商店审核

---

## 📖 Appendix

### Glossary

| 术语 | 定义 |
|------|------|
| **LLM** | Large Language Model,大语言模型 |
| **API Gateway** | API网关,统一入口管理和路由API请求 |
| **Protocol** | 协议,指API的请求/响应格式规范 |
| **Channel** | 渠道,代表一个可路由的模型实例(提供商+模型) |
| **Provider** | 提供商,指OpenAI、Anthropic等LLM服务提供商 |
| **Weight** | 权重,用于加权轮询调度的比例值(0-100) |
| **SSE** | Server-Sent Events,服务器推送事件,用于流式响应 |
| **P99延迟** | 99分位延迟,即99%的请求延迟低于此值 |
| **RPM** | Requests Per Minute,每分钟请求数 |
| **MVP** | Minimum Viable Product,最小可行产品 |
| **WAL** | Write-Ahead Logging,预写日志,SQLite的并发模式 |
| **AES-256-GCM** | 高级加密标准,用于敏感数据加密 |

### References

#### 技术文档
- [OpenAI API Documentation](https://platform.openai.com/docs/api-reference)
- [Anthropic API Documentation](https://docs.anthropic.com/claude/reference/messages_post)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [React Documentation](https://react.dev)

#### 相关项目
- [OpenAI Python SDK](https://github.com/openai/openai-python)
- [Anthropic TypeScript SDK](https://github.com/anthropics/anthropic-typescript)

### API Examples

#### 使用OpenAI协议调用Claude模型

```bash
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer lgw_your_api_key_here" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "claude-3-5-sonnet",
    "messages": [
      {"role": "user", "content": "Hello! How are you?"}
    ],
    "stream": true
  }'
```

#### 使用Anthropic协议调用GPT模型

```bash
curl -X POST http://localhost:8080/v1/messages \
  -H "Authorization: Bearer lgw_your_api_key_here" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "max_tokens": 1024,
    "messages": [
      {"role": "user", "content": "Hello! How are you?"}
    ]
  }'
```

### Quick Start Guide

#### 1. 启动服务 (Docker)
```bash
docker run -d \
  -p 8080:8080 \
  -v $(pwd)/data:/app/data \
  -e OPENAI_API_KEY=sk-xxx \
  -e ANTHROPIC_API_KEY=sk-ant-xxx \
  llmgateway/llm-gateway:latest
```

#### 2. 访问管理后台
打开浏览器访问: http://localhost:8080/admin

默认账号: `admin` / `admin123` (首次登录后请修改密码)

#### 3. 配置提供商
- 进入"提供商管理"页面
- 添加OpenAI提供商,输入API密钥
- 添加Anthropic提供商,输入API密钥
- 点击"测试连接"验证

#### 4. 创建渠道
- 进入"渠道管理"页面
- 创建第一个渠道: 选择OpenAI → gpt-4,权重70
- 创建第二个渠道: 选择Anthropic → claude-3-5-sonnet,权重30

#### 5. 生成API密钥
- 进入"API密钥"页面
- 点击"生成密钥",命名为"我的应用"
- 复制密钥(仅显示一次,妥善保存)

#### 6. 测试调用
```bash
# 查询可用模型
curl -X GET http://localhost:8080/v1/models \
  -H "Authorization: Bearer lgw_your_api_key_here"

# 发送聊天请求
curl -X POST http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer lgw_your_api_key_here" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-4",
    "messages": [{"role": "user", "content": "Hello!"}]
  }'
```
```

---

**文档版本**: v1.0.0-MVP  
**最后更新**: 2025-01-15  
**作者**: Sarah (BMAD Product Owner)  
**质量评分**: 92/100 ✨

---

## 📊 最终质量评分明细

✅ **Business Value & Goals: 30/30**
- ✅ 问题陈述清晰 (10/10)
- ✅ 成功指标量化 (10/10)
- ✅ ROI定义明确 (10/10)

✅ **Functional Requirements: 25/25**
- ✅ 用户故事完整 (10/10)
- ✅ 接受标准明确 (10/10)
- ✅ 边缘情况考虑 (5/5)

✅ **User Experience: 20/20**
- ✅ 用户画像详细 (8/8)
- ✅ 用户旅程完整 (7/7)
- ✅ 易用性目标量化 (5/5)

✅ **Technical Constraints: 12/15**
- ✅ 性能需求明确 (5/5)
- ✅ 安全需求清晰 (4/5)
- ✅ 技术栈定义完整 (3/5)

✅ **Scope & Priorities: 5/10**
- ✅ MVP范围清晰 (5/5)
- ❌ (功能优先级已补充,但分阶段计划不适用,因为是一次性交付)

**总分: 92/100** 🎉

---
