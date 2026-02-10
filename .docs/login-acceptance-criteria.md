# 系统登录功能验收标准

**文档版本**: v1.0
**创建时间**: 2025-01-23
**关联文档**: login-implementation-plan.md

---

## 1. 功能验收标准

### 1.1 登录功能

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 1 | 正常登录 | ✅ 返回JWT Token<br>✅ Token有效期72小时 | POST /auth/login<br>用户名: admin<br>密码: admin123 |
| 2 | 记住我登录 | ✅ Token有效期30天 | POST /auth/login<br>rememberMe: true |
| 3 | 错误密码 | ❌ 返回401<br>✅ 记录失败日志 | POST /auth/login<br>错误密码 |
| 4 | 不存在的用户 | ❌ 返回401<br>✅ 记录失败日志 | POST /auth/login<br>用户名: nonexistent |
| 5 | 缺少参数 | ❌ 返回400 | POST /auth/login<br>缺少username或password |

### 1.2 Token验证

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 6 | 有效Token访问 | ✅ 正常返回数据 | GET /admin/api/keys<br>Header: Authorization: Bearer {validToken} |
| 7 | 无Token访问 | ❌ 返回401 | GET /admin/api/keys<br>无Authorization头 |
| 8 | 无效Token访问 | ❌ 返回401 | GET /admin/api/keys<br>Header: Authorization: Bearer {invalidToken} |
| 9 | 过期Token访问 | ❌ 返回401 | GET /admin/api/keys<br>使用已过期Token |
| 10 | Token格式错误 | ❌ 返回401 | GET /admin/api/keys<br>Header: Authorization: InvalidFormat |

### 1.3 登出功能

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 11 | 正常登出 | ✅ 返回200 | POST /auth/logout<br>携带有效Token |
| 12 | 登出后访问 | ❌ 返回401 | 登出后使用原Token访问（客户端应删除Token） |

### 1.4 获取当前用户

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 13 | 获取用户信息 | ✅ 返回用户详情 | GET /auth/me<br>携带有效Token |
| 14 | 无Token获取信息 | ❌ 返回401 | GET /auth/me<br>无Token |

### 1.5 登录日志

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 15 | 查看登录日志 | ✅ 返回登录历史 | GET /auth/login-logs<br>携带Token |
| 16 | 日志字段完整 | ✅ 包含时间、IP、User-Agent | 检查日志记录 |

### 1.6 向后兼容性

| # | 测试场景 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 17 | LLM API不受影响 | ✅ /v1/** 仍使用ApiKey认证 | POST /v1/chat/completions<br>使用ApiKey |
| 18 | 健康检查不受影响 | ✅ /health 无需认证 | GET /health |

---

## 2. 性能验收标准

| # | 指标 | 目标值 | 测试方法 |
|---|---------|---------|---------|
| 19 | 登录响应时间 | < 500ms (P95) | 压测 /auth/login |
| 20 | Token验证时间 | < 10ms (P95) | 压测 /admin/api/keys |
| 21 | 并发登录 | 100 RPS无错误 | JMeter压测 |

---

## 3. 安全验收标准

| # | 检查项 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 22 | 密码存储 | ✅ BCrypt哈希，非明文 | 检查数据库users表 |
| 23 | Token签名 | ✅ 使用密钥签名HMAC-SHA256 | JWT解析验证 |
| 24 | 密码长度 | ✅ 最少6个字符 | 尝试注册5字符密码 |
| 25 | SQL注入防护 | ✅ 参数化查询 | 尝试SQL注入攻击 |
| 26 | CORS配置 | ✅ 正确配置来源 | 检查响应头 |

---

## 4. 数据库验收标准

| # | 检查项 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 27 | users表存在 | ✅ 表结构符合设计 | SELECT * FROM sqlite_master |
| 28 | login_logs表存在 | ✅ 表结构符合设计 | SELECT * FROM sqlite_master |
| 29 | 默认管理员 | ✅ admin用户存在 | SELECT * FROM users WHERE username='admin' |
| 30 | 密码哈希正确 | ✅ BCrypt格式 | 检查password_hash字段 |

