// 提供商类型
export interface Provider {
  id: number
  name: string
  providerType: 'openai' | 'anthropic'
  apiKey: string // 加密存储，前端不显示
  baseUrl?: string
  enabled: boolean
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
  successRate: number
  yesterdaySuccessRate: number
  successRateChangePercent: number
  p99Latency: number
  yesterdayP99Latency: number
  latencyChangePercent: number
  estimatedCost: number
  yesterdayCost: number
  costChangePercent: number
}

// 创建提供商DTO
export interface CreateProviderDto {
  name: string
  providerType: 'openai' | 'anthropic'
  apiKey: string
  baseUrl?: string
}

// 更新提供商DTO
export interface UpdateProviderDto {
  baseUrl?: string
  apiKey?: string
}

// 创建渠道DTO
export interface CreateChannelDto {
  name: string
  providerId: number
  modelAlias: string
  modelName: string
  weight?: number
  timeoutMs?: number
  maxRetries?: number
  rateLimitRpm?: number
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
