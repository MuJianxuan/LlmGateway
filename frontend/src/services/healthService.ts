import api from './api'

export interface HealthStatus {
  status: 'ok' | 'error'
  timestamp: string
}

/**
 * 获取系统健康状态
 */
export const getHealthStatus = async (): Promise<HealthStatus> => {
  const response = await api.get('/api/health')
  return response.data
}