---

## 5. 代码质量验收标准

| # | 检查项 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 31 | 编译通过 | ✅ 无编译错误 | mvn clean compile |
| 32 | 代码风格 | ✅ 符合项目规范 | 检查代码格式 |
| 33 | 注释完整 | ✅ 关键逻辑有注释 | Code Review |
| 34 | 异常处理 | ✅ 全局异常捕获 | 测试异常场景 |

---

## 6. 集成测试场景

### 6.1 端到端测试流程

```
1. 启动应用
2. 验证默认管理员创建（admin/admin123）
3. 前端访问 /login 页面
4. 输入正确账号密码 → 登录成功 → 获取Token
5. 使用Token访问 /admin/api/keys → 成功返回数据
6. 使用Token访问 /auth/me → 返回用户信息
7. 使用Token访问 /auth/login-logs → 返回登录记录
8. 登出 → 删除客户端Token
9. 使用已删除Token访问 → 返回401
10. 测试"记住我"功能 → Token有效期30天
```

### 6.2 错误场景测试

```
1. 错误密码登录 → 返回401 → 记录失败日志
2. 不存在用户登录 → 返回401
3. 无Token访问管理API → 返回401
4. 过期Token访问 → 返回401
5. 格式错误的Token → 返回401
```

---

## 7. 回归测试

| # | 现有功能 | 验收标准 | 测试方法 |
|---|---------|---------|---------|
| 35 | ApiKey管理 | ✅ 不受登录影响 | POST /admin/api/keys (带Token) |
| 36 | Provider管理 | ✅ 不受登录影响 | POST /admin/api/providers (带Token) |
| 37 | 统一LLM API | ✅ 仍使用ApiKey | POST /v1/chat/completions (ApiKey) |
| 38 | 统计数据 | ✅ 不受登录影响 | GET /admin/api/statistics (带Token) |

---

## 8. 验收通过标准

### 必须满足（P0）:
- ✅ 所有功能验收标准（1.1-1.6）100%通过
- ✅ 数据库验收标准100%通过
- ✅ 编译无错误
- ✅ 向后兼容性测试通过

### 应该满足（P1）:
- ✅ 性能验收标准95%通过
- ✅ 安全验收标准100%通过
- ✅ 代码质量验收标准通过

### 可选满足（P2）:
- ✅ 异常处理场景覆盖
- ✅ 日志记录完整

---

## 9. 测试执行计划

| 阶段 | 测试类型 | 负责人 | 预计时间 |
|-----|---------|--------|---------|
| 1 | 单元测试 | 开发者 | 实施过程中 |
| 2 | 集成测试 | 开发者 | 实施完成后 |
| 3 | 功能验收 | 用户/PM | 验收阶段 |
| 4 | 回归测试 | 开发者 | 发布前 |

---

## 10. 测试环境要求

- **数据库**: SQLite (开发/测试)
- **Java版本**: 21
- **测试工具**: 
  - cURL / Postman (API测试)
  - JMeter (性能测试)
  - 前端浏览器 (UI测试)

---

## 11. 测试数据准备

```sql
-- 初始化后自动创建
User: admin / admin123

-- 手动创建测试用户（可选）
INSERT INTO users (username, password_hash, role) 
VALUES ('testuser', '$2a$10$...', 'ADMIN');
```

---

## 12. 已知限制

1. MVP阶段不支持多角色，只有ADMIN角色
2. 不支持密码重置功能（待后续版本）
3. 不支持用户注册功能（仅手动创建）
4. 登录失败不限制次数（待后续版本）

---

## 验收签字

| 角色 | 姓名 | 签字 | 日期 |
|-----|------|------|------|
| 开发者 | | | |
| 测试者 | | | |
| 产品负责人 | | | |
