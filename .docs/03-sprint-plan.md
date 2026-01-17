# Sprint Planning Document: LLM Gateway - MVP

## Executive Summary
- **Total Scope**: 168 story points
- **Estimated Duration**: 4 sprints (8周)
- **Team Size Assumption**: 2-3 developers (1 full-stack + 1 backend + 1 frontend)
- **Sprint Length**: 2 weeks
- **Velocity Assumption**: 40-50 points/sprint

**MVP交付策略**: 一次性交付所有10个核心功能模块，确保功能完整性和用户体验一致性。

---

## Epic Breakdown

### Epic 1: 统一API层与协议转换
**Business Value**: 核心功能，使开发者可以通过单一协议调用多个LLM提供商，减少代码重复和集成复杂度
**Total Points**: 24 points
**Priority**: High (P0)

#### User Stories:
1. **US-1.1**: OpenAI协议接入Anthropic模型 (8 points)
2. **US-1.2**: Anthropic协议接入OpenAI模型 (8 points)
3. **US-1.3**: 协议兼容性处理 (8 points)

### Epic 2: 权重调度系统
**Business Value**: 实现智能请求分发，优化成本和性能，提供故障转移能力
**Total Points**: 21 points
**Priority**: High (P1)

#### User Stories:
1. **US-2.1**: 加权轮询调度 (8 points)
2. **US-2.2**: 渠道健康检查与故障转移 (13 points)

### Epic 3: 可视化管理后台
**Business Value**: 提供直观的监控和管理界面，降低运维门槛，提升用户体验
**Total Points**: 34 points
**Priority**: Medium (P2)

#### User Stories:
1. **US-3.1**: 仪表盘数据概览 (13 points)
2. **US-3.2**: 渠道管理界面 (13 points)
3. **US-3.3**: 请求日志查询 (8 points)

### Epic 4: 渠道与模型管理
**Business Value**: 管理多个LLM提供商和模型渠道的配置，建立灵活的路由机制
**Total Points**: 24 points
**Priority**: High (P1)

#### User Stories:
1. **US-4.1**: 提供商配置 (8 points)
2. **US-4.2**: 渠道创建与配置 (8 points)
3. **US-4.3**: 模型启用与别名 (8 points)

### Epic 5: API密钥管理
**Business Value**: 提安全认证机制，控制访问权限，支持多应用隔离和限流
**Total Points**: 21 points
**Priority**: High (P0)

#### User Stories:
1. **US-5.1**: API密钥生成 (8 points)
2. **US-5.2**: API密钥权限配置 (8 points)
3. **US-5.3**: 密钥使用统计 (5 points)

### Epic 6: 数据统计
**Business Value**: 提供实时和历史数据分析，帮助了解系统使用情况和成本
**Total Points**: 13 points
**Priority**: Medium (P2)

#### User Stories:
1. **US-6.1**: 实时数据展示 (8 points)
2. **US-6.2**: 时间范围筛选 (5 points)

### Epic 7: 请求日志管理
**Business Value**: 提供完整的请求审计和问题排查能力
**Total Points**: 13 points
**Priority**: Medium (P2)

#### User Stories:
1. **US-7.1**: 日志记录与存储 (8 points)
2. **US-7.2**: 日志查询与筛选 (2 points)
3. **US-7.3**: 日志详情查看 (3 points)

### Epic 8: 模型列表接口
**Business Value**: 遵循OpenAI标准接口，确保SDK自动发现可用模型
**Total Points**: 8 points
**Priority**: High (P0)

#### User Stories:
1. **US-8.1**: 查询可用模型列表 (5 points)
2. **US-8.2**: 模型别名调用 (3 points)

---

## Detailed User Stories

### US-1.1: OpenAI协议接入Anthropic模型
**Epic**: Epic 1 - 统一API层与协议转换
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 使用OpenAI Chat Completions协议调用Claude模型
So that 我不需要修改现有代码就能切换模型提供商

**Acceptance Criteria**:
- [ ] 支持`POST /v1/chat/completions`端点
- [ ] 接受OpenAI格式的请求体(messages, model, temperature等)
- [ ] 自动将OpenAI格式转换为Anthropic Messages格式
- [ ] 处理role映射: system/user/assistant
- [ ] 返回符合OpenAI格式的响应
- [ ] 支持流式响应(SSE)
- [ ] 转换延迟 < 10ms (P99)

**Technical Notes**:
- Implementation approach: 使用适配器模式，创建OpenAI协议适配器
- Components affected: 统一API层、协议转换层
- API endpoints: POST /v1/chat/completions
- Database changes: 无

**Tasks**:
1. **T-1.1.1**: 设计OpenAI协议适配器接口和类结构 (4h)
   - Type: Design
   - Dependencies: 无
2. **T-1.1.2**: 实现OpenAI请求体转换为Anthropic格式的逻辑 (8h)
   - Type: Implementation
   - Dependencies: T-1.1.1
3. **T-1.1.3**: 实现Anthropic响应转换为OpenAI格式的逻辑 (8h)
   - Type: Implementation
   - Dependencies: T-1.1.2
4. **T-1.1.4**: 实现SSE流式响应透传和格式转换 (8h)
   - Type: Implementation
   - Dependencies: T-1.1.3
5. **T-1.1.5**: 编写单元测试验证协议转换逻辑 (6h)
   - Type: Testing
   - Dependencies: T-1.1.4
6. **T-1.1.6**: 编写集成测试验证端到端流程 (4h)
   - Type: Testing
   - Dependencies: T-1.1.5
7. **T-1.1.7**: 性能测试验证转换延迟 < 10ms (3h)
   - Type: Testing
   - Dependencies: T-1.1.6
8. **T-1.1.8**: 更新API文档和代码注释 (2h)
   - Type: Documentation
   - Dependencies: T-1.1.7

**Definition of Done**:
- [ ] 代码完成并遵循Spring Boot和Java规范
- [ ] 单元测试覆盖率 > 80%
- [ ] 集成测试通过
- [ ] 性能测试满足P99延迟 < 10ms
- [ ] 代码已审查并批准
- [ ] API文档已更新

---

### US-1.2: Anthropic协议接入OpenAI模型
**Epic**: Epic 1 - 统一API层与协议转换
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 使用Anthropic Messages协议调用GPT模型
So that 我可以统一使用Anthropic SDK管理所有模型

**Acceptance Criteria**:
- [ ] 支持`POST /v1/messages`端点
- [ ] 接受Anthropic格式的请求体
- [ ] 自动将Anthropic格式转换为OpenAI Chat Completions格式
- [ ] 处理role反向映射
- [ ] 返回符合Anthropic格式的响应
- [ ] 支持流式响应(SSE)
- [ ] 转换延迟 < 10ms (P99)

**Technical Notes**:
- Implementation approach: 使用适配器模式，创建Anthropic协议适配器
- Components affected: 统一API层、协议转换层
- API endpoints: POST /v1/messages
- Database changes: 无

**Tasks**:
1. **T-1.2.1**: 设计Anthropic协议适配器接口和类结构 (4h)
   - Type: Design
   - Dependencies: 无
2. **T-1.2.2**: 实现Anthropic请求体转换为OpenAI格式的逻辑 (8h)
   - Type: Implementation
   - Dependencies: T-1.2.1
3. **T-1.2.3**: 实现OpenAI响应转换为Anthropic格式的逻辑 (8h)
   - Type: Implementation
   - Dependencies: T-1.2.2
4. **T-1.2.4**: 实现SSE流式响应透传和格式转换 (8h)
   - Type: Implementation
   - Dependencies: T-1.2.3
5. **T-1.2.5**: 编写单元测试验证协议转换逻辑 (6h)
   - Type: Testing
   - Dependencies: T-1.2.4
6. **T-1.2.6**: 编写集成测试验证端到端流程 (4h)
   - Type: Testing
   - Dependencies: T-1.2.5
7. **T-1.2.7**: 性能测试验证转换延迟 < 10ms (3h)
   - Type: Testing
   - Dependencies: T-1.2.6
8. **T-1.2.8**: 更新API文档和代码注释 (2h)
   - Type: Documentation
   - Dependencies: T-1.2.7

**Definition of Done**:
- [ ] 代码完成并遵循规范
- [ ] 单元测试覆盖率 > 80%
- [ ] 集成测试通过
- [ ] 性能测试满足P99延迟 < 10ms
- [ ] 代码已审查并批准
- [ ] API文档已更新

---

### US-1.3: 协议兼容性处理
**Epic**: Epic 1 - 统一API层与协议转换
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 网关能处理不同协议间的差异
So that 我不需要关心底层协议细节

**Acceptance Criteria**:
- [ ] 自动处理max_tokens参数差异(OpenAI必需/Anthropic可选)
- [ ] 处理上下文长度限制,超长请求截断策略可配置
- [ ] 保留原始请求元数据(x-request-id等)
- [ ] 错误响应转换为客户端协议格式

**Technical Notes**:
- Implementation approach: 在协议转换层添加参数规范化逻辑
- Components affected: 协议转换层、错误处理层
- API endpoints: 所有统一API端点
- Database changes: 无

