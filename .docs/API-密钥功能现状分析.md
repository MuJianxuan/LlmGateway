# API 密钥功能现状分析报告

> 生成时间: 2025-06-18
> 分析范围: 后端 Java 服务 + 前端 React 应用
> 目标: 深度梳理 API 密钥功能的前后端实现，为后续扩展提供依据

---

## 📋 执行摘要

### 核心功能
API 密钥管理是 LLM Gateway 的核心安全机制，实现了：
- ✅ 密钥生成与安全存储（SHA256哈希）
- ✅ Bearer Token 认证机制
- ✅ 双层速率限制（RPM/RPD）
- ✅ 密钥生命周期管理（创建/启用/禁用/删除）
- ✅ 使用统计追踪（请求数/Token数）
- ✅ 前后端完整交互流程

### 技术架构
```
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│  前端 React │────▶│ Controller层 │────▶│  Service层  │
│   Keys.tsx  │     │ApiKeyController│    │ApiKeyService│
└─────────────┘     └──────────────┘     └─────────────┘
                          │                      │
                          ▼                      ▼
                   ┌──────────────┐     ┌─────────────┐
                   │  Repository  │◀────│  CryptoUtil │
                   │ ApiKeyRepo   │     │  (加密工具)  │
                   └──────────────┘     └─────────────┘
```

---

## 🎯 一、功能需求分析

### 1.1 业务需求
| 需求项 | 描述 | 优先级 |
|--------|------|--------|
| 密钥生成 | 生成唯一、安全的API密钥 | P0 |
| 安全存储 | 使用哈希存储，防止泄露 | P0 |
| 身份认证 | 验证请求的合法性 | P0 |
| 速率限制 | 防止滥用和超额使用 | P0 |
| 生命周期管理 | 启用/禁用/删除密钥 | P1 |
| 使用统计 | 追踪使用情况 | P1 |

### 1.2 用户角色
- **管理员**: 通过前端界面管理所有 API 密钥
- **API 客户端**: 使用密钥调用 LLM Gateway 服务
- **监控系统**: 记录和分析密钥使用情况

---

## 🏗️ 二、后端实现分析

### 2.1 分层架构

#### Controller 层 (`ApiKeyController.java`)
```java
@RestController
@RequestMapping("/admin/api/keys")
public class ApiKeyController {
    // 端点列表:
    // GET    /admin/api/keys          - 获取所有密钥
    // GET    /admin/api/keys/{id}     - 获取单个密钥（含统计）
    // POST   /admin/api/keys          - 创建新密钥
    // PATCH  /admin/api/keys/{id}/toggle - 启用/禁用
    // DELETE /admin/api/keys/{id}     - 删除密钥
}
```

**关键代码片段**:
```java
@PostMapping
public ResponseEntity<ApiKeyResponse> createApiKey(@Valid @RequestBody CreateApiKeyRequest request) {
    log.info("Creating API key: {}", request.getName());
    ApiKeyResponse key = apiKeyService.createApiKey(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(key);
}
```

#### Service 层 (`ApiKeyService.java`)

**核心方法**:

| 方法 | 功能 | 返回值 |
|------|------|--------|
| `createApiKey()` | 生成密钥并哈希存储 | `ApiKeyResponse`（含完整密钥） |
| `validateApiKey()` | 验证密钥哈希（带缓存） | `ApiKey` 实体 |
| `authenticate()` | 从 Authorization 头提取并验证 | `ApiKey` 实体 |
| `toggleApiKey()` | 启用/禁用切换 | `ApiKeyResponse` |
| `deleteApiKey()` | 删除密钥 | `void` |
| `getApiKeyWithStats()` | 获取密钥及今日使用统计 | `ApiKeyResponse` |

