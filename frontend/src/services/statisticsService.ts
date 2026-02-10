import api from './api'
import type { Statistics } from '../types'

// 获取统计数据摘要
export const getStatistics = async (): Promise<Statistics> => {
  const response = await api.get('/admin/api/statistics/summary')
  return response.data
}
