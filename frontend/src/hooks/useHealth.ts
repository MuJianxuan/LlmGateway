import { useEffect, useState } from 'react'
import { getHealthStatus, type HealthStatus } from '../services/healthService'

// 健康状态类型
export type SystemHealthState = 'healthy' | 'unhealthy' | 'checking'

// 健康检查Hook
export const useHealth = (interval: number = 30000) => {
  const [healthState, setHealthState] = useState<SystemHealthState>('checking')
  const [lastCheckTime, setLastCheckTime] = useState<Date | null>(null)
  const [error, setError] = useState<string | null>(null)

  const checkHealth = async () => {
    try {
      await getHealthStatus()
      setHealthState('healthy')
      setError(null)
    } catch (err) {
      setHealthState('unhealthy')
      setError(err instanceof Error ? err.message : 'Unknown error')
    } finally {
      setLastCheckTime(new Date())
    }
  }

  useEffect(() => {
    // 立即执行一次健康检查
    checkHealth()

    // 设置定时健康检查
    const timer = setInterval(() => {
      checkHealth()
    }, interval)

    // 组件卸载时清除定时器
    return () => clearInterval(timer)
  }, [interval])

  return {
    healthState,
    lastCheckTime,
    error,
  }
}
