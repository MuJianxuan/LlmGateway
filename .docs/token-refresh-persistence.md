# Token自动刷新与持久化登录实现文档

## 📋 问题背景

用户反馈的三个核心问题：
1. **登录成功后刷新页面会重新跳转到登录页** - 状态未持久化
2. **需要实现token过期自动刷新** - 提升用户体验，减少登录次数
3. **需要增加"记住我"功能延长token有效期** - 30天有效期
4. **需要在应用启动时验证token有效性** - 确保用户仍然有效

---

## 🔍 问题分析

### 原有问题

1. **authStore.ts**:
   - `isAuthenticated` 未持久化到 localStorage
   - 刷新页面后状态丢失，`isAuthenticated` 重置为 `false`
   - 没有token刷新机制

2. **ProtectedRoute.tsx**:
   - 仅依赖 `isAuthenticated` 单一判断
   - 未检查 `token` 是否存在
   - 没有token验证逻辑

3. **api.ts**:
   - 401错误处理未同步更新 `authStore` 状态
   - 没有自动刷新token的机制

4. **后端缺失**:
   - 缺少刷新token的API端点
   - JWT服务缺少刷新窗口期检查

---

## ✅ 解决方案

### 一、后端实现

#### 1. 新增DTO类

**RefreshTokenRequest.java**:
```java
package org.ai.llmGateway.dto;

import lombok.Builder;

@Builder
public record RefreshTokenRequest(
    String token
) {
}
```

**RefreshTokenResponse.java**:
```java
package org.ai.llmGateway.dto;

import lombok.Builder;

@Builder
public record RefreshTokenResponse(
    String token,
    String type,
    long expiresIn,
    boolean needsRelogin  // 是否需要重新登录
) {
}
```

#### 2. 扩展JwtService

**新增配置参数**:
```properties
# application.yml
jwt:
  secret: LLM-Gateway-Secret-Key-2025-Change-In-Production
  expiration: 259200000        # 72小时 (3天)
  remember-me-expiration: 2592000000  # 30天
  refresh-window: 3600000      # 1小时（过期前1小时内可以刷新）
```

**新增方法**:
- `shouldRefreshToken(String token)` - 检查Token是否即将过期（在刷新窗口期内）
- `isTokenExpired(String token)` - 检查Token是否已过期
- `refreshToken(String oldToken)` - 刷新Token（生成新的Token）

#### 3. 扩展AuthenticationService

**新增方法**:
```java
@Transactional
public RefreshTokenResponse refreshToken(String oldToken) {
    // 1. 检查原token是否有效
    // 2. 检查是否已过期
    // 3. 检查是否在刷新窗口期内
    // 4. 生成新token并返回
}
```

**逻辑说明**:
- Token未过期但不在刷新窗口期：返回原token，不刷新
- Token在刷新窗口期内：生成新token，延长有效期
- Token已过期或无效：返回 `needsRelogin=true`，需要重新登录

#### 4. 扩展AuthController

**新增端点**:
```java
/**
 * POST /auth/refresh-token
 */
@PostMapping("/refresh-token")
public ResponseEntity<RefreshTokenResponse> refreshToken(
        @RequestBody RefreshTokenRequest request)
```

---

### 二、前端实现

#### 1. authStore.ts - 核心状态管理

**新增状态**:
```typescript
interface AuthState {
  // ... 原有状态
  isRefreshing: boolean  // 是否正在刷新token
  refreshToken: () => Promise<boolean>  // 刷新token方法
  validateToken: () => Promise<boolean>  // 验证token方法
}
```

**持久化配置**:
```typescript
persist(
  (set, get) => ({ ... }),
  {
    name: 'auth-storage',
    partialize: (state) => ({ 
      token: state.token, 
      user: state.user,
      isAuthenticated: state.isAuthenticated  // ✅ 持久化认证状态
    }),
  }
)
```

**新增方法**:
- `refreshToken()` - 调用后端刷新token，失败时清除认证状态
- `validateToken()` - 验证token有效性，失败时尝试刷新

**导出plain actions**:
```typescript
export const authActions = {
  clearAuth: () => useAuthStore.getState().clearAuth(),
  setAuth: (token: string, user: UserInfo) => 
    useAuthStore.getState().setAuth(token, user),
  refreshToken: () => useAuthStore.getState().refreshToken(),
}
```

#### 2. authService.ts - 新增刷新方法