**密钥生成流程**:
```java
@Transactional
public ApiKeyResponse createApiKey(CreateApiKeyRequest request) {
    // 1. 生成完整密钥
    String fullKey = CryptoUtil.generateApiKey();  // lgw_xxx...
    
    // 2. 计算哈希值
    String keyHash = CryptoUtil.sha256Hash(fullKey);
    
    // 3. 持久化到数据库
    ApiKey apiKey = new ApiKey();
    apiKey.setKeyHash(keyHash);
    apiKey.setName(request.getName());
    apiKey.setEnabled(true);
    apiKey.setRateLimitRpm(request.getRateLimitRpm() != null ? request.getRateLimitRpm() : 1000);
    apiKey.setRateLimitRpd(request.getRateLimitRpd() != null ? request.getRateLimitRpd() : 10000);
    apiKey = apiKeyRepository.save(apiKey);
    
    // 4. 返回完整密钥（仅此一次）
    return ApiKeyResponse.builder()
        .fullKey(fullKey)  // ⚠️ 仅创建时返回
        .keyPrefix(fullKey.substring(0, 8) + "...")
        .build();
}
```

#### Repository 层 (`ApiKeyRepository.java`)
```java
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {
    Optional<ApiKey> findByKeyHash(String keyHash);  // 根据哈希查找
    List<ApiKey> findByEnabledTrue();                // 查找启用的密钥
    boolean existsByKeyHash(String keyHash);          // 判断是否存在
    List<ApiKey> findByNameContainingIgnoreCase(String name);  // 模糊查询
}
```

### 2.2 数据模型 (`ApiKey.java`)

```java
@Entity
@Table(name = "api_keys")
public class ApiKey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "key_hash", nullable = false, unique = true, length = 64)
    private String keyHash;  // SHA256哈希，不可逆
    
    @Column(name = "name", nullable = false, length = 100)
    private String name;  // 便于识别的名称
    
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;  // 是否启用
    
    @Column(name = "rate_limit_rpm", nullable = false)
    private Integer rateLimitRpm = 1000;  // 每分钟请求限制
    
    @Column(name = "rate_limit_rpd", nullable = false)
    private Integer rateLimitRpd = 10000;  // 每天请求限制
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

### 2.3 安全机制 (`CryptoUtil.java`)

#### SHA256 哈希（用于 API 密钥存储）
```java
public static String sha256Hash(String input) {
    try {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        return bytesToHex(hash);  // 转换为十六进制字符串
    } catch (NoSuchAlgorithmException e) {
        throw new RuntimeException("SHA-256 algorithm not found", e);
    }
}
```

#### AES-256-GCM 加密（用于 Provider 密钥存储）
```java
// 注意：API 密钥使用哈希存储（不可逆）
// Provider 密钥使用加密存储（可解密）
public static String encrypt(String plaintext) {
    byte[] key = getEncryptionKey();  // 从环境变量获取
    byte[] iv = new byte[12];  // GCM IV
    new SecureRandom().nextBytes(iv);
    
    SecretKeySpec secretKey = new SecretKeySpec(key, "AES");
    GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
    
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec);
    
    byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
    
    // 组合: IV + 密文，Base64 编码
    ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + ciphertext.length);
    byteBuffer.put(iv);
    byteBuffer.put(ciphertext);
    
    return Base64.getUrlEncoder().encodeToString(byteBuffer.array());
}
```

### 2.4 速率限制 (`MonitorService.java`)

#### 双层速率限制实现
```java
public void checkRateLimit(ApiKey apiKey) throws RateLimitExceededException {
    RateLimitCounter counter = rateLimitCounters.computeIfAbsent(
        apiKey.getId(),
        k -> new RateLimitCounter()
    );
    
    long now = System.currentTimeMillis();
    long oneMinuteAgo = now - 60 * 1000;
    long oneDayAgo = now - 24 * 60 * 60 * 1000;
    
    synchronized (counter) {
        // 1. 清理过期记录
        counter.timestamps.removeIf(timestamp -> timestamp < oneMinuteAgo);
        counter.dailyTimestamps.removeIf(timestamp -> timestamp < oneDayAgo);
        
        // 2. 检查每分钟限制
        if (counter.timestamps.size() >= apiKey.getRateLimitRpm()) {
            long resetTime = counter.timestamps.get(0) + 60 * 1000;
            throw new RateLimitExceededException("Rate limit exceeded (RPM)", resetTime);
        }
        
        // 3. 检查每天限制
        if (apiKey.getRateLimitRpd() > 0 && 
            counter.dailyTimestamps.size() >= apiKey.getRateLimitRpd()) {
            long resetTime = counter.dailyTimestamps.get(0) + 24 * 60 * 60 * 1000;
            throw new RateLimitExceededException("Rate limit exceeded (RPD)", resetTime);
        }
        
        // 4. 增加计数
        counter.timestamps.add(now);
        counter.dailyTimestamps.add(now);
    }
}
```

#### 速率限制数据结构
```java
private static class RateLimitCounter {
    private final List<Long> timestamps = new ArrayList<>();        // 1分钟内的时间戳
    private final List<Long> dailyTimestamps = new ArrayList<>();   // 24小时内的时间戳
}
```

### 2.5 认证流程 (`UnifiedApiController.java`)

#### 每个请求的认证步骤
```java
@PostMapping("/v1/chat/completions")
public Object handleOpenAIChatCompletions(
    @RequestBody JsonNode requestBody,
    @RequestHeader("Authorization") String authHeader,
    HttpServletRequest request) {
    
    long startTime = System.currentTimeMillis();
    String requestId = UUID.randomUUID().toString();
    
    // 1. 认证
    ApiKey apiKey = authenticate(authHeader);
    
    // 2. 速率限制检查
    try {
        monitorService.checkRateLimit(apiKey);
    } catch (RateLimitExceededException e) {
        return ResponseEntity.status(429)
            .headers(headers -> headers.add("x-ratelimit-reset", 
                String.valueOf(e.getResetTime())))
            .body(createErrorResponse("rate_limit_exceeded", "Rate limit exceeded"));
    }
    
    // 3. 业务逻辑...
}
```

#### 认证方法实现
```java
private ApiKey authenticate(String authHeader) {
    return apiKeyService.authenticate(authHeader);
}

