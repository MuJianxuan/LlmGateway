# 选择性模型同步功能

## 变更概述

将模型同步功能从"全量自动同步"改为"选择性手动同步"，用户可以在同步前选择需要的模型，已同步的模型会默认勾选。

**变更日期**: 2025-01-15
**影响范围**: 后端 API、前端 UI

---

## 业务需求

### 原有问题
1. 模型管理和提供商管理都有同步入口，功能冗余
2. 同步时无法过滤不需要的模型（如 OpenAI 的 `text-*` 系列）
3. 用户希望手动控制同步哪些模型

### 新功能
1. **统一同步入口**: 仅在提供商管理页面保留同步功能
2. **模型选择弹窗**: 同步前弹出对话框，显示所有可用模型
3. **智能默认选中**: 已同步的模型默认勾选
4. **白名单删除模式**: 选中的模型同步到数据库，未选中的自动删除

---

## 技术实现

### 后端变更

#### 1. 新增 DTO 类

**ModelSelectionItem.java** - 模型选择项
```java
public class ModelSelectionItem {
    private String modelId;           // 模型ID
    private String displayName;        // 显示名称
    private Integer contextLength;     // 上下文长度
    private Boolean synced;            // 是否已同步
    private Boolean enabled;           // 启用状态
    private LocalDateTime lastSyncedAt; // 最后同步时间
}
```

**ProviderModelsResponse.java** - 提供商模型列表响应
```java
public class ProviderModelsResponse {
    private Long providerId;
    private String providerName;
    private List<ModelSelectionItem> availableModels;
}
```

**SyncSelectedModelsRequest.java** - 选择性同步请求
```java
public class SyncSelectedModelsRequest {
    @NotEmpty
    private List<String> selectedModelIds;
}
```

#### 2. ModelService 新增方法

**getProviderModels(Long providerId)**
- 获取提供商的可用模型列表（含同步状态）
- 合并提供商 API 数据和数据库数据
- 标记每个模型的 `synced` 状态

**syncSelectedModels(Long providerId, List<String> selectedModelIds)**
- 选择性同步模型（白名单删除模式）
- 选中的模型：更新或插入
- 未选中的模型：从数据库删除

#### 3. API 变更

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/admin/api/providers/{id}/models` | 获取提供商可用模型列表（新增） |
| POST | `/admin/api/providers/{id}/sync-models` | 选择性同步模型（新增） |
| ~~POST~~ | `~~/admin/api/models/sync/{providerId}~~` | 已删除 |
| ~~POST~~ | `~~/admin/api/models/sync/all~~` | 已删除 |

#### 4. ProviderController 新增接口

```java
@GetMapping("/{id}/models")
public ResponseEntity<ProviderModelsResponse> getProviderModels(@PathVariable Long id)

@PostMapping("/{id}/sync-models")
public ResponseEntity<SyncModelsResponse> syncSelectedModels(
    @PathVariable Long id,
    @RequestBody SyncSelectedModelsRequest request)
```

### 前端变更

#### 1. 新增组件

**ModelSelectionDialog.tsx** - 模型选择对话框

功能特性：
- 显示所有可用模型列表
- 已同步模型默认勾选
- 搜索/过滤功能
- 全选/取消全选
- 分页显示（默认显示前20个，可展开）
- 显示模型同步状态和启用状态

#### 2. 类型定义 (types/index.ts)

```typescript
export interface ModelSelectionItem {
  modelId: string
  displayName: string
  contextLength: number | null
  synced: boolean
  enabled: boolean | null
  lastSyncedAt: string | null
}

export interface ProviderModelsResponse {
  providerId: number
  providerName: string
  availableModels: ModelSelectionItem[]
}

export interface SyncSelectedModelsRequest {
  selectedModelIds: string[]
}

