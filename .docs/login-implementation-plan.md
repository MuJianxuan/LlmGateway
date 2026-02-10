# 系统登录功能实现方案

**文档版本**: v1.0
**创建时间**: 2025-01-23
**功能**: 为管理后台添加JWT认证和登录功能

---

## 1. 需求确认

| 配置项 | 值 | 说明 |
|--------|-----|------|
| 初始账号 | admin/admin123 | 首次登录后无须强制修改 |
| Token过期时间 | 72小时 | 默认有效期 |
| 记住我功能 | 支持 | 30天有效期 |
| 登录日志 | 记录 | 包含时间、IP、User-Agent |

---

## 2. 技术方案

### 2.1 架构选型
- **认证方式**: JWT (JSON Web Token)
- **密码加密**: BCrypt
- **Session策略**: 无状态 (SessionCreationPolicy.STATELESS)
- **保护范围**: `/admin/api/**` 端点

### 2.2 认证流程

```
┌─────────┐                 ┌─────────────┐                ┌──────────┐
│ 前端     │                 │ Spring Boot │                │ SQLite   │
├─────────┤                 ├─────────────┤                ├──────────┤
│1. 输入   │────────────────>│             │                │          │
│  账号密码│ POST /auth/login│             │                │          │
│         │                 │2. 验证密码   │───────────────>│ 查询用户  │
│         │                 │   BCrypt    │<───────────────│          │
│         │                 │3. 生成JWT    │                │          │
│         │<────────────────│   (72h/30d) │                │          │
│2. 存储   │                 │4. 记录日志   │───────────────>│ 保存日志  │
│  Token  │                 │5. 返回Token │                │          │
└─────────┘                 └─────────────┘                └──────────┘
     │
     │ 6. 后续请求携带 Token
     │    Authorization: Bearer <token>
     ▼
┌─────────────┐
│ JWT Filter  │────> 验证Token ──> 解析用户 ──> 设置SecurityContext
└─────────────┘
```

---

## 3. 数据库设计

### 3.1 用户表 (users)

```sql
CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### 3.2 登录日志表 (login_logs)

```sql
CREATE TABLE login_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    username VARCHAR(50) NOT NULL,
    login_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45),
    user_agent TEXT,
    success BOOLEAN DEFAULT TRUE,
    failure_reason TEXT,
    FOREIGN KEY (user_id) REFERENCES users(id)
);
```

---

## 4. API端点设计

| 端点 | 方法 | 描述 | 认证 |
|------|------|------|------|
| `/auth/login` | POST | 登录获取Token | ❌ |
| `/auth/logout` | POST | 登出（客户端删除Token） | ✅ |
| `/auth/me` | GET | 获取当前用户信息 | ✅ |
| `/auth/login-logs` | GET | 获取登录日志 | ✅ |
| `/admin/api/**` | * | 现有管理接口 | ✅ **新增保护** |
| `/v1/**` | * | LLM API（保持ApiKey认证） | ❌ |

### 请求/响应示例

**登录请求**:
```json
POST /auth/login
{
  "username": "admin",
  "password": "admin123",
  "rememberMe": false
}
```

**登录响应**:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "expiresIn": 259200000,
  "user": {
    "id": 1,
    "username": "admin",
    "role": "ADMIN"
  }
}
```

---

## 5. 文件清单

### 5.1 新增文件 (14个)

**实体层**:
- `src/main/java/org/ai/llmGateway/entity/User.java`
- `src/main/java/org/ai/llmGateway/entity/LoginLog.java`

**Repository层**:
- `src/main/java/org/ai/llmGateway/repository/UserRepository.java`
- `src/main/java/org/ai/llmGateway/repository/LoginLogRepository.java`

**DTO层**:
- `src/main/java/org/ai/llmGateway/dto/LoginRequest.java`
- `src/main/java/org/ai/llmGateway/dto/LoginResponse.java`
- `src/main/java/org/ai/llmGateway/dto/UserInfo.java`
- `src/main/java/org/ai/llmGateway/dto/LoginLogResponse.java`

**Service层**:
- `src/main/java/org/ai/llmGateway/service/AuthenticationService.java`
- `src/main/java/org/ai/llmGateway/service/JwtService.java`

**Filter层**:
- `src/main/java/org/ai/llmGateway/filter/JwtAuthenticationFilter.java`

**Config层**:
- `src/main/java/org/ai/llmGateway/config/SecurityConfig.java`

**Controller层**:
- `src/main/java/org/ai/llmGateway/controller/AuthController.java`

**初始化**:
- `src/main/java/org/ai/llmGateway/init/AdminUserInitializer.java`

### 5.2 修改文件 (3个)

- `pom.xml` - 添加依赖
- `src/main/resources/application.yaml` - JWT配置
- `.docs/` - 本文档

---

## 6. 配置参数

```yaml
jwt:
  secret: ${JWT_SECRET:LLM-Gateway-Secret-Key-2025-Change-In-Production}
  expiration: 259200000  # 72小时 (毫秒)
  remember-me-expiration: 2592000000  # 30天 (毫秒)
```

---

## 7. 安全考虑

| 安全措施 | 实现方式 |
|---------|---------|
| 密码存储 | BCrypt哈希 (强度10) |
| Token签名 | HMAC-SHA256 |
| 防止CSRF | 无状态JWT + SameSite Cookie |
| 密码强度 | 最少6个字符 |
| 登录失败 | 记录失败日志（不限制次数，MVP阶段） |

---

## 8. 兼容性

- ✅ 不影响现有LLM API的ApiKey认证
- ✅ 不影响现有管理API的功能
- ✅ 向后兼容：无Token时返回401而非403

---

## 9. 实施顺序

1. 添加依赖 (pom.xml)
2. 创建实体类 (User, LoginLog)
3. 创建Repository
4. 创建DTO类
5. 创建JWT工具类
6. 创建认证服务
7. 创建Security配置
8. 创建JWT过滤器
9. 创建登录控制器
10. 创建初始化脚本
11. 更新配置文件
12. 测试验证