// ApiKeyService.java
public ApiKey authenticate(String authHeader) {
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        throw new UnauthorizedException("Missing or invalid Authorization header");
    }
    
    String apiKey = authHeader.substring(7);  // Remove "Bearer "
    String keyHash = CryptoUtil.sha256Hash(apiKey);
    
    ApiKey validatedKey = validateApiKey(keyHash);
    
    if (validatedKey == null) {
        throw new UnauthorizedException("Invalid API key");
    }
    
    return validatedKey;
}
```

---

## 🎨 三、前端实现分析

### 3.1 页面组件 (`Keys.tsx`)

#### 主要功能
```typescript
const Keys: React.FC = () => {
  const { data: keys, isLoading } = useApiKeys()
  const createKeyMutation = useCreateApiKey()
  const deleteKeyMutation = useDeleteApiKey()
  const toggleKeyMutation = useToggleApiKey()
  
  // 状态管理
  const [showForm, setShowForm] = useState(false)
  const [newKeyName, setNewKeyName] = useState('')
  const [copiedKey, setCopiedKey] = useState<string | null>(null)
  const [generatedKey, setGeneratedKey] = useState<string | null>(null)
  
  // ... 事件处理函数
}
```

#### 密钥创建流程
```typescript
const handleCreate = async () => {
  if (!newKeyName.trim()) return
  
  try {
    const result = await createKeyMutation.mutateAsync({
      name: newKeyName,
      rateLimitRpm: 1000,
    }) as { fullKey?: string }
    
    // 保存完整密钥（仅此一次）
    setGeneratedKey(result.fullKey || null)
    setNewKeyName('')
    setShowForm(false)
  } catch (error) {
    console.error('创建密钥失败:', error)
  }
}
```

#### 密钥列表展示
```typescript
{keys && keys.length > 0 ? (
  keys.map((key) => (
    <Card key={key.id}>
      <CardContent>
        <div className="flex items-center justify-between">
          <div>
            {/* 密钥名称和状态 */}
            <h3>{key.name}</h3>
            {key.enabled ? (
              <span className="bg-green-50">✓ 启用</span>
            ) : (
              <span className="bg-slate-100">✗ 禁用</span>
            )}
            
            {/* 密钥前缀 */}
            <code>lgw_....................{key.keyPrefix}</code>
            
            {/* 速率限制信息 */}
            <div>速率限制: {key.rateLimitRpm} RPM</div>
            <div>每日限制: {key.rateLimitRpd.toLocaleString()} RPD</div>
            <div>创建时间: {new Date(key.createdAt).toLocaleDateString()}</div>
          </div>
          
          {/* 操作按钮 */}
          <Button onClick={() => handleToggle(key.id)}>启用/禁用</Button>
          <Button onClick={() => handleDelete(key.id)}>删除</Button>
        </div>
      </CardContent>
    </Card>
  ))
) : (
  <div>还没有生成任何API密钥</div>
)}
```

### 3.2 服务层 (`keyService.ts`)

```typescript
import api from './api'
import type { ApiKey, CreateApiKeyDto } from '../types'

