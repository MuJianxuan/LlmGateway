import api from './api'
import type { RequestLog, LogFilters } from '../types'

// 获取请求日志列表
export const getLogs = async (filters: LogFilters): Promise<RequestLog[]> => {
  const response = await api.get('/admin/api/logs', { params: filters })
  return response.data
}

// 获取日志详情
export const getLogDetail = async (id: number): Promise<RequestLog> => {
  const response = await api.get(`/admin/api/logs/${id}`)
  return response.data
}