export interface TestConnectionResponse {
  success: boolean
  message: string
  latencyMs: number
  error?: string
}
```

#### 3. 服务层 (services/providerService.ts)

```typescript
export const getProviderModels = async (providerId: number): Promise<ProviderModelsResponse>
export const syncSelectedModels = async (providerId: number, selectedModelIds: string[]): Promise<SyncModelsResponse>
```

#### 4. Hooks (hooks/useProviders.ts)

```typescript
export const useProviderModels = (providerId: number)
export const useSyncSelectedModels = ()
```

#### 5. 页面变更

**Providers.tsx** - 提供商管理页面
- 点击"同步模型"按钮打开选择对话框
- 提交选中的模型ID列表进行同步

**Models.tsx** - 模型管理页面
- 删除"同步所有模型"按钮
- 删除单个提供商的同步按钮
- 更新提示文案：引导用户到提供商管理页面同步

---

## 数据流程

### 同步流程图

```
用户点击"同步模型"
    ↓
打开 ModelSelectionDialog
    ↓
调用 GET /admin/api/providers/{id}/models
    ↓
显示模型列表（已同步的默认勾选）
    ↓
用户选择/取消选择模型
    ↓
点击"同步选中的模型"
    ↓
调用 POST /admin/api/providers/{id}/sync-models
    ↓
后端执行：
  1. 获取提供商 API 的完整模型列表
  2. 对比数据库中的现有模型
  3. 更新或插入选中的模型
  4. 删除未选中的模型
    ↓
返回同步结果
```

### 数据库操作

**syncSelectedModels 方法的数据库操作：**

1. **更新**: 已存在且选中的模型 → 更新元数据，保留 `enabled` 状态
2. **插入**: 不存在但选中的模型 → 插入新记录，`enabled=true`
3. **删除**: 存在但未选中的模型 → 从数据库删除

---

## 测试验证

### 后端测试

```bash
# 编译项目
mvn compile

# 启动应用
mvn spring-boot:run
```

**API 测试：**

```bash
# 1. 获取提供商模型列表
curl -X GET http://localhost:8080/admin/api/providers/1/models

# 2. 选择性同步模型
curl -X POST http://localhost:8080/admin/api/providers/1/sync-models \
  -H "Content-Type: application/json" \
  -d '{"selectedModelIds": ["gpt-4o", "gpt-4o-mini"]}'
```

### 前端测试

```bash
cd frontend
npm run build
npm run dev
```

**功能测试清单：**

- [ ] 提供商管理页面点击"同步模型"按钮
- [ ] 弹窗正确显示所有可用模型
- [ ] 已同步的模型默认勾选
- [ ] 搜索功能正常工作
- [ ] 全选/取消全选功能正常
- [ ] 提交后同步成功
- [ ] 模型管理页面不再显示同步按钮
- [ ] 未选中的模型从数据库删除

---

## 注意事项

### 性能优化

1. **虚拟滚动**: 当模型数量超过100时，建议使用虚拟滚动（当前采用分页显示前20个）
2. **缓存策略**: 考虑缓存提供商的模型列表，避免频繁调用 API

### 安全性

1. **输入验证**: `selectedModelIds` 必须非空
2. **权限控制**: 确保只有管理员可以访问同步接口

### 兼容性

1. **旧版本数据处理**: 首次使用时，已同步的模型会自动勾选
2. **Anthropic 模型**: 当前为硬编码列表，需定期更新

---

## 相关文件清单

### 后端文件

```
src/main/java/org/ai/llmGateway/
├── dto/
│   ├── ModelSelectionItem.java           (新增)
│   ├── ProviderModelsResponse.java       (新增)
│   └── SyncSelectedModelsRequest.java    (新增)
├── controller/
│   ├── ProviderController.java           (修改: 新增2个接口)
│   └── ModelController.java              (修改: 删除2个接口)
└── service/
    └── ModelService.java                 (修改: 新增2个方法)
```

### 前端文件

```
frontend/src/
├── components/
│   └── ModelSelectionDialog.tsx          (新增)
├── services/
│   └── providerService.ts                (修改: 新增2个方法)
├── hooks/
│   └── useProviders.ts                   (修改: 新增2个hooks)
├── pages/
│   ├── Providers.tsx                     (修改: 集成弹窗)
│   └── Models.tsx                        (修改: 删除同步功能)
└── types/
    └── index.ts                          (修改: 新增类型定义)
```

---

## 未来优化方向

1. **批量操作**: 支持同时为多个提供商选择模型
2. **模板保存**: 保存常用的模型选择模板
3. **智能推荐**: 根据渠道使用情况推荐需要同步的模型
4. **异步同步**: 对于大量模型的同步，采用异步任务 + 进度条