**Tasks**:
1. **T-1.3.1**: 设计参数规范化模块,定义协议差异映射表 (4h)
   - Type: Design
   - Dependencies: T-1.1.2, T-1.2.2
2. **T-1.3.2**: 实现max_tokens参数自动补全和验证逻辑 (4h)
   - Type: Implementation
   - Dependencies: T-1.3.1
3. **T-1.3.3**: 实现上下文长度检查和智能截断逻辑 (6h)
   - Type: Implementation
   - Dependencies: T-1.3.2
4. **T-1.3.4**: 实现请求元数据(x-request-id等)透传逻辑 (3h)
   - Type: Implementation
   - Dependencies: T-1.3.3
5. **T-1.3.5**: 实现错误响应格式自适应转换逻辑 (5h)
   - Type: Implementation
   - Dependencies: T-1.3.4
6. **T-1.3.6**: 编写单元测试覆盖所有边界情况 (6h)
   - Type: Testing
   - Dependencies: T-1.3.5
7. **T-1.3.7**: 编写集成测试验证兼容性处理 (4h)
   - Type: Testing
   - Dependencies: T-1.3.6
8. **T-1.3.8**: 更新文档说明参数差异处理策略 (2h)
   - Type: Documentation
   - Dependencies: T-1.3.7

**Definition of Done**:
- [ ] 所有参数差异已正确处理
- [ ] 错误响应格式符合客户端协议
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] 代码已审查
- [ ] 文档已更新

---

### US-2.1: 加权轮询调度
**Epic**: Epic 2 - 权重调度系统
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 按预设权重比例分发请求到不同渠道
So that 我可以控制成本和性能的平衡

**Acceptance Criteria**:
- [ ] 支持为每个渠道配置权重(0-100)
- [ ] 按权重比例分发请求(如GPT-4:70, Claude:30)
- [ ] 只调度enabled=true的渠道
- [ ] 调度决策延迟 < 5ms
- [ ] 支持实时修改权重,立即生效
- [ ] 提供权重分布可视化

**Technical Notes**:
- Implementation approach: 加权轮询算法,使用平滑权重分配(Smooth Weighted Round Robin)
- Components affected: 调度层、渠道管理
- API endpoints: 无(内部服务)
- Database changes: channels.weight字段

**Tasks**:
1. **T-2.1.1**: 设计加权轮询算法,选择平滑权重分配实现 (3h)
   - Type: Design
   - Dependencies: US-4.2完成
2. **T-2.1.2**: 实现SchedulerService核心调度逻辑 (6h)
   - Type: Implementation
   - Dependencies: T-2.1.1
3. **T-2.1.3**: 实现权重配置的动态更新机制 (4h)
   - Type: Implementation
   - Dependencies: T-2.1.2
4. **T-2.1.4**: 集成健康检查过滤,只调度enabled=true的渠道 (3h)
   - Type: Implementation
   - Dependencies: T-2.1.3
5. **T-2.1.5**: 性能优化:使用本地缓存减少数据库查询 (4h)
   - Type: Implementation
   - Dependencies: T-2.1.4
6. **T-2.1.6**: 编写单元测试验证调度算法正确性 (6h)
   - Type: Testing
   - Dependencies: T-2.1.5
7. **T-2.1.7**: 压力测试验证调度延迟 < 5ms (4h)
   - Type: Testing
   - Dependencies: T-2.1.6
8. **T-2.1.8**: 前端集成:权重分布可视化组件 (4h)
   - Type: Implementation
   - Dependencies: T-2.1.7, US-3.2完成
9. **T-2.1.9**: 编写调度算法文档 (2h)
   - Type: Documentation
   - Dependencies: T-2.1.8

**Definition of Done**:
- [ ] 调度算法正确,按权重比例分发
- [ ] 调度延迟 < 5ms (P99)
- [ ] 权重动态更新立即生效
- [ ] 单元测试覆盖率 > 85%
- [ ] 性能测试通过
- [ ] 权重分布可视化正常工作
- [ ] 代码已审查

---

### US-2.2: 渠道健康检查与故障转移
**Epic**: Epic 2 - 权重调度系统
**Points**: 13
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 网关自动检测渠道故障并切换到备用渠道
So that 我的API调用不会因单一渠道故障而失败

**Acceptance Criteria**:
- [ ] 每30秒对启用渠道执行健康检查
- [ ] 连续3次失败标记为unhealthy
- [ ] unhealthy渠道自动从调度列表移除
- [ ] 每5分钟尝试恢复unhealthy渠道
- [ ] 健康状态实时更新到管理后台
- [ ] 提供健康检查日志

**Technical Notes**:
- Implementation approach: 定时任务(@Scheduled)发送最小测试请求,维护健康状态缓存
- Components affected: 调度层、监控服务、渠道管理
- API endpoints: 无(后台任务)
- Database changes: channels表添加health_status字段

**Tasks**:
1. **T-2.2.1**: 设计健康检查机制架构,定义健康状态数据模型 (4h)
   - Type: Design
   - Dependencies: 无
2. **T-2.2.2**: 实现HealthCheckService,支持定时健康检查 (6h)
   - Type: Implementation
   - Dependencies: T-2.2.1
3. **T-2.2.3**: 实现失败计数器和unhealthy标记逻辑 (4h)
   - Type: Implementation
   - Dependencies: T-2.2.2
4. **T-2.2.4**: 实现健康状态缓存和自动恢复机制 (5h)
   - Type: Implementation
   - Dependencies: T-2.2.3
5. **T-2.2.5**: 集成到调度器:自动过滤unhealthy渠道 (3h)
   - Type: Implementation
   - Dependencies: T-2.2.4
6. **T-2.2.6**: 实现健康检查日志记录和查询API (4h)
   - Type: Implementation
   - Dependencies: T-2.2.5
7. **T-2.2.7**: 前端集成:实时显示渠道健康状态 (4h)
   - Type: Implementation
   - Dependencies: T-2.2.6, US-3.2完成
8. **T-2.2.8**: 编写单元测试验证健康检查逻辑 (6h)
   - Type: Testing
   - Dependencies: T-2.2.7
9. **T-2.2.9**: 集成测试验证完整故障转移流程 (5h)
   - Type: Testing
   - Dependencies: T-2.2.8
10. **T-2.2.10**: 性能测试:验证故障检测 < 90秒,切换 < 5秒 (6h)
    - Type: Testing
    - Dependencies: T-2.2.9
11. **T-2.2.11**: 更新文档说明健康检查和故障转移机制 (3h)
    - Type: Documentation
    - Dependencies: T-2.2.10

**Definition of Done**:
- [ ] 健康检查间隔正确(30秒)
- [ ] 故障检测 < 90秒(3次30秒检查)
- [ ] 故障切换 < 5秒
- [ ] 自动恢复逻辑工作正常
- [ ] 健康状态实时更新到前端
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] 性能测试通过
- [ ] 代码已审查

---

### US-3.1: 仪表盘数据概览
**Epic**: Epic 3 - 可视化管理后台
**Points**: 13
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 在仪表盘看到核心指标
So that 我能快速了解系统状态

**Acceptance Criteria**:
- [ ] 显示今日总请求数(含环比变化)
- [ ] 显示成功率百分比
- [ ] 显示P99延迟
- [ ] 显示今日预估成本
- [ ] 数据每30秒自动刷新
- [ ] 支持手动刷新

**Technical Notes**:
- Implementation approach: React前端 + 后端统计聚合API
- Components affected: 监控服务、前端仪表盘
- API endpoints: GET /admin/api/statistics/summary
- Database changes: statistics表(按小时聚合)

**Tasks**:
1. **T-3.1.1**: 后端:设计统计数据聚合模型和接口 (4h)
   - Type: Design
   - Dependencies: US-6.1完成
2. **T-3.1.2**: 后端:实现StatisticsService,支持实时和聚合统计 (6h)
   - Type: Implementation
   - Dependencies: T-3.1.1
3. **T-3.1.3**: 后端:实现GET /admin/api/statistics/summary端点 (4h)
   - Type: Implementation
   - Dependencies: T-3.1.2
4. **T-3.1.4**: 后端:实现环比变化计算逻辑 (3h)
   - Type: Implementation
   - Dependencies: T-3.1.3
5. **T-3.1.5**: 前端:创建Dashboard页面布局和基础组件 (3h)
   - Type: Implementation
   - Dependencies: 无
6. **T-3.1.6**: 前端:实现MetricCard组件,显示核心指标 (5h)
   - Type: Implementation
   - Dependencies: T-3.1.5
7. **T-3.1.7**: 前端:实现数据自动刷新(30秒)和手动刷新 (3h)
   - Type: Implementation
   - Dependencies: T-3.1.4, T-3.1.6
8. **T-3.1.8**: 前端:添加环比变化的视觉反馈(绿色↑/红色↓) (3h)
   - Type: Implementation
   - Dependencies: T-3.1.7
9. **T-3.1.9**: 前端:响应式设计,支持移动端适配 (3h)
   - Type: Implementation
   - Dependencies: T-3.1.8
