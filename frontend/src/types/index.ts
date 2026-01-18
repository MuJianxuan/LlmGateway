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
  createdAt: string
  updatedAt: string
}

// 请求日志类型
export interface RequestLog {
  id: number
  apiKey: string
  model: string
  channel: string
  provider: string
  statusCode: number
  latency: number
  promptTokens: number
  completionTokens: number
  totalTokens: number
  estimatedCost: number
  timestamp: string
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

// 日志筛选参数
export interface LogFilters {
  startTime?: string
  endTime?: string
  statusCode?: number
  model?: string
  channel?: string
  page?: number
  size?: number
}
