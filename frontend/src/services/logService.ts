import api from './api'
import type { RequestLog, RequestLogDetail, LogFilters } from '../types'

export interface LogPageResponse {
  content: RequestLog[]
  pageable: {
    pageNumber: number
    pageSize: number
    totalElements: number
    totalPages: number
  }
}

// 获取请求日志列表
export const getLogs = async (filters: LogFilters): Promise<LogPageResponse> => {
  const response = await api.get('/admin/api/logs', { params: filters })
  return response.data
}

// 获取日志详情
export const getLogDetail = async (id: number): Promise<RequestLogDetail> => {
  const response = await api.get(`/admin/api/logs/${id}`)
  return response.data
}