// 获取所有API密钥
export const getApiKeys = async (): Promise<ApiKey[]> => {
  const response = await api.get('/admin/api/keys')
  return response.data
}

// 创建API密钥
export const createApiKey = async (data: CreateApiKeyDto): Promise<ApiKey> => {
  const response = await api.post('/admin/api/keys', data)
  return response.data
}

// 删除API密钥
export const deleteApiKey = async (id: number): Promise<void> => {
  await api.delete(`/admin/api/keys/${id}`)
}

// 启用/禁用API密钥
export const toggleApiKey = async (id: number): Promise<ApiKey> => {
  const response = await api.patch(`/admin/api/keys/${id}/toggle`)
  return response.data
}
```

### 3.3 React Query Hooks (`useKeys.ts`)

```typescript
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { getApiKeys, createApiKey, deleteApiKey, toggleApiKey } from '../services/keyService'

export const KEYS_QUERY_KEY = ['keys']

// 获取所有API密钥
export const useApiKeys = () => {
  return useQuery({
    queryKey: KEYS_QUERY_KEY,
    queryFn: getApiKeys,
  })
}

// 创建API密钥
export const useCreateApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CreateApiKeyDto) => createApiKey(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 删除API密钥
export const useDeleteApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => deleteApiKey(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 切换API密钥状态
export const useToggleApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => toggleApiKey(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}
```

### 3.4 类型定义 (`types/index.ts`)

```typescript
// API密钥类型
export interface ApiKey {
  id: number
  name: string
  keyPrefix: string      // 前8位用于标识
  fullKey?: string       // 仅创建时显示一次
  rateLimitRpm: number   // 每分钟速率限制
  rateLimitRpd: number   // 每天速率限制
  enabled: boolean       // 是否启用
  createdAt: string      // 创建时间
  updatedAt: string      // 更新时间
}

// 创建API密钥DTO
export interface CreateApiKeyDto {
  name: string
  rateLimitRpm?: number
  rateLimitRpd?: number
}
```

### 3.5 API 客户端配置 (`api.ts`)

```typescript
import axios from 'axios'
import { API_BASE_URL } from '../utils/constants'

export const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// 请求拦截器 - 添加认证token
api.interceptors.request.use(
  (config) => {
    // 从localStorage获取token
    const token = localStorage.getItem('auth_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器 - 统一错误处理
api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    if (error.response) {
      const { status } = error.response
      
      switch (status) {
        case 401:
          localStorage.removeItem('auth_token')
          window.location.href = '/login'
          break
        case 429:
          console.error('速率限制超出')
          break
        default:
          console.error('请求失败')
      }
    }
    return Promise.reject(error)
  }
)
```

---

## 📊 四、数据流转分析

### 4.1 创建密钥流程

```
用户操作                        前端                          后端
   │                            │                            │
   ├─ 点击"生成密钥"             │                            │
   │                            ├─ setShowForm(true)         │
   │                            ├─ 显示表单弹窗               │
   │                            │                            │
   ├─ 输入名称并提交             │                            │
   │                            ├─ handleCreate()            │
   │                            ├─ createKeyMutation         │
   │                            ├─ POST /admin/api/keys      │
   │                            │    │                       │
   │                            │    ├──────────────────────▶│
   │                            │    │                       ├─ ApiKeyController.createApiKey()
   │                            │    │                       ├─ ApiKeyService.createApiKey()
   │                            │    │                       ├─ CryptoUtil.generateApiKey()
   │                            │    │                       ├─ CryptoUtil.sha256Hash()
   │                            │    │                       ├─ ApiKeyRepository.save()
   │                            │    │                       │
   │                            │    │◀──────────────────────┤
   │                            │    │                       │ 返回 ApiKeyResponse
   │                            │    │                       │ (含 fullKey)
   │                            │    │                       │
   │                            ├─ setGeneratedKey(fullKey)  │
   │                            ├─ 显示完整密钥               │
   │                            ├─ 提示用户保存               │
   │                            │                            │
   ├─ 复制密钥                   │                            │
   │                            ├─ navigator.clipboard.write  │
   │                            │                            │
```

### 4.2 认证流程

```
客户端请求                       统一API控制器                   服务层
   │                              │                            │
   ├─ POST /v1/chat/completions   │                            │
   │  Authorization: Bearer xxx   │                            │
   │                              │                            │
   │                              ├─ authenticate(authHeader)  │
   │                              │                            │
   │                              ├───────────────────────────▶│
   │                              │                            ├─ ApiKeyService.authenticate()
   │                              │                            ├─ 提取 "Bearer " 后的密钥
   │                              │                            ├─ CryptoUtil.sha256Hash(apiKey)
   │                              │                            ├─ validateApiKey(keyHash)
   │                              │                            │
   │                              │                            ├─ @Cacheable 查询
   │                              │                            │
   │                              │◀───────────────────────────┤
   │                              │                            │ 返回 ApiKey 实体
   │                              │                            │
   │                              ├─ monitorService.checkRateLimit()
   │                              │                            │
   │                              ├───────────────────────────▶│
   │                              │                            ├─ 检查 RPM 限制
   │                              │                            ├─ 检查 RPD 限制
   │                              │                            │
   │                              │◀───────────────────────────┤
   │                              │                            │ 通过 / 抛出异常
   │                              │                            │
   │                              ├─ 继续处理业务逻辑...
   │                              │                            │
```

### 4.3 数据库存储

```sql
-- api_keys 表结构
CREATE TABLE api_keys (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    key_hash TEXT NOT NULL UNIQUE,        -- SHA256哈希（64字符十六进制）
    name TEXT NOT NULL,                    -- 密钥名称
    enabled INTEGER NOT NULL DEFAULT 1,    -- 是否启用（0/1）
    rate_limit_rpm INTEGER NOT NULL,       -- 每分钟速率限制
    rate_limit_rpd INTEGER NOT NULL,       -- 每天速率限制
    created_at TEXT NOT NULL,              -- 创建时间
    updated_at TEXT NOT NULL               -- 更新时间
);

-- 示例数据
INSERT INTO api_keys (key_hash, name, enabled, rate_limit_rpm, rate_limit_rpd, created_at, updated_at)
VALUES (
    'a1b2c3d4e5f6...',  -- SHA256哈希
    '生产环境',
    1,
    1000,
    10000,
    '2025-06-18 10:00:00',
    '2025-06-18 10:00:00'
);
```

---

## 🔒 五、安全机制分析

### 5.1 密钥安全设计

| 安全措施 | 实现方式 | 位置 |
|---------|---------|------|
| **哈希存储** | SHA256 哈希（不可逆） | `CryptoUtil.sha256Hash()` |
| **唯一性保证** | 数据库 UNIQUE 约束 | `api_keys.key_hash` |
| **Bearer Token** | 标准认证头 | `Authorization: Bearer xxx` |
| **速率限制** | 双层计数器（RPM/RPD） | `MonitorService.checkRateLimit()` |
| **缓存优化** | Spring Cache | `@Cacheable("apiKey")` |
| **一次性展示** | 仅创建时返回完整密钥 | `ApiKeyResponse.fullKey` |

### 5.2 密钥生成算法

```java
// CryptoUtil.generateApiKey() 的实现逻辑
public static String generateApiKey() {
    // 生成 32 字节随机数据
    byte[] randomBytes = new byte[32];
    new SecureRandom().nextBytes(randomBytes);
    
    // 转换为十六进制字符串（64个字符）
    String randomHex = bytesToHex(randomBytes);
    
    // 添加前缀: lgw_
    return "lgw_" + randomHex;
}

// 最终格式: lgw_a1b2c3d4e5f6...（68个字符）
```

### 5.3 速率限制防护

#### 限流级别
```java
// 1. 内存级别（实时）
ConcurrentHashMap<Long, RateLimitCounter> rateLimitCounters

// 2. 数据库级别（持久化）
// RequestLog 表记录所有请求历史
```

#### 限流响应
```java
// HTTP 429 Too Many Requests
ResponseEntity.status(429)
    .headers(headers -> headers.add("x-ratelimit-reset", resetTime))
    .body(createErrorResponse("rate_limit_exceeded", "Rate limit exceeded"))
```

---

## 🚀 六、扩展点分析

### 6.1 当前功能的局限性

| 问题 | 影响 | 建议 |
|------|------|------|
| **无密钥过期机制** | 密钥永久有效，安全风险 | 添加 `expiresAt` 字段 |
| **无IP白名单** | 密钥泄露后可被任意IP使用 | 添加 `allowedIps` 字段 |
| **无使用配额分级** | 无法实现套餐管理 | 添加 `tier` 字段（basic/pro/enterprise） |
| **无审计日志** | 无法追溯密钥使用记录 | 扩展 `RequestLog` 记录更多信息 |
| **无密钥轮换** | 长期使用同一密钥 | 实现密钥轮换机制 |
| **速率限制不持久** | 重启后计数器清零 | 使用 Redis 持久化限流计数器 |

### 6.2 建议的扩展功能

#### 1. 密钥过期机制
```java
// ApiKey 实体添加字段
@Column(name = "expires_at")
private LocalDateTime expiresAt;

// ApiKeyService 添加验证逻辑
public ApiKey validateApiKey(String keyHash) {
    ApiKey apiKey = apiKeyRepository.findByKeyHash(keyHash).orElse(null);
    
    if (apiKey == null || !apiKey.getEnabled()) {
        return null;
    }
    
    // 检查是否过期
    if (apiKey.getExpiresAt() != null && 
        LocalDateTime.now().isAfter(apiKey.getExpiresAt())) {
        log.warn("API key expired: id={}", apiKey.getId());
        return null;
    }
    
    return apiKey;
}
```

#### 2. IP白名单
```java
// ApiKey 实体添加字段
@Column(name = "allowed_ips")
private String allowedIps;  // 逗号分隔的CIDR: "192.168.1.0/24,10.0.0.1"

// ApiKeyService 添加验证逻辑
public ApiKey authenticate(String authHeader, String requestIp) {
    ApiKey apiKey = authenticate(authHeader);
    
    if (apiKey != null && apiKey.getAllowedIps() != null) {
        if (!isIpAllowed(requestIp, apiKey.getAllowedIps())) {
            throw new UnauthorizedException("IP not allowed");
        }
    }
    
    return apiKey;
}
```

#### 3. 密钥轮换
```java
@ApiKeyController
@PostMapping("/{id}/rotate")
public ResponseEntity<ApiKeyResponse> rotateApiKey(@PathVariable Long id) {
    // 1. 生成新密钥
    // 2. 保留旧密钥一段时间（宽限期）
    // 3. 返回新旧密钥对
    ApiKeyResponse response = apiKeyService.rotateApiKey(id);
    return ResponseEntity.ok(response);
}
```

#### 4. Redis 持久化限流
```java
// 使用 Redis 存储速率限制计数器
@Service
public class RedisRateLimitService {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    
    public void checkRateLimit(ApiKey apiKey) {
        String rpmKey = "ratelimit:rpm:" + apiKey.getId();
        String rpdKey = "ratelimit:rpd:" + apiKey.getId();
        
        // 使用 Redis 的 INCR 和 EXPIRE 命令
        Long rpmCount = redisTemplate.opsForValue().increment(rpmKey);
        if (rpmCount == 1) {
            redisTemplate.expire(rpmKey, 1, TimeUnit.MINUTES);
        }
        
        if (rpmCount > apiKey.getRateLimitRpm()) {
            throw new RateLimitExceededException("Rate limit exceeded (RPM)");
        }
        
        // 类似处理 RPD...
    }
}
```

### 6.3 前端扩展建议

#### 1. 密钥详情页
```typescript
// 新增页面: KeyDetail.tsx
// 展示密钥的详细使用统计、请求历史图表等
```

#### 2. 密钥编辑功能
```typescript
// 允许修改密钥名称、速率限制等
// 编辑密钥: PATCH /admin/api/keys/{id}
export const updateApiKey = async (id: number, data: UpdateApiKeyDto): Promise<ApiKey> => {
  const response = await api.patch(`/admin/api/keys/${id}`, data)
  return response.data
}
```

#### 3. 密钥使用统计图表
```typescript
// 使用 Recharts 或 Chart.js 展示密钥使用趋势
// 请求数、Token数、错误率等
```

---

## 📝 七、总结与建议

### 7.1 当前实现评分

| 维度 | 评分 | 说明 |
|------|------|------|
| **安全性** | ⭐⭐⭐⭐ | SHA256哈希存储，但缺少过期机制 |
| **性能** | ⭐⭐⭐⭐ | Spring Cache 缓存，内存限流 |
| **可用性** | ⭐⭐⭐ | 基本功能完整，UI 友好 |
| **可扩展性** | ⭐⭐⭐ | 分层架构清晰，易于扩展 |
| **监控能力** | ⭐⭐⭐ | 基础统计，但缺少详细分析 |

### 7.2 优先改进项

1. **高优先级**
   - [ ] 添加密钥过期机制
   - [ ] 实现密钥轮换功能
   - [ ] 使用 Redis 持久化限流计数器

2. **中优先级**
   - [ ] 添加 IP 白名单
   - [ ] 实现密钥使用配额分级
   - [ ] 增强审计日志

3. **低优先级**
   - [ ] 前端密钥详情页
   - [ ] 密钥使用统计图表
   - [ ] 密钥批量操作

### 7.3 技术债务

| 项目 | 描述 | 影响 |
|------|------|------|
| 限流不持久 | 重启后计数器清零 | 限流失效 |
| 无密钥前缀存储 | `toResponse()` 方法返回空字符串 | 前端显示不完整 |
| 测试覆盖不足 | 缺少单元测试和集成测试 | 重构风险高 |

---

## 📚 八、参考资料

### 8.1 相关文档
- `.docs/API.md` - API 接口文档
- `.docs/DEPLOYMENT.md` - 部署指南
- `AGENTS.md` - 贡献者指南

### 8.2 关键代码文件
- `src/main/java/org/ai/llmGateway/service/ApiKeyService.java`
- `src/main/java/org/ai/llmGateway/controller/ApiKeyController.java`
- `src/main/java/org/ai/llmGateway/util/CryptoUtil.java`
- `src/main/java/org/ai/llmGateway/service/MonitorService.java`
- `frontend/src/pages/Keys.tsx`
- `frontend/src/services/keyService.ts`

---

**报告结束**

> 下一步: 根据扩展点分析，选择优先实现的功能，制定详细的开发计划。
