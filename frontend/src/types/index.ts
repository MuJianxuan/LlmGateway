// 提供商类型
export interface Provider {
  id: number
  name: string
  providerType: 'openai' | 'anthropic'
  apiKey: string // 加密存储，前端不显示
  baseUrl?: string
  enabled: boolean
  supportsResponsesApi?: boolean // 是否支持Responses API
  createdAt: string
  updatedAt: string
}

// 渠道类型
export interface Channel {
  id: number
  name: string
  providerId: number
  providerName?: string
  modelAlias: string
  modelName: string
  weight: number
  timeout: number
  rateLimitRpm: number
  enabled: boolean
  healthStatus?: 'healthy' | 'unhealthy' | 'unknown'
  createdAt: string
  updatedAt: string
}

// API密钥类型
export interface ApiKey {
  id: number
  name: string
  keyPrefix: string // 前8位用于标识
  fullKey?: string // 仅创建时显示一次
  rateLimitRpm: number
  rateLimitRpd: number
  enabled: boolean
  isLegacy?: boolean  // 是否为legacy密钥（新增）
  createdAt: string
  updatedAt: string
}

// 请求日志类型
export interface RequestLog {
  id: number
  apiKeyId: number
  apiKeyName: string
  channelId: number
  channelName: string
  protocolType: 'openai' | 'anthropic'
  statusCode: number
  latencyMs: number
  tokenCount: number
  isStreaming: boolean
  errorMessage?: string
  createdAt: string
}

export interface RequestLogDetail extends RequestLog {
  requestBody: string
  responseBody: string
}

// 统计数据类型
export interface Statistics {
  totalRequests: number
  yesterdayRequests: number
  requestChangePercent: number
  requestsChange?: number  // 请求变化量
  successRate: number
  yesterdaySuccessRate: number
  successRateChangePercent: number
  p99Latency: number
  yesterdayP99Latency: number
  latencyChangePercent: number
  estimatedCost: number
  yesterdayCost: number
  costChangePercent: number
  costChange?: number  // 成本变化量
}

// 创建提供商DTO
export interface CreateProviderDto {
  name: string
  providerType: 'openai' | 'anthropic'
  apiKey: string
  baseUrl?: string
  supportsResponsesApi?: boolean // 是否支持Responses API
}

// 更新提供商DTO
export interface UpdateProviderDto {
  baseUrl?: string
  apiKey?: string
  supportsResponsesApi?: boolean // 是否支持Responses API
}

// 创建渠道DTO
export interface CreateChannelDto {
  name: string
  providerId: number
  modelAlias: string
  modelName: string
  weight: number
  timeoutMs: number
  maxRetries: number
  rateLimitRpm: number
}

// 创建API密钥DTO
export interface CreateApiKeyDto {
  name: string
  rateLimitRpm?: number
  rateLimitRpd?: number
}

// 更新API密钥DTO（新增）
export interface UpdateApiKeyDto {
  name: string
  rateLimitRpm?: number
  rateLimitRpd?: number
  enabled?: boolean
}

// 查看完整密钥响应（新增）
export interface RevealApiKeyResponse {
  id: number
  fullKey: string | null
  name: string
  isLegacy: boolean
  createdAt: string
  updatedAt: string
}

// 测试连接响应
export interface TestConnectionResponse {
  success: boolean
  message: string
  latencyMs: number
  error?: string
}

// 日志筛选参数
export interface LogFilters {
  startTime?: string
  endTime?: string
  statusCode?: number
  protocolType?: string
  channelId?: number
  apiKeyId?: number
  page?: number
  size?: number
}

// 日志分页响应
export interface LogPageResponse {
  content: RequestLog[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
}

// 模型类型
export interface Model {
  id: number
  providerId: number
  providerName: string
  modelId: string
  displayName: string
  contextLength?: number
  description?: string
  enabled: boolean
  lastSyncedAt: string
  createdAt: string
}

// 按提供商分组的模型列表
export interface ModelsByProvider {
  providerId: number
  providerName: string
  models: Model[]
}

// 同步响应
export interface SyncModelsResponse {
  providerId: number
  providerName: string
  totalModels: number
  syncedModels: number
  failedModels: number
  deletedModels?: number
  syncedAt: string
  errorMessage?: string
  success: boolean
}

// 批量同步响应
export interface BatchSyncResponse {
  totalProviders: number
  successProviders: number
  failedProviders: number
  totalModels: number
  completedAt: string
  results: SyncModelsResponse[]
}

// 模型选择项（用于同步选择弹窗）
export interface ModelSelectionItem {
  modelId: string
  displayName: string
  contextLength: number | null
  synced: boolean
  enabled: boolean | null
  lastSyncedAt: string | null
}

// 提供商模型列表响应（含同步状态）
export interface ProviderModelsResponse {
  providerId: number
  providerName: string
  availableModels: ModelSelectionItem[]
}

// 选择性同步模型请求
export interface SyncSelectedModelsRequest {
  selectedModelIds: string[]
}

// ==================== 认证相关类型 ====================

// 登录请求
export interface LoginRequest {
  username: string
  password: string
  rememberMe?: boolean
}

// 用户信息
export interface UserInfo {
  id: number
  username: string
  role: string
  lastLoginAt: string | null
}

// 登录响应
export interface LoginResponse {
  token: string
  type: string
  expiresIn: number
  user: UserInfo
}