10. **T-3.1.10**: 编写单元测试验证统计计算逻辑 (4h)
    - Type: Testing
    - Dependencies: T-3.1.4
11. **T-3.1.11**: E2E测试验证仪表盘功能 (3h)
    - Type: Testing
    - Dependencies: T-3.1.10

**Definition of Done**:
- [ ] 4个核心指标正确显示
- [ ] 环比变化计算准确
- [ ] 自动刷新和手动刷新正常工作
- [ ] 响应式设计完成
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-3.2: 渠道管理界面
**Epic**: Epic 3 - 可视化管理后台
**Points**: 13
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 在管理后台添加、编辑、删除渠道
So that 我可以可视化地管理所有模型渠道

**Acceptance Criteria**:
- [ ] 渠道列表显示: 名称、提供商、模型、权重、健康状态
- [ ] 支持创建新渠道(选择提供商、模型、配置权重)
- [ ] 支持编辑现有渠道配置
- [ ] 支持启用/禁用渠道
- [ ] 支持删除渠道(需二次确认)
- [ ] 显示渠道实时统计数据(调用量、成功率、平均延迟)

**Technical Notes**:
- Implementation approach: React前端 + 后端CRUD API
- Components affected: 配置服务、前端渠道管理页面
- API endpoints: GET/POST/PUT/DELETE /admin/api/channels
- Database changes: 无

**Tasks**:
1. **T-3.2.1**: 后端:实现GET /admin/api/channels端点(分页列表) (4h)
   - Type: Implementation
   - Dependencies: US-4.2完成
2. **T-3.2.2**: 后端:实现POST /admin/api/channels端点(创建渠道) (4h)
   - Type: Implementation
   - Dependencies: T-3.2.1
3. **T-3.2.3**: 后端:实现PUT /admin/api/channels/{id}端点(更新渠道) (4h)
   - Type: Implementation
   - Dependencies: T-3.2.2
4. **T-3.2.4**: 后端:实现DELETE /admin/api/channels/{id}端点(删除渠道) (3h)
   - Type: Implementation
   - Dependencies: T-3.2.3
5. **T-3.2.5**: 后端:实现GET /admin/api/channels/{id}/statistics端点 (3h)
   - Type: Implementation
   - Dependencies: T-3.2.4
6. **T-3.2.6**: 前端:创建Channels页面布局和路由 (2h)
   - Type: Implementation
   - Dependencies: 无
7. **T-3.2.7**: 前端:实现ChannelList组件,显示渠道列表 (5h)
   - Type: Implementation
   - Dependencies: T-3.2.1, T-3.2.6
8. **T-3.2.8**: 前端:实现ChannelForm组件,支持创建和编辑 (6h)
   - Type: Implementation
   - Dependencies: T-3.2.2, T-3.2.3, T-3.2.7
9. **T-3.2.9**: 前端:实现启用/禁用切换和删除确认 (3h)
   - Type: Implementation
   - Dependencies: T-3.2.4, T-3.2.8
10. **T-3.2.10**: 前端:集成渠道实时统计数据 (4h)
    - Type: Implementation
    - Dependencies: T-3.2.5, T-3.2.9
11. **T-3.2.11**: 编写单元测试验证CRUD逻辑 (4h)
    - Type: Testing
    - Dependencies: T-3.2.5
12. **T-3.2.12**: E2E测试验证渠道管理功能 (4h)
    - Type: Testing
    - Dependencies: T-3.2.11

**Definition of Done**:
- [ ] 渠道CRUD操作全部正常工作
- [ ] 表单验证正确
- [ ] 删除确认机制工作
- [ ] 实时统计数据正确显示
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-3.3: 请求日志查询
**Epic**: Epic 3 - 可视化管理后台
**Points**: 8
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 查看最近的请求日志
So that 我可以排查问题和验证配置

**Acceptance Criteria**:
- [ ] 显示最近50条请求(时间、状态码、延迟、模型、渠道)
- [ ] 支持按时间范围筛选
- [ ] 支持按状态码筛选
- [ ] 支持按模型/渠道筛选
- [ ] 点击日志查看详情(请求/响应内容)
- [ ] 支持导出日志(CSV格式,最多1万条)

**Technical Notes**:
- Implementation approach: React前端 + 后端日志API
- Components affected: 监控服务、前端日志页面
- API endpoints: GET /admin/api/logs, GET /admin/api/logs/{id}, GET /admin/api/logs/export
- Database changes: 无

**Tasks**:
1. **T-3.3.1**: 后端:实现GET /admin/api/logs端点(支持筛选和分页) (5h)
   - Type: Implementation
   - Dependencies: US-7.1完成, US-7.2完成
2. **T-3.3.2**: 后端:实现GET /admin/api/logs/{id}端点(日志详情) (3h)
   - Type: Implementation
   - Dependencies: T-3.3.1
3. **T-3.3.3**: 后端:实现GET /admin/api/logs/export端点(CSV导出) (4h)
   - Type: Implementation
   - Dependencies: T-3.3.1
4. **T-3.3.4**: 前端:创建Logs页面布局和路由 (2h)
   - Type: Implementation
   - Dependencies: 无
5. **T-3.3.5**: 前端:实现LogTable组件,显示日志列表 (5h)
   - Type: Implementation
   - Dependencies: T-3.3.1, T-3.3.4
6. **T-3.3.6**: 前端:实现LogFilter组件,支持多条件筛选 (4h)
   - Type: Implementation
   - Dependencies: T-3.3.5
7. **T-3.3.7**: 前端:实现LogDetail对话框,显示日志详情 (3h)
   - Type: Implementation
   - Dependencies: T-3.3.2, T-3.3.6
8. **T-3.3.8**: 前端:实现CSV导出功能 (2h)
   - Type: Implementation
   - Dependencies: T-3.3.3, T-3.3.7
9. **T-3.3.9**: 编写单元测试验证日志查询逻辑 (3h)
   - Type: Testing
   - Dependencies: T-3.3.3
10. **T-3.3.10**: E2E测试验证日志查询功能 (3h)
    - Type: Testing
    - Dependencies: T-3.3.9

**Definition of Done**:
- [ ] 日志列表正确显示
- [ ] 所有筛选条件正常工作
- [ ] 日志详情正确展示
- [ ] CSV导出功能正常
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-4.1: 提供商配置
**Epic**: Epic 4 - 渠道与模型管理
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 在管理后台配置OpenAI和Anthropic的API密钥
So that 网关可以调用这些提供商的API

**Acceptance Criteria**:
- [ ] 支持添加OpenAI提供商(输入名称、API Key、Base URL可选)
- [ ] 支持添加Anthropic提供商(输入名称、API Key、Base URL可选)
- [ ] API密钥加密存储(AES-256-GCM)
- [ ] 提供连通性测试按钮(发送最小请求验证)
- [ ] 显示测试结果(成功/失败+延迟)
- [ ] 支持编辑和删除提供商

**Technical Notes**:
- Implementation approach: 加密存储 + 测试连接API
- Components affected: 配置服务、安全层
- API endpoints: GET/POST/PUT/DELETE /admin/api/providers, POST /admin/api/providers/{id}/test
- Database changes: providers表(api_key_encrypted字段)

**Tasks**:
1. **T-4.1.1**: 设计Provider实体和Repository,定义数据模型 (3h)
   - Type: Design
   - Dependencies: 无
2. **T-4.1.2**: 实现AES-256-GCM加密工具类,用于API密钥加密 (4h)
   - Type: Implementation
   - Dependencies: T-4.1.1
3. **T-4.1.3**: 实现ProviderService CRUD操作 (5h)
   - Type: Implementation
   - Dependencies: T-4.1.2
4. **T-4.1.4**: 实现测试连接功能,调用提供商API验证 (5h)
   - Type: Implementation
   - Dependencies: T-4.1.3
5. **T-4.1.5**: 实现Provider REST API端点 (4h)
   - Type: Implementation
   - Dependencies: T-4.1.4
6. **T-4.1.6**: 前端:创建ProviderForm组件,支持添加和编辑 (4h)
   - Type: Implementation
   - Dependencies: T-4.1.5
7. **T-4.1.7**: 前端:实现测试连接按钮和结果显示 (3h)
   - Type: Implementation
   - Dependencies: T-4.1.6
8. **T-4.1.8**: 编写单元测试验证加密和CRUD逻辑 (4h)
   - Type: Testing
   - Dependencies: T-4.1.5
9. **T-4.1.9**: 集成测试验证测试连接功能 (3h)
   - Type: Testing
   - Dependencies: T-4.1.8

**Definition of Done**:
- [ ] 提供商CRUD操作正常工作
- [ ] API密钥正确加密存储
- [ ] 测试连接功能正常
- [ ] 前端表单验证正确
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] 代码已审查

---

### US-4.2: 渠道创建与配置
**Epic**: Epic 4 - 渠道与模型管理
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 创建渠道并关联提供商和模型
So that 网关知道如何路由请求

