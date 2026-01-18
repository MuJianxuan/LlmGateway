import { useQuery } from '@tanstack/react-query'
import { getLogs } from '../services/logService'
import type { LogFilters } from '../types'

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
