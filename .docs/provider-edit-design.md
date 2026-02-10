# 提供商编辑功能设计方案

## 变更需求
为前端提供商管理功能添加完整的编辑能力。用户可修改现有提供商的 API 地址和密钥，密钥支持直接覆盖更新。

## 设计决策

### API密钥更新策略
直接回显当前的密钥（前端显示加密状态），修改后覆盖更新。

### 可编辑字段
- ✅ Base URL（API地址）
- ✅ API Key（密钥）
- ❌ 名称（只读）
- ❌ 类型（只读）

### 编辑表单样式
方式A：在表格下方展开（类似现有创建表单），保持界面简洁统一。

## 后端实现

### 1. 创建 UpdateProviderRequest DTO
```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProviderRequest {
    private String baseUrl;
    private String apiKey;
}
```

### 2. ProviderService 添加 updateProvider 方法
- 接收 providerId 和 UpdateProviderRequest
- 校验提供商存在
- 更新 baseUrl（如果不为空）
- 更新 apiKey（如果不为空，重新加密存储）
- 更新 updatedAt 时间戳
- 返回 ProviderResponse

### 3. ProviderController 添加 PUT 端点
```
PUT /admin/api/providers/{id}
```

## 前端实现

### 1. 类型定义
```typescript
export interface UpdateProviderDto {
  baseUrl?: string
  apiKey?: string
}
```

### 2. providerService.ts 添加
```typescript
export const updateProvider = async (id: number, data: UpdateProviderDto): Promise<Provider> => {
  const response = await api.put(`/admin/api/providers/${id}`, data)
  return response.data
}
```

### 3. useProviders.ts 添加 Hook
```typescript
export const useUpdateProvider = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateProviderDto }) => 
      updateProvider(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['providers'] })
    },
  })
}
```

### 4. Providers.tsx 界面修改
- 添加编辑状态 `editingProvider: Provider | null`
- 每个提供商卡片添加"编辑"按钮
- 点击编辑：展开编辑表单（类似创建表单布局）
- 表单字段：Base URL（可编辑）、API Key（可编辑，显示为密码输入）
- 表单底部：保存、取消按钮
- 编辑时自动滚动到编辑表单

## 验收标准

### 功能验证
- [ ] 在Providers页面点击"编辑"按钮，正确展开编辑表单
- [ ] 编辑表单正确预填充当前提供商的 Base URL 和 API Key
- [ ] 修改 Base URL 后保存，数据正确更新
- [ ] 修改 API Key 后保存，数据正确更新（后端重新加密）
- [ ] 点击取消按钮，编辑表单关闭，数据不变
- [ ] 保存成功后，列表自动刷新显示最新数据

### 技术验证
- [ ] 后端 PUT /admin/api/providers/{id} 接口工作正常
- [ ] ProviderService.updateProvider() 正确处理加密逻辑
- [ ] 前端 useUpdateProvider hook 正确刷新缓存
- [ ] 代码遵循项目现有编码规范
- [ ] 没有破坏现有功能（创建、删除、启用禁用）

### 边界验证
- [ ] 编辑不存在的提供商返回404
- [ ] 不修改任何字段直接保存，数据保持不变
- [ ] 只修改一个字段，其他字段保持不变
- [ ] 编辑过程中网络错误正确处理

## 测试建议

### 单元测试
1. **ProviderServiceTest**: 测试 updateProvider 方法
   - 正常更新
   - 只更新baseUrl
   - 只更新apiKey
   - 更新不存在的provider

### 集成测试
2. **ProviderControllerTest**: 测试 PUT 端点
   - 正常更新请求
   - 请求不存在的provider
   - 无权限访问

### 浏览器测试
3. **Provider页面测试**: 
   - 查看编辑表单是否正确显示
   - 修改后保存验证数据更新
   - 取消编辑验证表单关闭
   - 验证列表自动刷新

### 安全性测试
4. **API密钥测试**:
   - 验证新密钥加密存储
   - 验证旧密钥不再可访问
