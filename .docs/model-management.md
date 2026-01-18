# 模型管理功能梳理

## 1. 模块概述

模型管理模块是 llmGateway 的核心功能之一，负责管理和维护各个 LLM 提供商（OpenAI、Anthropic）的可用模型列表。该模块通过从提供商 API 同步模型信息，为渠道管理和请求路由提供模型元数据支持。

## 2. 核心作用

1. **模型信息同步**：从各提供商 API 自动同步最新的模型列表
2. **模型元数据管理**：存储模型ID、显示名称、上下文长度、描述等信息
3. **渠道配置支持**：为创建渠道时提供可选模型列表
4. **OpenAI 标准兼容**：提供符合 OpenAI 标准的 `/v1/models` 端点
5. **模型启用/禁用控制**：灵活控制哪些模型可用于请求路由

## 3. 前端页面能力

### 3.1 页面位置
- 路径：`frontend/src/pages/Models.tsx`
- 菜单：模型管理

### 3.2 主要功能
1. **模型列表展示**
   - 按提供商分组展示所有已同步的模型
   - 显示模型ID、显示名称、上下文长度、最后同步时间
   - 显示模型启用/禁用状态（带图标）

2. **搜索功能**
   - 支持按模型ID和显示名称模糊搜索
   - 实时过滤展示结果

3. **同步操作**
   - 单个提供商同步：点击提供商卡片右上角的刷新按钮
   - 批量同步所有提供商：点击页面右上角的"同步所有模型"按钮
   - 同步过程中显示加载动画

4. **模型状态切换**
   - 每个模型都有"切换"按钮
   - 可启用/禁用模型
   - 禁用的模型不会在请求路由中使用

5. **状态反馈**
   - 加载状态：显示旋转加载图标
   - 成功/失败状态：使用不同颜色的图标标识
   - 空状态提示：无模型时提示用户先同步

## 4. 后端接口功能

### 4.1 管理端接口（`/admin/api/models`）

#### 4.1.1 同步指定提供商的模型列表
```
POST /admin/api/models/sync/{providerId}
```
**功能**：从指定提供商的 API 同步最新的模型列表

**处理逻辑**：
1. 查询提供商信息
2. 调用 `LlmProviderService.fetchModels()` 获取提供商的模型列表
3. 删除该提供商的旧模型数据
4. 插入新的模型数据
5. 记录同步时间和统计信息

**响应**：
```json
{
  "providerId": 1,
  "providerName": "OpenAI",
  "totalModels": 50,
  "syncedModels": 50,
  "failedModels": 0,
  "syncedAt": "2024-01-15T10:30:00",
  "success": true
}
```

#### 4.1.2 批量同步所有提供商
```
POST /admin/api/models/sync/all
```
**功能**：遍历所有启用的提供商，依次同步模型列表

**处理逻辑**：
1. 查询所有启用的提供商
2. 对每个提供商调用同步方法
3. 汇总统计信息

**响应**：
```json
{
  "totalProviders": 2,
  "successProviders": 2,
  "failedProviders": 0,
  "totalModels": 75,
  "completedAt": "2024-01-15T10:35:00",
  "results": []
}
```

#### 4.1.3 获取指定提供商的模型列表
```
GET /admin/api/models/provider/{providerId}
```
**功能**：返回指定提供商的所有模型（仅返回启用的模型）

**响应**：
```json
[
  {
    "id": 1,
    "providerId": 1,
    "providerName": "OpenAI",
    "modelId": "gpt-4",
    "displayName": "GPT-4",
    "contextLength": 8192,
    "description": "GPT-4 model",
    "enabled": true,
    "lastSyncedAt": "2024-01-15T10:30:00",
    "createdAt": "2024-01-15T10:30:00"
  }
]
```

#### 4.1.4 获取所有模型
```
GET /admin/api/models
```
**功能**：返回所有模型（包括禁用的），供渠道创建时选择

**响应**：同上

#### 4.1.5 启用/禁用模型
```
PUT /admin/api/models/{id}/toggle
```
**功能**：切换模型的启用状态

**处理逻辑**：
1. 查询模型信息
2. 反转 `enabled` 字段
3. 保存更新

### 4.2 OpenAI 标准接口（`/v1/models`）

#### 4.2.1 获取可用模型列表
```
GET /v1/models
```
**功能**：返回符合 OpenAI 标准的模型列表，供客户端调用

**处理逻辑**：
1. 查询所有健康且启用的渠道
2. 提取渠道的模型别名（去重）
3. 转换为 OpenAI 标准格式

**响应**：
```json
{
  "object": "list",
  "data": [
    {
      "id": "gpt-4",
      "object": "model",
      "created": 1234567890,
      "owned_by": "provider-1"
    }
  ]
}
```

