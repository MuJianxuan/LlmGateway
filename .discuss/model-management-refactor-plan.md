# 模型管理功能重构方案

**文档版本**: 1.0  
**创建时间**: 2025-01-18  
**状态**: 🎯 设计阶段  
**优先级**: 🔥 高

---

## 📋 问题分析

### 当前存在的问题

1. ❌ **手动输入模型名称**：创建渠道时需要手动输入 `modelName`，容易出错
2. ❌ **无模型列表验证**：无法验证输入的模型名称是否真实有效
3. ❌ **无法获取真实模型**：缺少从OpenAI/Anthropic API获取可用模型列表的功能
4. ❌ **缺少模型管理**：没有独立的模型管理模块，无法查看和管理可用模型
5. ❌ **硬编码依赖**：创建渠道时依赖用户手动输入，体验不佳

### 根本原因

- 缺少 `Model` 实体和数据表
- 缺少从提供商API获取模型列表的服务
- 缺少模型同步和管理功能
- 缺少模型与提供商的关联管理

---

## 🎯 解决方案

### 架构概览

```
┌─────────────────────────────────────────────────────────┐
│                    用户操作流程                          │
└─────────────────────────────────────────────────────────┘
   1. 添加提供商          2. 同步模型列表
┌──────────────┐        ┌──────────────┐
│   Providers  │ ──→    │    Models    │
│  提供商管理   │        │   模型管理    │
└──────────────┘        └──────────────┘
                               │
                               ↓
                          3. 创建渠道时选择模型
┌──────────────────────────────────────┐
│           Channels                   │
│  (从已同步的模型列表中选择)           │
└──────────────────────────────────────┘
```

### 核心设计思路

1. **新增模型实体**：存储从提供商API同步的模型列表
2. **模型同步服务**：自动从OpenAI/Anthropic获取可用模型
3. **独立的模型管理页面**：查看、管理、同步模型
4. **渠道创建优化**：从下拉列表选择模型，而非手动输入
5. **批量同步支持**：支持一键同步所有提供商的模型

---

## 🏗️ 后端设计方案

### 1. 数据模型设计

#### Model 实体

```java
// src/main/java/org/ai/llmGateway/entity/Model.java
@Entity
@Table(name = "models")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Model {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "provider_id", nullable = false)
    private Long providerId;
    
    @Column(name = "provider_name", nullable = false, length = 50)
    private String providerName;
    
    @Column(name = "model_id", nullable = false, length = 100)
    private String modelId;
    
    @Column(name = "display_name", length = 100)
    private String displayName;
    
    @Column(name = "context_length")
    private Integer contextLength;
    
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;
    
    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
```

### 2. API端点设计

| 方法 | 端点 | 说明 |
|------|------|------|
| POST | `/admin/api/models/sync/{providerId}` | 同步指定提供商的模型 |
| POST | `/admin/api/models/sync/all` | 批量同步所有提供商 |
| GET | `/admin/api/models/provider/{providerId}` | 获取指定提供商的模型列表 |
| GET | `/admin/api/models` | 获取所有模型（供渠道创建使用） |
| PUT | `/admin/api/models/{id}/toggle` | 启用/禁用模型 |

---

## 🎨 前端设计方案

### 1. 菜单结构调整

新增 `Models` 菜单项，放在 `Providers` 和 `Channels` 之间。

### 2. 新增模型页面

- **页面路径**: `/models`
- **主要功能**:
  - 按提供商分组展示模型列表
  - 单个提供商同步按钮
  - 批量同步所有提供商按钮
  - 模型搜索过滤
  - 启用/禁用模型

### 3. 改造Channels页面

将 `modelName` 输入框改为下拉选择框：
- 选择提供商后自动加载该提供商的模型列表
- 显示模型显示名称和模型ID

### 4. 改造Providers页面

在每个提供商卡片增加"同步模型"按钮。

---

## 🎯 实施步骤

### 阶段一：后端实现（优先级：🔥 高）

1. **创建数据模型**
   - [ ] 创建 `Model` 实体类
   - [ ] 创建 `ModelRepository`
   - [ ] 创建相关 DTO
   - [ ] 创建数据库表

2. **实现服务层**
   - [ ] 实现 `ModelService` 核心逻辑
   - [ ] 改造 `LlmProviderService` 增加 `fetchModels` 方法
   - [ ] 实现 OpenAI 模型列表获取
   - [ ] 实现 Anthropic 模型列表（硬编码）

3. **实现控制器**
   - [ ] 创建 `ModelController`
   - [ ] 实现 API 端点

4. **测试**
   - [ ] 编写单元测试
   - [ ] 编写集成测试

### 阶段二：前端实现（优先级：🔥 高）

5. **类型定义**
   - [ ] 在 `types/index.ts` 中添加模型相关类型
   - [ ] 在 `constants.ts` 中添加新的 API 端点

6. **服务层和Hooks**
   - [ ] 创建 `modelService.ts`
   - [ ] 创建 `useModels.ts`

7. **页面开发**
   - [ ] 创建 `Models.tsx` 页面
   - [ ] 修改 `Providers.tsx` 增加同步按钮
   - [ ] 改造 `Channels.tsx` 将模型输入改为下拉选择

8. **路由更新**
   - [ ] 在 `App.tsx` 中添加 `/models` 路由
   - [ ] 在 `Layout.tsx` 中添加菜单项

### 阶段三：优化增强（优先级：中）

9. **UI优化**
   - [ ] 增加同步进度指示器
   - [ ] 增加错误提示和重试功能
   - [ ] 优化加载状态

10. **功能增强**
    - [ ] 支持模型别名编辑
    - [ ] 支持模型批量启用/禁用
    - [ ] 增加模型使用统计

---

## ✅ 验收标准

### 功能验收

- [ ] 可从提供商API成功同步模型列表
- [ ] 创建渠道时可从下拉列表选择模型
- [ ] 可批量同步所有提供商
- [ ] 可启用/禁用模型
- [ ] 可查看模型的详细信息（上下文长度、描述等）

### 性能验收

- [ ] 单个提供商同步时间 < 5秒
- [ ] 批量同步支持并发执行
- [ ] 前端模型列表加载时间 < 1秒

### 用户体验验收

- [ ] 同步过程有清晰的进度提示
- [ ] 错误信息友好且可操作
- [ ] 界面响应流畅