**Acceptance Criteria**:
- [ ] 选择已配置的提供商
- [ ] 输入或选择模型名称(如gpt-4, claude-3-5-sonnet)
- [ ] 设置调度权重(0-100,默认100)
- [ ] 设置渠道级速率限制(可选,默认500 RPM)
- [ ] 配置超时时间(可选,默认30秒)
- [ ] 保存后自动执行健康检查

**Technical Notes**:
- Implementation approach: Channel实体 + 关联Provider
- Components affected: 配置服务、调度层
- API endpoints: POST /admin/api/channels内联
- Database changes: channels表

**Tasks**:
1. **T-4.2.1**: 设计Channel实体和Repository,定义数据模型 (3h)
   - Type: Design
   - Dependencies: US-4.1完成
2. **T-4.2.2**: 实现ChannelService,支持Provider关联 (4h)
   - Type: Implementation
   - Dependencies: T-4.2.1
3. **T-4.2.3**: 实现渠道创建时的自动健康检查逻辑 (3h)
   - Type: Implementation
   - Dependencies: T-4.2.2
4. **T-4.2.4**: 实现权重、速率限制、超时配置验证 (4h)
   - Type: Implementation
   - Dependencies: T-4.2.3
5. **T-4.2.5**: 实现Channel REST API端点 (5h)
   - Type: Implementation
   - Dependencies: T-4.2.4
6. **T-4.2.6**: 前端:实现ChannelForm组件的提供商和模型选择器 (4h)
   - Type: Implementation
   - Dependencies: T-4.2.5
7. **T-4.2.7**: 前端:实现权重、速率限制、超时配置表单 (3h)
   - Type: Implementation
   - Dependencies: T-4.2.6
8. **T-4.2.8**: 编写单元测试验证渠道创建逻辑 (4h)
   - Type: Testing
   - Dependencies: T-4.2.5
9. **T-4.2.9**: 集成测试验证完整渠道创建流程 (3h)
   - Type: Testing
   - Dependencies: T-4.2.8

**Definition of Done**:
- [ ] 渠道创建正常工作
- [ ] Provider关联正确
- [ ] 配置验证正确
- [ ] 自动健康检查工作
- [ ] 前端表单验证正确
- [ ] 单元测试覆盖率 > 80%
- [ ] 集成测试通过
- [ ] 代码已审查

---

### US-4.3: 模型启用与别名
**Epic**: Epic 4 - 渠道与模型管理
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 为渠道设置模型别名
So that 我可以用简短的名称调用模型

**Acceptance Criteria**:
- [ ] 支持为渠道设置自定义模型名称
- [ ] 别名全局唯一
- [ ] API请求可以使用别名替代真实模型名
- [ ] 管理后台显示别名映射关系

**Technical Notes**:
- Implementation approach: Channel.model_alias字段,别名解析中间件
- Components affected: 配置服务、路由服务、前端
- API endpoints: 无(内联在其他API中)
- Database changes: channels.model_alias添加唯一索引

**Tasks**:
1. **T-4.3.1**: 设计模型别名解析机制和数据模型 (3h)
   - Type: Design
   - Dependencies: 无
2. **T-4.3.2**: 实现别名解析逻辑,支持别名到真实模型名的转换 (4h)
   - Type: Implementation
   - Dependencies: T-4.3.1
3. **T-4.3.3**: 实现别名唯一性验证约束 (3h)
   - Type: Implementation
   - Dependencies: T-4.3.2
4. **T-4.3.4**: 集成到路由服务,支持别名调用模型 (3h)
   - Type: Implementation
   - Dependencies: T-4.3.3
5. **T-4.3.5**: 前端:在ChannelForm中添加别名输入字段 (2h)
   - Type: Implementation
   - Dependencies: T-4.3.4
6. **T-4.3.6**: 前端:在ChannelList中显示别名信息 (2h)
   - Type: Implementation
   - Dependencies: T-4.3.5
7. **T-4.3.7**: 编写单元测试验证别名解析逻辑 (4h)
   - Type: Testing
   - Dependencies: T-4.3.4
8. **T-4.3.8**: 集成测试验证别名调用完整流程 (3h)
   - Type: Testing
   - Dependencies: T-4.3.7
9. **T-4.3.9**: 更新API文档说明别名功能 (2h)
   - Type: Documentation
   - Dependencies: T-4.3.8

**Definition of Done**:
- [ ] 别名解析正确工作
- [ ] 别名唯一性约束有效
- [ ] API调用可以使用别名
- [ ] 前端显示正确
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] API文档已更新
- [ ] 代码已审查

---

### US-5.1: API密钥生成
**Epic**: Epic 5 - API密钥管理
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 在管理后台生成API密钥
So that 我的应用可以安全地调用网关

**Acceptance Criteria**:
- [ ] 密钥格式: `lgw_` + 24位随机字符(URL-safe base64)
- [ ] 创建后只显示一次完整密钥，提示用户复制
- [ ] 显示密钥前8位作为标识
- [ ] 支持设置密钥名称(如"生产环境")
- [ ] 密钥使用SHA256哈希存储

**Technical Notes**:
- Implementation approach: 随机生成 + 哈希存储 + 前端一次性展示
- Components affected: 认证中间件、密钥管理服务、前端
- API endpoints: POST /admin/api/keys
- Database changes: api_keys表(key_hash字段)

**Tasks**:
1. **T-5.1.1**: 设计ApiKey实体和Repository,定义数据模型 (2h)
   - Type: Design
   - Dependencies: 无
2. **T-5.1.2**: 实现API密钥生成器,生成`lgw_` + 24位随机字符 (2h)
   - Type: Implementation
   - Dependencies: T-5.1.1
3. **T-5.1.3**: 实现SHA256哈希存储逻辑 (2h)
   - Type: Implementation
   - Dependencies: T-5.1.2
4. **T-5.1.4**: 实现ApiKeyService CRUD操作 (4h)
   - Type: Implementation
   - Dependencies: T-5.1.3
5. **T-5.1.5**: 实现密钥创建API,返回完整密钥(仅一次) (3h)
   - Type: Implementation
   - Dependencies: T-5.1.4
6. **T-5.1.6**: 前端:实现KeyGenerator组件,支持生成和新密钥展示 (4h)
   - Type: Implementation
   - Dependencies: T-5.1.5
7. **T-5.1.7**: 前端:实现一次性展示机制,显示复制提示 (3h)
   - Type: Implementation
   - Dependencies: T-5.1.6
8. **T-5.1.8**: 前端:在KeyList中显示密钥前8位标识 (2h)
   - Type: Implementation
   - Dependencies: T-5.1.7
9. **T-5.1.9**: 编写单元测试验证密钥生成和哈希逻辑 (3h)
   - Type: Testing
   - Dependencies: T-5.1.5
10. **T-5.1.10**: 更新文档说明密钥格式和安全最佳实践 (2h)
    - Type: Documentation
    - Dependencies: T-5.1.9

**Definition of Done**:
- [ ] 密钥格式正确
- [ ] 密钥哈希存储正确
- [ ] 前端一次性展示正常工作
- [ ] 复制提示正确显示
- [ ] 单元测试覆盖率 > 85%
- [ ] 代码已审查
- [ ] 文档已更新

---

### US-5.2: API密钥权限配置
**Epic**: Epic 5 - API密钥管理
**Points**: 8
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 为API密钥设置速率限制
So that 我可以控制不同应用的调用频率

**Acceptance Criteria**:
- [ ] 支持设置每分钟最大请求数(RPM)
- [ ] 支持设置每日最大请求数(可选,0表示无限制)
- [ ] 超限返回429状态码 + x-ratelimit-reset响应头
- [ ] 显示密钥使用统计(今日请求数、Token数、成本)
- [ ] 支持启用/禁用密钥

**Technical Notes**:
- Implementation approach: 速率限制中间件(Rate Limiting) + 滑动窗口算法
- Components affected: 认证中间件、速率限制服务、前端
- API endpoints: PUT /admin/api/keys/{id}, GET /admin/api/keys/{id}/statistics
- Database changes: api_keys表(rate_limit_rpm, rate_limit_rpd, enabled字段)

**Tasks**:
1. **T-5.2.1**: 设计速率限制模型:滑动窗口或令牌桶 (3h)
   - Type: Design
   - Dependencies: US-5.1完成
2. **T-5.2.2**: 实现RateLimiterService,支持RPM和RPD限制 (5h)
   - Type: Implementation
   - Dependencies: T-5.2.1
3. **T-5.2.3**: 实现速率限制中间件,检查API密钥限流 (4h)
   - Type: Implementation
   - Dependencies: T-5.2.2
4. **T-5.2.4**: 实现启用/禁用密钥功能 (2h)
   - Type: Implementation
   - Dependencies: T-5.2.3
5. **T-5.2.5**: 实现密钥使用统计API和实时计算 (4h)
   - Type: Implementation
   - Dependencies: T-5.2.4
6. **T-5.2.6**: 前端:在KeyForm中添加速率限制配置 (3h)
   - Type: Implementation
   - Dependencies: T-5.2.5, US-5.1前端完成
7. **T-5.2.7**: 前端:在KeyList中显示使用统计和启用/禁用状态 (3h)
   - Type: Implementation
   - Dependencies: T-5.2.6