**注意**：此接口通过 `ModelsController` 实现，数据来源是健康且启用的渠道，而非模型表。这是为了反映实际可用的路由模型。

## 5. 数据模型

### 5.1 数据库表结构（`models` 表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 主键，自增 |
| provider_id | Long | 关联的提供商ID |
| provider_name | String(50) | 提供商名称（冗余字段） |
| model_id | String(100) | 模型ID（如 gpt-4） |
| display_name | String(100) | 显示名称（如 GPT-4） |
| context_length | Integer | 上下文长度（token数） |
| description | Text | 模型描述 |
| enabled | Boolean | 是否启用 |
| last_synced_at | LocalDateTime | 最后同步时间 |
| created_at | LocalDateTime | 创建时间 |
| updated_at | LocalDateTime | 更新时间 |

### 5.2 核心字段说明

- **model_id**：提供商 API 使用的模型标识符，用于请求路由
- **display_name**：友好的显示名称，用于前端展示
- **context_length**：模型的上下文窗口大小，用于请求验证和计费
- **enabled**：控制模型是否可用，禁用的模型不参与路由
- **last_synced_at**：记录最后同步时间，便于判断模型列表是否过期

## 6. 技术架构

### 6.1 前端架构
```
Models.tsx (页面组件)
    ↓
useModels.ts (React Query Hooks)
    ↓
modelService.ts (API 调用服务)
    ↓
/admin/api/models (后端接口)
```

**技术栈**：
- React 18
- TypeScript
- TanStack Query (React Query) 状态管理
- TailwindCSS 样式
- Lucide React 图标库

### 6.2 后端架构
```
ModelController (控制器层)
    ↓
ModelService (业务逻辑层)
    ↓
ModelRepository (数据访问层)
    ↓
models 表 (SQLite 数据库)
```

**技术栈**：
- Spring Boot 3.5.8
- Spring Data JPA
- Lombok
- SQLite（生产环境）/ H2（测试环境）

### 6.3 数据流
1. **同步流程**：
   - 用户点击同步按钮
   - 前端调用 `POST /admin/api/models/sync/{providerId}`
   - 后端调用 `LlmProviderService.fetchModels()` 获取提供商数据
   - 删除旧数据，插入新数据
   - 返回同步结果

2. **查询流程**：
   - 页面加载时调用 `GET /admin/api/models`
   - 后端查询数据库并返回所有模型
   - 前端按提供商分组展示

3. **状态切换流程**：
   - 用户点击切换按钮
   - 前端调用 `PUT /admin/api/models/{id}/toggle`
   - 后端更新 `enabled` 字段
   - 前端刷新列表

## 7. 与其他模块的关联

### 7.1 与提供商模块的关系
- 依赖：模型管理依赖于提供商配置和 API 密钥
- 同步：模型列表从提供商的 API 同步而来
- 级联删除：删除提供商时，同步删除该提供商的所有模型

### 7.2 与渠道模块的关系
- 数据来源：渠道创建时从模型列表中选择 `model_id`
- 路由支持：`/v1/models` 接口基于渠道数据返回可用模型
- 模型别名：渠道的 `modelAlias` 是模型在网关中的标识

### 7.3 与请求日志模块的关系
- 模型信息：请求日志中记录使用的 `model_id`
- 统计分析：基于模型 ID 统计请求量和成本

## 8. 使用场景

### 8.1 初始化配置
1. 创建提供商（如 OpenAI、Anthropic）
2. 在模型管理页面点击"同步所有模型"
3. 等待同步完成，检查模型列表

### 8.2 日常运维
1. 定期同步模型列表（提供商可能新增模型）
2. 禁用不需要的模型
3. 查看模型元数据（上下文长度、描述等）

### 8.3 渠道配置
1. 创建渠道时，从模型列表中选择 `model_id`
2. 设置 `modelAlias` 作为对外暴露的模型名称
3. 配置权重、超时等参数

## 9. 注意事项

1. **同步频率**：建议定期同步模型列表，以获取最新的模型信息
2. **数据一致性**：同步时会删除旧数据并插入新数据，可能导致临时不一致
3. **错误处理**：同步失败时返回错误信息，不影响其他提供商
4. **性能考虑**：批量同步所有提供商可能耗时较长，建议在网络良好时操作
5. **权限控制**：管理端接口需要管理员权限，`/v1/models` 接口使用网关 API Key 鉴权

## 10. 未来优化方向

1. **增量同步**：只更新变化的模型，而非全量删除重建
2. **自动同步**：支持定时自动同步模型列表
3. **模型测试**：同步后自动测试模型可用性
4. **版本管理**：支持模型版本历史记录
5. **标签分类**：为模型添加标签（如 "推理"、"聊天"、"编码"）