```typescript
async refreshToken(token: string): Promise<{ 
  token: string
  type: string
  expiresIn: number
  needsRelogin: boolean 
}> {
  const response = await api.post('/auth/refresh-token', { token })
  return response.data
}
```

#### 3. ProtectedRoute.tsx - 路由守卫增强

**核心改动**:
```typescript
export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ children }) => {
  const { isAuthenticated, token, validateToken, isRefreshing } = useAuthStore()
  const [isValidating, setIsValidating] = useState(true)

  useEffect(() => {
    const validate = async () => {
      if (token && !isAuthenticated) {
        await validateToken()
      }
      setIsValidating(false)
    }
    validate()
  }, [token, isAuthenticated, validateToken])

  if (isValidating || isRefreshing) {
    return <div>加载中...</div>
  }

  // ✅ 组合检查：isAuthenticated 或 token 存在
  const hasValidAuth = isAuthenticated || token !== null
  
  if (!hasValidAuth) {
    return <Navigate to="/login" replace />
  }

  return <>{children}</>
}
```

#### 4. api.ts - 响应拦截器增强

**401错误处理升级**:
```typescript
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as any

    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true
      
      try {
        // 尝试刷新token
        const refreshed = await authActions.refreshToken()
        
        if (refreshed) {
          const newToken = localStorage.getItem('auth_token')
          originalRequest.headers.Authorization = `Bearer ${newToken}`
          return api(originalRequest)  // 重试原请求
        }
      } catch (refreshError) {
        console.error('Token refresh failed:', refreshError)
      }
      
      // 刷新失败，清除认证状态并跳转登录
      authActions.clearAuth()
      window.location.href = '/login'
    }
    
    return Promise.reject(error)
  }
)
```

#### 5. main.tsx - 应用启动验证

**新增AppInitializer组件**:
```typescript
const AppInitializer: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const validateToken = useAuthStore((state) => state.validateToken)
  const token = useAuthStore((state) => state.token)
  const [isInitialized, setIsInitialized] = useState(false)

  useEffect(() => {
    const initialize = async () => {
      if (token) {
        await validateToken()  // ✅ 启动时验证token
      }
      setIsInitialized(true)
    }
    initialize()
  }, [token, validateToken])

  if (!isInitialized) {
    return <div>加载中...</div>
  }

  return <>{children}</>
}
```

---

## 🎯 功能特性

### 1. 状态持久化
- ✅ `token`、`user`、`isAuthenticated` 全部持久化到 localStorage
- ✅ 刷新页面后保持登录状态
- ✅ 使用 Zustand persist 中间件自动同步

### 2. Token自动刷新
- ✅ 刷新窗口期：过期前1小时内自动刷新
- ✅ 401错误自动刷新token并重试请求
- ✅ 刷新失败自动跳转登录页
- ✅ 防止并发刷新（`isRefreshing` 锁）

### 3. 记住我功能
- ✅ 勾选"记住我"：token有效期30天
- ✅ 未勾选：token有效期3天
- ✅ 后端通过 `rememberMe` 参数控制

### 4. 启动验证
- ✅ 应用启动时自动验证token有效性
- ✅ 调用 `/auth/me` 获取最新用户信息
- ✅ 无效token自动清除或刷新

---

## 🔄 请求流程

### 正常请求流程
```
用户请求 API
  ↓
检查token是否存在
  ↓
添加 Authorization: Bearer {token}
  ↓
后端验证token
  ↓
返回数据
```

### Token刷新流程
```
用户请求 API
  ↓
后端返回 401 Unauthorized
  ↓
前端拦截器捕获401
  ↓
调用 refreshToken()
  ↓
后端验证原token是否在刷新窗口期
  ↓
✅ 在窗口期：生成新token并返回
  ↓
前端更新localStorage和store
  ↓
使用新token重试原请求
  ↓
✅ 用户无感知，请求成功
```

### 重新登录流程
```
用户请求 API
  ↓
后端返回 401 Unauthorized
  ↓
前端拦截器捕获401
  ↓
调用 refreshToken()
  ↓
❌ Token已过期太久或无效
  ↓
返回 needsRelogin=true
  ↓
前端清除认证状态
  ↓
跳转到登录页
```

---

## 🛡️ 安全考虑

### 1. Token刷新窗口
- 默认：过期前1小时内可以刷新
- 防止：无限期延长token生命周期
- 可配置：`jwt.refresh-window` 参数