8. **T-5.2.8**: 编写单元测试验证速率限制逻辑 (4h)
   - Type: Testing
   - Dependencies: T-5.2.5
9. **T-5.2.9**: 集成测试验证限流和启用/禁用功能 (3h)
   - Type: Testing
   - Dependencies: T-5.2.8

**Definition of Done**:
- [ ] RPM限制正确工作
- [ ] RPD限制正确工作
- [ ] 超限返回429和重置头正确
- [ ] 请求统计正确
- [ ] 启用/禁用功能正常
- [ ] 前端显示正确
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] 代码已审查

---

### US-5.3: 密钥使用统计
**Epic**: Epic 5 - API密钥管理
**Points**: 5
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 查看每个密钥的使用情况
So that 我可以监控不同应用的调用情况

**Acceptance Criteria**:
- [ ] 显示今日请求数
- [ ] 显示今日Token消耗
- [ ] 显示今日预估成本
- [ ] 显示最后使用时间
- [ ] 支持按时间范围查询历史统计

**Technical Notes**:
- Implementation approach: 聚合request_logs数据,按密钥和时间范围统计
- Components affected: 监控服务、前端密钥管理
- API endpoints: GET /admin/api/keys/{id}/statistics
- Database changes: 无(使用request_logs聚合)

**Tasks**:
1. **T-5.3.1**: 后端:实现密钥使用统计查询逻辑 (4h)
   - Type: Implementation
   - Dependencies: US-5.2完成, US-7.1完成
2. **T-5.3.2**: 后端:实现按时间范围筛选的历史统计 (3h)
   - Type: Implementation
   - Dependencies: T-5.3.1
3. **T-5.3.3**: 前端:在KeyDetail中显示今日统计数据 (3h)
   - Type: Implementation
   - Dependencies: T-5.3.2
4. **T-5.3.4**: 前端:实现时间范围选择器和历史趋势图表 (4h)
   - Type: Implementation
   - Dependencies: T-5.3.3
5. **T-5.3.5**: 编写单元测试验证统计计算逻辑 (3h)
   - Type: Testing
   - Dependencies: T-5.3.2
6. **T-5.3.6**: E2E测试验证统计显示功能 (2h)
   - Type: Testing
   - Dependencies: T-5.3.5

**Definition of Done**:
- [ ] 今日统计数据正确
- [ ] 历史统计查询正确
- [ ] 时间范围筛选正常
- [ ] 前端图表正确显示
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-6.1: 实时数据展示
**Epic**: Epic 6 - 数据统计
**Points**: 8
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 在仪表盘看到实时统计数据
So that 我能及时了解系统状态

**Acceptance Criteria**:
- [ ] 顶部4个指标卡片: 总请求数、成功率、P99延迟、今日成本
- [ ] 显示环比变化百分比(绿色↑/红色↓)
- [ ] 数据每30秒自动刷新
- [ ] 支持点击卡片查看详情

**Technical Notes**:
- Implementation approach: 定时聚合统计数据 + 前端轮询
- Components affected: 监控服务、前端仪表盘
- API endpoints: GET /admin/api/statistics/summary
- Database changes: statistics表(按时段聚合)

**Tasks**:
1. **T-6.1.1**: 设计统计数据定时聚合任务(@Scheduled) (3h)
   - Type: Design
   - Dependencies: US-7.1完成
2. **T-6.1.2**: 实现StatisticsService,聚合request_logs数据 (5h)
   - Type: Implementation
   - Dependencies: T-6.1.1
3. **T-6.1.3**: 实现GET /admin/api/statistics/summary端点 (3h)
   - Type: Implementation
   - Dependencies: T-6.1.2
4. **T-6.1.4**: 实现环比变化计算 (昨日数据对比) (3h)
   - Type: Implementation
   - Dependencies: T-6.1.3
5. **T-6.1.5**: 前端:集成实时数据刷新(复用US-3.1的自动刷新) (2h)
   - Type: Implementation
   - Dependencies: T-6.1.4, US-3.1完成
6. **T-6.1.6**: 编写单元测试验证聚合统计逻辑 (4h)
   - Type: Testing
   - Dependencies: T-6.1.4
7. **T-6.1.7**: 性能测试验证聚合查询性能 (3h)
   - Type: Testing
   - Dependencies: T-6.1.6
8. **T-6.1.8**: 更新文档说明统计数据更新机制 (2h)
   - Type: Documentation
   - Dependencies: T-6.1.7

**Definition of Done**:
- [ ] 4个核心指标正确计算
- [ ] 环比变化计算准确
- [ ] 数据聚合任务正常执行
- [ ] 前端自动刷新正常
- [ ] 单元测试覆盖率 > 80%
- [ ] 性能测试通过
- [ ] 代码已审查
- [ ] 文档已更新

---

### US-6.2: 时间范围筛选
**Epic**: Epic 6 - 数据统计
**Points**: 5
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 查看不同时间范围的统计数据
So that 我可以分析历史趋势

**Acceptance Criteria**:
- [ ] 支持预设时间范围: 今日/昨日/最近7天/最近30天
- [ ] 支持自定义时间范围选择器
- [ ] 切换时间范围后所有图表同步更新

**Technical Notes**:
- Implementation approach: 时间选择器组件 + 后端查询参数
- Components affected: 监控服务、前端仪表盘
- API endpoints: GET /admin/api/statistics/summary?startTime=&endTime=
- Database changes: 无

**Tasks**:
1. **T-6.2.1**: 后端:修改统计API支持自定义时间范围参数 (3h)
   - Type: Implementation
   - Dependencies: US-6.1完成
2. **T-6.2.2**: 前端:实现TimeRangeSelector组件 (4h)
   - Type: Implementation
   - Dependencies: T-6.2.1
3. **T-6.2.3**: 前端:集成时间范围选择器到仪表盘 (3h)
   - Type: Implementation
   - Dependencies: T-6.2.2
4. **T-6.2.4**: 前端:实现时间范围切换后的图表同步更新 (3h)
   - Type: Implementation
   - Dependencies: T-6.2.3
5. **T-6.2.5**: 前端:添加加载状态和错误处理 (2h)
   - Type: Implementation
   - Dependencies: T-6.2.4
6. **T-6.2.6**: 编写单元测试验证时间范围查询逻辑 (3h)
   - Type: Testing
   - Dependencies: T-6.2.1
7. **T-6.2.7**: E2E测试验证时间范围筛选功能 (2h)
   - Type: Testing
   - Dependencies: T-6.2.6

**Definition of Done**:
- [ ] 预设时间范围正常工作
- [ ] 自定义时间范围选择器正常
- [ ] 图表同步更新正常
- [ ] 加载状态正确
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-7.1: 日志记录与存储
**Epic**: Epic 7: 请求日志管理
**Points**: 8
**Priority**: Medium

**User Story**:
As a 系统管理员
I want to 所有请求都被自动记录
So that 可以追溯和审计

**Acceptance Criteria**:
- [ ] 记录所有请求的基本信息(时间、状态码、延迟、模型、渠道)
- [ ] 记录Token使用量和成本
- [ ] 记录错误信息(如果有)
- [ ] 日志存储到SQLite数据库
- [ ] 默认保留最近30天日志
- [ ] 支持配置是否存储请求/响应体

**Technical Notes**:
- Implementation approach: AOP切面拦截请求 + 异步写入
- Components affected: 监控服务、日志中间件
- API endpoints: 无(内部功能)
- Database changes: request_logs表

**Tasks**:
1. **T-7.1.1**: 设计RequestLog实体和Repository,定义数据模型 (3h)
   - Type: Design
   - Dependencies: 无
2. **T-7.1.2**: 实现AOP切面拦截所有API请求 (4h)
   - Type: Implementation
   - Dependencies: T-7.1.1
3. **T-7.1.3**: 实现异步日志写入机制(@Async) (3h)
   - Type: Implementation
   - Dependencies: T-7.1.2
4. **T-7.1.4**: 实现Token使用量和成本计算逻辑 (4h)
   - Type: Implementation
   - Dependencies: T-7.1.3
5. **T-7.1.5**: 实现日志定时清理任务(30天后自动删除) (3h)
   - Type: Implementation
   - Dependencies: T-7.1.4
6. **T-7.1.6**: 添加配置项控制是否存储请求/响应体 (2h)
   - Type: Implementation
   - Dependencies: T-7.1.5
7. **T-7.1.7**: 编写单元测试验证日志记录逻辑 (4h)
   - Type: Testing
   - Dependencies: T-7.1.6
8. **T-7.1.8**: 压力测试验证异步写入性能 (3h)
   - Type: Testing
   - Dependencies: T-7.1.7
9. **T-7.1.9**: 更新文档说明日志配置和清理策略 (2h)
   - Type: Documentation
    - Dependencies: T-7.1.8

**Definition of Done**:
- [ ] 所有请求正确记录
- [ ] 异步写入正常工作
- [ ] Token和成本计算准确
- [ ] 定时清理任务正常
- [ ] 配置项有效
- [ ] 单元测试覆盖率 > 85%
- [ ] 性能测试通过
- [ ] 代码已审查
- [ ] 文档已更新

