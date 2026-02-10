import { useQuery } from '@tanstack/react-query'
import { getLogs } from '../services/logService'
import type { LogFilters, LogPageResponse } from '../types'

// 查询键
export const LOGS_QUERY_KEY = ['logs']

// 获取请求日志
export const useLogs = (filters: LogFilters = {}) => {
  return useQuery({
    queryKey: [LOGS_QUERY_KEY, filters],
    queryFn: () => getLogs(filters),
    refetchInterval: 60000, // 每分钟自动刷新
  })
}

// 获取日志详情
export const useLogDetail = (id: number) => {
  return useQuery({
    queryKey: [LOGS_QUERY_KEY, id],
    queryFn: () => import('../services/logService').then(m => m.getLogDetail(id)),
    enabled: !!id,
  })
}