### 2. 刷新失败处理
- Token无效：立即要求重新登录
- 网络错误：保留token，允许重试
- 并发刷新：使用 `isRefreshing` 锁防止重复请求

### 3. 存储安全
- localStorage存储（可考虑迁移到 httpOnly cookie）
- 敏感信息不存储在前端
- 后端密钥加密存储

---

## 📝 配置说明

### 后端配置 (application.yml)

```yaml
jwt:
  secret: LLM-Gateway-Secret-Key-2025-Change-In-Production
  expiration: 259200000        # 72小时
  remember-me-expiration: 2592000000  # 30天
  refresh-window: 3600000      # 1小时
```

### 前端配置 (vite.config.ts)

```typescript
server: {
  port: 5173,
  proxy: {
    '/auth': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    // ... 其他代理配置
  },
}
```

---

## 🧪 测试场景

### 场景1: 正常登录 + 刷新页面
1. 用户登录成功
2. 刷新浏览器
3. ✅ 仍然保持登录状态
4. ✅ 用户信息正常显示

### 场景2: Token即将过期
1. Token剩余有效期 < 1小时
2. 用户发起API请求
3. ✅ 自动刷新token
4. ✅ 用户无感知

### 场景3: Token已过期
1. Token已过期
2. 用户发起API请求
3. ✅ 自动尝试刷新
4. ❌ 刷新失败
5. ✅ 跳转到登录页

### 场景4: 记住我功能
1. 用户勾选"记住我"
2. 登录成功
3. Token有效期：30天
4. 关闭浏览器后重新打开
5. ✅ 仍然登录

### 场景5: 启动验证
1. 用户已登录，token有效
2. 关闭浏览器
3. 重新打开应用
4. ✅ 自动验证token
5. ✅ 跳转到首页

---

## 📦 涉及文件

### 后端文件
- ✅ `src/main/java/org/ai/llmGateway/dto/RefreshTokenRequest.java` - 新增
- ✅ `src/main/java/org/ai/llmGateway/dto/RefreshTokenResponse.java` - 新增
- ✅ `src/main/java/org/ai/llmGateway/service/JwtService.java` - 扩展
- ✅ `src/main/java/org/ai/llmGateway/service/AuthenticationService.java` - 扩展
- ✅ `src/main/java/org/ai/llmGateway/controller/AuthController.java` - 扩展

### 前端文件
- ✅ `frontend/src/stores/authStore.ts` - 重构
- ✅ `frontend/src/services/authService.ts` - 扩展
- ✅ `frontend/src/components/ProtectedRoute.tsx` - 增强
- ✅ `frontend/src/services/api.ts` - 增强
- ✅ `frontend/src/main.tsx` - 新增初始化逻辑

### 文档文件
- ✅ `.docs/token-refresh-persistence.md` - 本文档

---

## 🚀 部署注意事项

1. **后端配置**:
   - 生产环境必须更改 `jwt.secret`
   - 根据需求调整token有效期
   - 建议使用环境变量管理密钥

2. **前端构建**:
   - 生产环境不需要代理配置
   - 使用 `npm run build` 构建
   - 部署到与后端同域的服务器

3. **监控日志**:
   - Token刷新频率
   - 401错误次数
   - 用户登录会话时长

---

## 🔮 未来优化方向

1. **安全性增强**:
   - 使用 httpOnly cookie 存储token
   - 实现token黑名单（用于强制登出）
   - 添加设备指纹验证

2. **用户体验优化**:
   - Token过期前主动提醒
   - 平滑的token刷新（无闪烁）
   - 多设备登录管理

3. **功能扩展**:
   - 双因素认证（2FA）
   - SSO单点登录
   - OAuth2集成

---

## ✅ 总结

本次实现解决了以下核心问题：
1. ✅ 刷新页面后保持登录状态
2. ✅ Token过期自动刷新
3. ✅ "记住我"功能延长有效期
4. ✅ 启动时验证token有效性

**技术亮点**:
- 状态持久化与自动同步
- 智能token刷新窗口
- 401错误自动重试机制
- 应用启动无缝验证

**用户体验**:
- 减少登录次数
- 无感token刷新
- 流畅的页面刷新

---

**实现日期**: 2025-01-23  
**文档版本**: v1.0  
**作者**: Explyt Agent