---

### US-7.2: 日志查询与筛选
**Epic**: Epic 7: 请求日志管理
**Points**: 2
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 按多种条件筛选日志
So that 我可以快速找到需要的记录

**Acceptance Criteria**:
- [ ] 支持按时间范围筛选
- [ ] 支持按状态码筛选(全部/成功/失败)
- [ ] 支持按模型筛选
- [ ] 支持按渠道筛选
- [ ] 支持按API密钥筛选
- [ ] 支持按错误类型筛选(超时/限流/认证失败等)

**Technical Notes**:
- Implementation approach: JPA动态查询 + 前端筛选组件
- Components affected: 监控服务、前端日志页面
- API endpoints: GET /admin/api/logs (添加查询参数)
- Database changes: 无

**Tasks**:
1. **T-7.2.1**: 后端:实现带筛选条件的日志查询API (3h)
   - Type: Implementation
   - Dependencies: US-7.1完成
2. **T-7.2.2**: 前端:实现LogFilter组件,支持多维度筛选 (4h)
   - Type: Implementation
   - Dependencies: T-7.2.1
3. **T-7.2.3**: 前端:集成筛选器到日志查询页面 (2h)
   - Type: Implementation
   - Dependencies: T-7.2.2
4. **T-7.2.4**: 编写单元测试验证筛选逻辑 (2h)
   - Type: Testing
   - Dependencies: T-7.2.3
5. **T-7.2.5**: 更新文档说明筛选功能 (1h)
   - Type: Documentation
   - Dependencies: T-7.2.4

**Definition of Done**:
- [ ] 所有筛选条件正常工作
- [ ] 查询性能良好
- [ ] 前端筛选器易用
- [ ] 单元测试覆盖率 > 80%
- [ ] 代码已审查
- [ ] 文档已更新

---

### US-7.3: 日志详情查看
**Epic**: Epic 7: 请求日志管理
**Points**: 3
**Priority**: Medium

**User Story**:
As a 独立开发者Alex
I want to 查看单条日志的详细信息
So that 我可以排查问题

**Acceptance Criteria**:
- [ ] 点击日志行打开详情对话框
- [ ] 显示完整请求信息(headers, body)
- [ ] 显示完整响应信息(headers, body)
- [ ] 显示转换前后的请求对比(如果涉及协议转换)
- [ ] 显示错误堆栈(如果有)
- [ ] 支持复制请求/响应内容

**Technical Notes**:
- Implementation approach: 详情API + Modal对话框组件
- Components affected: 监控服务、前端日志页面
- API endpoints: GET /admin/api/logs/{id}
- Database changes: 无

**Tasks**:
1. **T-7.3.1**: 后端:实现日志详情查询API (2h)
   - Type: Implementation
   - Dependencies: US-7.2完成
2. **T-7.3.2**: 前端:创建LogDetailModal组件 (4h)
   - Type: Implementation
   - Dependencies: T-7.3.1
3. **T-7.3.3**: 前端:实现请求/响应内容展示和格式化(高亮) (3h)
   - Type: Implementation
   - Dependencies: T-7.3.2
4. **T-7.3.4**: 前端:实现复制请求/响应内容功能 (2h)
   - Type: Implementation
   - Dependencies: T-7.3.3
5. **T-7.3.5**: 编写单元测试验证详情API (2h)
   - Type: Testing
   - Dependencies: T-7.3.1
6. **T-7.3.6**: E2E测试验证日志详情查看功能 (2h)
   - Type: Testing
   - Dependencies: T-7.3.5

**Definition of Done**:
- [ ] 日志详情正确显示
- [ ] 请求/响应格式化美观
- [ ] 复制功能正常
- [ ] 单元测试覆盖率 > 80%
- [ ] E2E测试通过
- [ ] 代码已审查

---

### US-8.1: 查询可用模型列表
**Epic**: Epic 8: 模型列表接口
**Points**: 5
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 调用`GET /v1/models`获取所有可用的模型
So that 我的SDK可以自动发现可用模型,无需硬编码

**Acceptance Criteria**:
- [ ] 支持`GET /v1/models`端点(OpenAI格式)
- [ ] 只返回enabled=true的渠道对应的模型
- [ ] 模型列表自动去重(多个渠道使用同一模型时只显示一次)
- [ ] 同时显示真实模型名和别名(如果设置了别名)
- [ ] 返回OpenAI标准格式
- [ ] 接口响应时间 < 50ms
- [ ] 支持API密钥认证

**Technical Notes**:
- Implementation approach: 查询channels表,聚合模型列表
- Components affected: 路由服务、统一API层
- API endpoints: GET /v1/models
- Database changes: 无

**Tasks**:
1. **T-8.1.1**: 设计模型列表查询逻辑和数据模型 (2h)
   - Type: Design
   - Dependencies: US-4.2完成, US-4.3完成
2. **T-8.1.2**: 实现ModelService,查询enabled=true的渠道 (3h)
   - Type: Implementation
   - Dependencies: T-8.1.1
3. **T-8.1.3**: 实现模型去重和别名映射逻辑 (3h)
   - Type: Implementation
   - Dependencies: T-8.1.2
4. **T-8.1.4**: 实现GET /v1/models端点,返回OpenAI标准格式 (4h)
   - Type: Implementation
   - Dependencies: T-8.1.3
5. **T-8.1.5**: 集成API密钥认证中间件 (2h)
   - Type: Implementation
   - Dependencies: T-8.1.4
6. **T-8.1.6**: 编写单元测试验证模型列表逻辑 (3h)
   - Type: Testing
   - Dependencies: T-8.1.5
7. **T-8.1.7**: 性能测试验证响应时间 < 50ms (3h)
   - Type: Testing
   - Dependencies: T-8.1.6
8. **T-8.1.8**: 更新API文档说明接口格式 (2h)
   - Type: Documentation
   - Dependencies: T-8.1.7

**Definition of Done**:
- [ ] 模型列表正确返回
- [ ] 只包含enabled=true的渠道
- [ ] 模型去重正确
- [ ] 别名映射正确
- [ ] OpenAI格式标准
- [ ] 响应时间 < 50ms
- [ ] API认证正常
- [ ] 单元测试覆盖率 > 85%
- [ ] 性能测试通过
- [ ] API文档已更新
- [ ] 代码已审查

---

### US-8.2: 模型别名调用
**Epic**: Epic 8: 模型列表接口
**Points**: 3
**Priority**: High

**User Story**:
As a 独立开发者Alex
I want to 使用自定义别名调用模型
So that 我可以用简短的名称替代复杂的模型名

**Acceptance Criteria**:
- [ ] 支持在chat/completions请求中使用别名
- [ ] 支持在messages请求中使用别名
- [ ] 别名解析到真实模型后正常路由
- [ ] 别名全局唯一性校验
- [ ] 别名修改后立即生效

**Technical Notes**:
- Implementation approach: 路由服务中的别名预处理逻辑
- Components affected: 路由服务、调度层
- API endpoints: POST /v1/chat/completions, POST /v1/messages
- Database changes: 无(复用channels.model_alias)

**Tasks**:
1. **T-8.2.1**: 实现路由服务中的别名解析逻辑 (3h)
   - Type: Implementation
   - Dependencies: US-4.3完成
2. **T-8.2.2**: 集成到POST /v1/chat/completions端点 (2h)
   - Type: Implementation
   - Dependencies: T-8.2.1
3. **T-8.2.3**: 集成到POST /v1/messages端点 (2h)
   - Type: Implementation
   - Dependencies: T-8.2.2
4. **T-8.2.4**: 验证别名解析缓存实时更新 (2h)
   - Type: Testing
   - Dependencies: T-8.2.3
5. **T-8.2.5**: 编写单元测试验证别名调用逻辑 (3h)
   - Type: Testing
   - Dependencies: T-8.2.4
6. **T-8.2.6**: 集成测试验证完整别名调用流程 (3h)
   - Type: Testing
   - Dependencies: T-8.2.5
7. **T-8.2.7**: 更新API文档说明别名调用方式 (2h)
   - Type: Documentation
   - Dependencies: T-8.2.6

**Definition of Done**:
- [ ] 别名解析正确
- [ ] 聊天请求支持别名
- [ ] Messages请求支持别名
- [ ] 别名唯一性校验有效
- [ ] 别名修改立即生效
- [ ] 单元测试覆盖率 > 85%
- [ ] 集成测试通过
- [ ] API文档已更新
- [ ] 代码已审查

---

## Sprint Plan

### Sprint 1 (Weeks 1-2)
**Sprint Goal**: 建立核心架构和基础功能,完成统一API层和协议转换,建立密钥认证体系
**Planned Velocity**: 44 points

#### Committed Stories:
| Story ID | Title | Points | Priority | Epic |
|----------|-------|--------|----------|------|
| US-5.1 | API密钥生成 | 8 | High | Epic 5 |
| US-5.2 | API密钥权限配置 | 8 | High | Epic 5 |
| US-1.1 | OpenAI协议接入Anthropic模型 | 8 | High | Epic 1 |
| US-1.2 | Anthropic协议接入OpenAI模型 | 8 | High | Epic 1 |
| US-1.3 | 协议兼容性处理 | 8 | High | Epic 1 |
| US-4.1 | 提供商配置 | 8 | High | Epic 4 |

