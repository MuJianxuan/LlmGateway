// API基础URL配置（通过Vite代理，无需指定完整URL）
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || ''

// API端点
export const API_ENDPOINTS = {
  // 统一API
  chatCompletions: '/v1/chat/completions',
  messages: '/v1/messages',
  models: '/v1/models',
  
  // 认证API
  login: '/auth/login',
  logout: '/auth/logout',
  me: '/auth/me',
  loginLogs: '/auth/login-logs',

  // 管理API
  providers: '/admin/api/providers',
  channels: '/admin/api/channels',
  keys: '/admin/api/keys',
  statistics: '/admin/api/statistics/summary',
  logs: '/admin/api/logs',

  // 模型管理API
  modelsManagement: '/admin/api/models',
} as const

// 状态码枚举
export const HTTP_STATUS = {
  OK: 200,
  CREATED: 201,
  BAD_REQUEST: 400,
  UNAUTHORIZED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  TOO_MANY_REQUESTS: 429,
  INTERNAL_SERVER_ERROR: 500,
} as const

// 健康状态
export const HEALTH_STATUS = {
  HEALTHY: 'healthy',
  UNHEALTHY: 'unhealthy',
  PENDING: 'pending',
} as const
