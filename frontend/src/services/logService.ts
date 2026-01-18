import api from './api'
import type { RequestLog, LogFilters } from '../types'

// 获取请求日志列表
export const getLogs = async (filters: LogFilters): Promise<RequestLog[]> => {
  const response = await api.get('/admin/api/logs', { params: filters })
  return response.data
}

// 导出日志为CSV
export const exportLogs = async (filters: LogFilters): Promise<Blob> => {
  const response = await api.get('/admin/api/logs/export', {
    params: filters,
    responseType: 'blob',
  })
  return response.data
}