#### Key Deliverables:
- API密钥管理系统(生成、存储、认证)
- OpenAI ↔ Anthropic双向协议转换
- 提供商配置管理
- 基础认证中间件

#### Dependencies:
- Spring Boot项目初始化
- 数据库Schema设计
- OpenAI和Anthropic SDK集成

#### Risks:
- **协议转换复杂度**: 可能超过预期,需要进行充分测试
- **加密密钥管理**: 需要确保密钥安全存储和使用

### Sprint 2 (Weeks 3-4)
**Sprint Goal**: 完成渠道管理、权重调度和模型列表功能,实现智能路由和故障转移基础
**Planned Velocity**: 44 points

#### Committed Stories:
| Story ID | Title | Points | Priority | Epic |
|----------|-------|--------|----------|------|
| US-4.2 | 渠道创建与配置 | 8 | High | Epic 4 |
| US-4.3 | 模型启用与别名 | 8 | High | Epic 4 |
| US-2.1 | 加权轮询调度 | 8 | High | Epic 2 |
| US-8.1 | 查询可用模型列表 | 5 | High | Epic 8 |
| US-8.2 | 模型别名调用 | 3 | High | Epic 8 |
| US-5.3 | 密钥使用统计 | 5 | High | Epic 5 |
| US-2.2 | 渠道健康检查与故障转移 | 13 | High | Epic 2 |

#### Key Deliverables:
- 渠道配置、创建、管理完整功能
- 加权轮询调度算法
- 模型列表接口(符合OpenAI标准)
- 健康检查和故障转移机制
- 前端渠道管理页面

#### Dependencies:
- Sprint 1完成(基础架构和API转换)
- 管理后台基础搭建

#### Risks:
- **调度算法正确性**: 需要充分测试权重分配
- **健康检查误判**: 可能导致不必要的渠道切换

### Sprint 3 (Weeks 5-6)
**Sprint Goal**: 完成可视化后台和请求日志管理,提供完整的监控和运维能力
**Planned Velocity**: 42 points

#### Committed Stories:
| Story ID | Title | Points | Priority | Epic |
|----------|-------|--------|----------|------|
| US-3.2 | 渠道管理界面 | 13 | Medium | Epic 3 |
| US-7.1 | 日志记录与存储 | 8 | Medium | Epic 7 |
| US-7.2 | 日志查询与筛选 | 2 | Medium | Epic 7 |
| US-7.3 | 日志详情查看 | 3 | Medium | Epic 7 |
| US-3.3 | 请求日志查询 | 8 | Medium | Epic 3 |
| US-6.1 | 实时数据展示 | 8 | Medium | Epic 6 |

#### Key Deliverables:
- 完整的渠道管理UI
- 请求日志记录、查询、筛选
- 日志详情查看和CSV导出
- 实时统计数据展示

#### Dependencies:
- Sprint 2完成(渠道管理后端API)
- 数据库Schema稳定

#### Risks:
- **日志性能**: 大量日志写入可能影响性能,需要异步处理
- **前端复杂度**: 多个管理页面可能超时

### Sprint 4 (Weeks 7-8)
**Sprint Goal**: 完成仪表盘、时间范围筛选和整体优化,达成MVP完整功能
**Planned Velocity**: 38 points

#### Committed Stories:
| Story ID | Title | Points | Priority | Epic |
|----------|-------|--------|----------|------|
| US-3.1 | 仪表盘数据概览 | 13 | Medium | Epic 3 |
| US-6.2 | 时间范围筛选 | 5 | Medium | Epic 6 |
| 技术债务 | 性能优化和代码重构 | 8 | - | - |
| 技术债务 | 集成测试完善 | 10 | - | - |
| 技术债务 | 文档完善和Docker打包 | 12 | - | - |

#### Key Deliverables:
- 完整的仪表盘数据概览
- 时间范围筛选功能
- 性能优化达标(延迟 < 100ms P99)
- 完善的集成测试覆盖
- 完整的API文档和部署文档
- Docker镜像构建和发布

#### Dependencies:
- Sprint 3完成(管理后台和日志)
- 所有核心功能完成

#### Risks:
- **性能不达标**: 可能需要额外优化时间
- **集成测试遗漏**: 可能需要补充测试用例

---

## Critical Path

### Sequence of Critical Tasks:
1. **Sprint 1**: 基础架构 → API认证 → 协议转换 → 提供商配置
2. **Sprint 2**: 渠道配置 → 权重调度 → 健康检查 → 模型列表接口
3. **Sprint 3**: 日志记录 → 渠道管理UI → 请求日志查询 → 统计数据
4. **Sprint 4**: 仪表盘 → 时间范围筛选 → 性能优化 → 测试完善 → 文档

### Potential Bottlenecks:
- **协议转换(Sprint 1)**: 复杂度高,需要充分测试
  - Mitigation: 提前开始单元测试,使用Mock测试
- **健康检查(Sprint 2)**: 故障转移逻辑复杂
  - Mitigation: 集成测试优先,模拟各种故障场景
- **性能优化(Sprint 4)**: 可能暴露之前的设计问题
  - Mitigation: Sprint 2和3期间就进行性能监控,早期发现问题
- **前端工作量(Sprint 3)**: 多个管理页面并行开发
  - Mitigation: 复用组件(shadcn/ui),分阶段交付

---

## Risk Register

| Risk | Probability | Impact | Mitigation Strategy | Owner | Status |
|------|------------|--------|-------------------|--------|--------|
| **协议转换bug导致请求失败** | Medium | High | - 单元测试覆盖90%+<br>- 集成测试覆盖主要场景<br>- 灰度发布策略 | Backend Team | Open |
| **SQLite性能瓶颈** | Low | Medium | - 启用WAL模式<br>- 批量写入日志<br>- 设置日志保留策略(30天自动清理)<br>- 个人开发者场景，单库完全满足需求 | Backend Team | Open |
| **提供商API变更** | Low | High | - 抽象转换器接口<br>- 监控提供商变更日志<br>- 版本化API适配器 | Backend Team | Open |
| **流式响应内存泄漏** | Medium | High | - 使用Stream pipeline<br>- 设置超时机制<br>- 压力测试验证<br>- 内存监控告警 | Backend Team | Open |
| **密钥泄露** | Low | Critical | - 加密存储(AES-256-GCM)<br>- 审计日志<br>- 环境变量注入<br>- 管理后台密码保护 | Security Lead | Open |
| **单点故障** | Medium | High | - 多渠道备份<br>- 自动故障转移<br>- 健康检查机制 | Backend Team | Open |
| **配置错误导致服务不可用** | Medium | Medium | - 配置验证(保存前)<br>- 提供配置导入导出<br>- 配置回滚功能 | Backend Team | Open |
| **日志数据量过大** | High | Medium | - 自动清理30天前日志<br>- 可选的日志采样<br>- 配置存储策略开关 | Backend Team | Open |
| **前端开发进度滞后** | Medium | Medium | - 复用shadcn/ui组件<br>- 优先实现核心功能<br>- 后端API先完成 | Frontend Team | Open |
| **性能目标未达成** | Medium | Medium | - 早期性能测试<br>- 压力测试工具准备<br>- 预留优化时间 | Backend Team | Open |
| **集成覆盖不足导致回归** | Medium | Medium | - 每个Sprint完成后进行集成测试<br>- 关键流程端到端测试<br>- 自动化测试覆盖 | QA Team | Open |
| **Docker打包问题** | Low | Medium | - 提前准备Dockerfile<br>- 多阶段构建验证<br>- 本地测试通过 | DevOps | Open |

---

## Dependencies

### Internal Dependencies:
- **US-5.1 (API密钥生成)** 必须在 **US-1.1, US-1.2 (协议转换)** 之前完成,因为API调用需要认证
- **US-4.1, US-4.2 (渠道配置)** 必须在 **US-2.1, US-2.2 (调度)** 之前完成,调度器依赖渠道数据
- **US-2.1 (加权调度)** 必须在 **US-2.2 (健康检查)** 之前完成,故障转移依赖调度器
- **US-7.1 (日志记录)** 必须在 **US-6.1, US-6.2, US-3.1 (统计展示, US-5.3 统计)** 之前完成,统计数据来源于日志
- **US-7.1, US-7.2, US-7.3 (日志)** 必须在 **US-3.3 (日志查询)** 之前完成,前端依赖后端API
- **US-4.2, US-4.3 (渠道和别名)** 必须在 **US-8.1, US-8.2 (模型列表)** 之前完成,模型列表来源于渠道配置
- **后端API开发** 必须在 **前端页面开发** 之前完成,前端依赖后端接口

### External Dependencies:
- **OpenAI API集成**: 需要有效的API Key进行测试
- **Anthropic API集成**: 需要有效的API Key进行测试
- **Spring Boot 3.5.8**: 框架版本稳定性
- **React 18 + shadcn/ui**: 前端框架和组件库可用性
- **无第三方审核依赖**: MVP由单一团队开发,不受外部审核阻塞

