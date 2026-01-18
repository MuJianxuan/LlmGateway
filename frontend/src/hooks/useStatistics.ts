import { useQuery } from '@tanstack/react-query'
import { getStatistics } from '../services/statisticsService'

// 查询键
export const STATISTICS_QUERY_KEY = ['statistics']

// 获取统计数据
export const useStatistics = () => {
  return useQuery({
    queryKey: STATISTICS_QUERY_KEY,
    queryFn: getStatistics,
    refetchInterval: 30000, // 每30秒自动刷新
  })
}
