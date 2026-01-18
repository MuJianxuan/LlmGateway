import api from './api'
import type { Statistics } from '../types'

// 获取统计数据摘要
export const getStatistics = async (): Promise<Statistics> => {
  const response = await api.get('/admin/api/statistics/summary')
  return response.data
}

// 获取时间范围内的统计数据
export const getStatisticsByTimeRange = async (
  startTime: string,
  endTime: string
): Promise<Statistics> => {
  const response = await api.get('/admin/api/statistics/summary', {
    params: { startTime, endTime },
  })
  return response.data
}