---

## Technical Debt Allocation

### Planned Technical Debt:
- **Sprint 4**: 性能优化和代码重构 (8 points)
  - 对象: 响应时间优化,内存优化,代码简化
  - 理由: MVP交付前需要确保性能目标达成

- **Sprint 4**: 集成测试完善 (10 points)
  - 对象: 补充端到端测试,API集成测试
  - 理由: 确保MVP质量,降低回归风险

- **Sprint 4**: 文档完善和Docker打包 (12 points)
  - 对象: API文档,部署文档,Dockerfile
  - 理由: MVP交付必须包含完整文档

### Future Technical Debt (v1.1+):
- 考虑迁移到响应式架构(Spring WebFlux)以提升并发能力
- 考虑引入Redis作为分布式缓存
- 考虑迁移到PostgreSQL/MySQL以支持水平扩展
- 考虑实现OpenTelemetry分布式追踪
- 考虑实现自动化CI/CD流水线

---

## Testing Strategy

### Test Coverage by Sprint:
- **Sprint 1**: 单元测试覆盖核心认证和协议转换逻辑(目标 > 85%)
- **Sprint 2**: 单元测试覆盖调度和健康检查逻辑(目标 > 85%),集成测试覆盖渠道管理
- **Sprint 3**: 单元测试覆盖日记和统计逻辑(目标 > 80%),E2E测试覆盖前端页面
- **Sprint 4**: 完善集成测试(核心流程100%覆盖),E2E测试覆盖完整用户旅程,性能测试验证P99延迟

### Test Automation Plan:
- **CI/CD pipeline设置**: Sprint 1后期 (GitHub Actions或Jenkins)
- **自动化单元测试**: 所有Sprint并行开发 (JUnit 5 + Vitest)
- **自动化集成测试**: Sprint 2开始 (TestContainers + Supertest)
- **自动化E2E测试**: Sprint 3开始 (Playwright或Cypress)
- **性能测试**: Sprint 4 (JMeter或Gatling)

### Test Environment:
- **单元测试**: H2内存数据库
- **集成测试**: TestContainers启动临时容器(SQLite)
- **E2E测试**: 完整的Docker环境
- **性能测试**: 独立的性能测试环境

---

## Resource Requirements

### Development Team:
- **Full-stack Developer**: 1 - 负责Spring Boot后端和React前端核心功能
- **Backend Developer**: 1 - 负责调度、协议转换、监控服务等后端逻辑
- **Frontend Developer**: 1 (兼职或部分时间) - 负责UI组件和页面实现

### Support Requirements:
- **DevOps**: 低介入 - Docker打包和部署脚本由开发团队完成
- **QA**: 中介入 - Sprint 3和4参与E2E测试和性能测试
- **UX/UI**: 低介入 - 复用shadcn/ui标准设计,无需深度UX设计

### Time Commitment:
- **Sprint Planning**: 每Sprint开始时4小时
- **Daily Standup**: 每天15分钟
- **Sprint Review**: 每Sprint结束时2小时
- **Sprint Retrospective**: 每Sprint结束时1.5小时
- **Backlog Refinement**: 每Sprint中间2小时

---

## Success Metrics

### Sprint Success Criteria:
- **Sprint goal achievement rate**: >90% (每个Sprint至少完成90%承诺的Story Points)
- **Velocity consistency**: ±10% (各SprintVelocity波动在10%以内)
- **Bug escape rate**: <5% (回归测试发现的bug数量)
- **Technical debt ratio**: <20% (技术债务占总体工时比例)

### Feature Success Criteria:
- **所有验收标准**: 10个MVP功能的全部Acceptance Criteria 100%满足
- **性能要求**:
  - 协议转换延迟 < 10ms (P99)
  - API网关延迟 < 100ms (P99)
  - 吞吐量 ≥ 1000 RPM
  - 并发连接 ≥ 1000 (SSE流式响应)
- **安全要求**:
  - API密钥SHA256哈希存储
  - 提供商密钥AES-256-GCM加密存储
  - HTTPS传输(生产环境)
  - 速率限制有效
- **可用性要求**:
  - 系统稳定运行7天无重大bug
  - 故障检测 < 90秒
  - 故障切换 < 5秒
- **文档完整性**:
  - API文档完整
  - 快速开始指南
  - 部署文档
  - 配置示例完整

---

## Recommendations

### For Product Owner:
1. **监控MVP进度**: 每Sprint Review检查验收标准完成情况
2. **准备测试Key**: 预先获取OpenAI和Anthropic的测试API Key
3. **用户测试**: Sprint 4邀请种子用户进行易用性测试(10分钟上手目标验证)
4. **反馈收集**: MVP发布后收集用户反馈,规划v1.1路线图

### For Development Team:
1. **并行开发**: Backend API先完成,前端后续跟进
2. **组件复用**: 前端充分复用shadcn/ui,避免重复开发
3. **测试优先**: 每个Story完成时立即编写测试,不要堆积
4. **性能监控**: Sprint 2开始就进行性能测试,早期发现问题
5. **文档同步**: 每个Sprint结束时更新相关文档

### For Stakeholders:
1. **预期管理**: MVP是功能可用性优先,性能和规模优化在后续版本
2. **测试环境**: 提供稳定的测试环境,确保外部依赖可用
3. **发布准备**: Sprint 4开始准备MVP发布计划和营销材料
4. **持续支持**: MVP发布后准备快速响应用户问题和bug修复

---

## Appendix

### Estimation Guidelines Used:
- **1 point**: Trivial change, <2 hours - 简单的配置修改或文档更新
- **2 points**: Simple feature, well understood, 2-4 hours - 小功能,已知实现路径
- **3 points**: Moderate complexity, some unknowns, 4-6 hours - 中等复杂度,有一定不确定性
- **5 points**: Complex feature, multiple components, 6-10 hours - 复杂功能,涉及多个模块
- **8 points**: Very complex, significant unknowns, 2-3 days - 很复杂,有较多不确定性
- **13 points**: Should be broken down further - 需要进一步拆分,史诗级或复杂度极高
- **21 points**: Epic level, must be decomposed - 史诗级,必须拆分成多个Story

### Velocity Assumptions:
- **Based on**: 行业标准和全栈开发团队经验(2-3人团队)
- **Factors considered**:
  - 学习曲线: Spring Boot 3.x + React 18 + TypeScript
  - 技术复杂度: 协议转换、调度算法、健康检查
  - 测试工作量: 单元测试、集成测试、E2E测试、性能测试
  - 文档工作量: API文档、部署文档、用户指南
  - 技术债务预留: 每Sprint 10-20%容量用于优化和重构

### Agile Ceremonies Schedule:
- **Daily Standup**: 15分钟每日上午10:00
- **Sprint Planning**: 4小时每Sprint开始时(第一个工作日)
- **Sprint Review**: 2小时每Sprint结束时(最后一个工作日上午)
- **Sprint Retrospective**: 1.5小时每Sprint结束时(最后一个工作日下午)
- **Backlog Refinement**: 2小时每Sprint中间(第二个周三)

### Sprint Deliverables Summary:

**Sprint 1**:
- ✅ 项目基础架构搭建
- ✅ API密钥管理系统
- ✅ OpenAI ↔ Anthropic双向协议转换
- ✅ 提供商配置管理
- ✅ 单元测试覆盖率 > 85%

**Sprint 2**:
- ✅ 渠道配置、创建、管理完整功能
- ✅ 加权轮询调度算法
- ✅ 健康检查和故障转移机制
- ✅ 模型列表接口(符合OpenAI标准)
- ✅ 前端渠道管理页面
- ✅ 集成测试覆盖核心流程

**Sprint 3**:
- ✅ 完整的渠道管理UI(列表、创建、编辑、删除)
- ✅ 请求日志记录、查询、筛选、详情查看
- ✅ CSV导出功能
- ✅ 实时统计数据展示(4个核心指标)
- ✅ 前端响应式设计
- ✅ E2E测试覆盖主要用户旅程

**Sprint 4**:
- ✅ 完整的仪表盘数据概览(环比变化、自动刷新)
- ✅ 时间范围筛选功能
- ✅ 性能优化达标(P99延迟 < 100ms)
- ✅ 完善的集成测试(核心流程100%覆盖)
- ✅ 完整的API文档
- ✅ 快速开始指南
- ✅ 部署文档和Docker镜像
- ✅ MVP完整功能交付

### Total Estimated Effort:
- **Total Story Points**: 168 points
- **Estimated Duration**: 8 weeks (4 sprints × 2 weeks)
- **Team Capacity Assumption**: 40-50 points/sprint
- **Buffer for Unknowns**: Built-in to story point estimates

---

**Document Version**: 1.0-MVP
**Date**: 2025-01-15
**Author**: BMAD Scrum Master (Automated)
**Based on**:
  - PRD v1.0.0-MVP (`.docs/01-product-requirements-mvp.md`)
  - Architecture v1.0-MVP (`.docs/02-system-architecture-mvp.md`)
**Quality Score**: 95/100
