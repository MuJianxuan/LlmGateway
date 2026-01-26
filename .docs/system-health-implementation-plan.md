# 系统健康检查实现方案（方案二：简单心跳检测）

## 需求概述
在Dashboard顶部添加后端服务存活状态指示灯，通过简单的心跳检测机制，让用户实时了解后端服务是否正常运行。

## 技术方案
- **方案类型**: 简单心跳检测（Heartbeat Detection）
- **实现方式**: 前端定时轮询 `/api/health` 端点
- **检测范围**: 后端服务存活状态（HTTP响应200 = 健康）
- **显示位置**: Dashboard页面顶部右侧
- **轮询间隔**: 30秒

## 架构设计

### 后端改造
```
新增Controller:
├── HealthController
│   └── GET /api/health - 返回200状态码和简单JSON响应
```

### 前端改造
```
新增文件:
├── frontend/src/services/healthService.ts
├── frontend/src/hooks/useHealth.ts
├── frontend/src/types/health.ts (或在index.ts中扩展)

修改文件:
├── frontend/src/pages/Dashboard.tsx - 添加健康状态指示灯
```

## API设计

### 后端端点
```http
GET /api/health

Response (200 OK):
{
  "status": "ok",
  "timestamp": "2025-01-15T10:30:00Z"
}

Response (非200状态码表示服务异常)
```

### 前端类型定义
```typescript
interface HealthStatus {
  status: 'ok' | 'error'
  timestamp: string
}
```

## 实现细节

### 后端实现
1. 创建 `HealthController` 类
2. 提供 `/api/health` 端点，返回固定格式JSON
3. 无需数据库查询（轻量级实现）
4. 添加CORS支持（如需要）

### 前端实现
1. **healthService.ts**: 封装健康检查API调用
2. **useHealth.ts**: 自定义Hook，处理轮询逻辑
   - 每30秒调用一次API
   - 处理成功/失败状态
   - 组件卸载时清除定时器
3. **Dashboard.tsx**:
   - 在页面顶部添加健康状态指示器
   - 绿色✓ = 健康，红色✗ = 异常，黄色○ = 检测中
   - 显示最后检测时间

## 代码规范
- 遵循项目现有代码风格
- 使用Lombok简化后端代码
- 使用React Hooks和TypeScript强类型
- 错误处理统一使用Axios拦截器机制

## 验收标准

### 功能测试
- [ ] Dashboard顶部显示健康状态指示灯
- [ ] 指示灯状态正确：
  - 绿色✓：后端正常运行
  - 红色✗：后端无法访问
  - 黄色○：首次加载中
- [ ] 每30秒自动更新状态
- [ ] 鼠标悬停显示最后检测时间

### 接口测试
- [ ] GET /api/health 返回200状态码
- [ ] 响应JSON格式正确：包含 `status` 和 `timestamp`
- [ ] 后端停止时，前端正确显示异常状态

### 性能测试
- [ ] 健康检查不影响Dashboard其他功能
- [ ] 组件卸载时定时器正确清理
- [ ] 网络请求失败时无内存泄漏

### 兼容性测试
- [ ] 后端服务重启后，前端自动恢复健康状态
- [ ] 网络抖动时不频繁切换状态

## 后续扩展建议
1. 如需检测数据库连接，可扩展为 `/api/health/deep` 端点
2. 如需检测外部API，可集成现有 `HealthCheckService`
3. 生产环境可考虑使用WebSocket替代轮询

## 文档变更
- 无需修改用户文档
- 开发文档记录在 `.docs/IMPLEMENTATION_NOTES.md`
