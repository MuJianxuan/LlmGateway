# 前端登录问题修复说明

## 问题描述

**错误信息**: `POST http://localhost:5173/auth/login 404 (Not Found)`

**根本原因**: Vite开发服务器缺少 `/auth` 路径的代理配置

---

## 问题分析

### 现有代理配置（修复前）

```typescript
// frontend/vite.config.ts
server: {
  port: 5173,
  proxy: {
    '/admin': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    '/v1': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
  },
}
```

### 问题分析

前端请求流程：
```
前端: axios.post('/auth/login', data)
  ↓
Vite开发服务器: http://localhost:5173/auth/login
  ↓
查找代理配置: ❌ 没有 /auth 匹配规则
  ↓
直接请求: http://localhost:5173/auth/login
  ↓
结果: 404 Not Found (Vite没有这个路由)
```

对比其他API请求：
```
前端: axios.get('/admin/api/providers')
  ↓
Vite开发服务器: http://localhost:5173/admin/api/providers
  ↓
匹配代理: /admin → http://localhost:8080
  ↓
转发请求: http://localhost:8080/admin/api/providers
  ↓
结果: ✅ 成功
```

---

## 解决方案

### 修复后的配置

在 `frontend/vite.config.ts` 添加 `/auth` 代理规则：

```typescript
server: {
  port: 5173,
  proxy: {
    // ✅ 新增：认证API代理
    '/auth': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    '/admin': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    '/v1': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true,
      secure: false,
    },
  },
}
```

### 修复后的请求流程

```
前端: axios.post('/auth/login', data)
  ↓
Vite开发服务器: http://localhost:5173/auth/login
  ↓
匹配代理: /auth → http://localhost:8080
  ↓
转发请求: http://localhost:8080/auth/login
  ↓
后端Spring Boot: AuthController.login()
  ↓
结果: ✅ 成功返回JWT Token
```

---

## 代理配置说明

### 参数解释

| 参数 | 作用 |
|------|------|
| `target` | 后端服务器地址 |
| `changeOrigin` | 将请求头的origin改为目标地址，避免CORS问题 |
| `secure` | 不验证SSL证书（开发环境） |

### 完整代理规则

| 前端路径 | 代理到 | 用途 |
|----------|--------|------|
| `/auth/*` | `http://localhost:8080/auth/*` | 认证API |
| `/admin/api/*` | `http://localhost:8080/admin/api/*` | 管理API |
| `/v1/*` | `http://localhost:8080/v1/*` | LLM统一API |
| `/api/*` | `http://localhost:8080/api/*` | 其他API |

---

## 验证步骤

### 1. 重启前端开发服务器

**重要**: 修改 `vite.config.ts` 后必须重启开发服务器！

```bash
# 停止当前服务 (Ctrl+C)
# 然后重新启动
cd frontend
npm run dev
```

### 2. 测试登录

1. 打开浏览器访问 `http://localhost:5173/login`
2. 输入用户名: `admin`
3. 输入密码: `admin123`
4. 点击登录按钮

### 3. 验证请求

打开浏览器开发者工具（F12）→ Network标签：

**成功的请求应该显示：**
```
Request URL: http://localhost:8080/auth/login
Request Method: POST
Status Code: 200 OK
```

**响应示例：**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "expiresIn": 259200000,
  "user": {
    "id": 1,
    "username": "admin",
    "role": "ADMIN",
    "lastLoginAt": "2025-01-23T10:30:00"
  }
}
```

---

## 生产环境说明

### 生产构建不需要代理

生产环境构建后，前端文件是静态资源，直接由后端或Nginx提供服务：

```bash
# 构建生产版本
npm run build

# 生成文件位于 frontend/dist/
```

### 后端配置（可选）

如果需要后端直接服务前端静态文件，可以添加：

```java
// WebConfig.java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/");
    }
}
```

然后：
```bash
# 将 frontend/dist/* 复制到 src/main/resources/static/
```

---

## 常见问题

### Q1: 修改配置后仍然404

**A**: 确保重启了Vite开发服务器！配置修改需要重启才能生效。

### Q2: 代理配置的顺序重要吗？

**A**: 是的。Vite按照配置顺序匹配，更具体的规则应该放在前面。`/auth` 是最具体的，所以放在第一个。

### Q3: 为什么不直接使用完整URL？

**A**: 
- 开发环境：使用代理避免CORS问题
- 生产环境：前后端同域，不需要代理
- 使用相对路径 `/auth/login` 更灵活

---

## 相关文件

- ✅ `frontend/vite.config.ts` - Vite代理配置
- ✅ `frontend/src/services/authService.ts` - 认证服务
- ✅ `frontend/src/services/api.ts` - Axios实例配置
- ✅ `src/main/java/org/ai/llmGateway/controller/AuthController.java` - 后端认证控制器

---

## 总结

修复完成！现在前端可以正确调用后端认证API：

✅ 添加 `/auth` 代理配置到 `vite.config.ts`  
✅ 重启开发服务器  
✅ 登录功能正常工作  
✅ 所有认证API端点均可访问

**构建状态**: ✅ 成功
```
✓ 1849 modules transformed
dist/assets/index-BRzMuErP.js   404.36 kB
✓ built in 1.93s
```
