import React, { useEffect } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuthStore } from '../stores/authStore'

interface ProtectedRouteProps {
  children: React.ReactNode
}

/**
 * 路由守卫组件
 * 检查用户是否已登录，未登录则重定向到登录页
 */
export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ children }) => {
  const { isAuthenticated, token, validateToken, isRefreshing } = useAuthStore()
  const [isValidating, setIsValidating] = React.useState(true)

  useEffect(() => {
    const validate = async () => {
      // 如果有token但未认证，尝试验证token
      if (token && !isAuthenticated) {
        const valid = await validateToken()
        if (!valid) {
          // Token无效，会自动跳转到登录页
          setIsValidating(false)
          return
        }
      }
      setIsValidating(false)
    }

    validate()
  }, [token, isAuthenticated, validateToken])

  // 显示加载状态
  if (isValidating || isRefreshing) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="text-slate-600">加载中...</div>
      </div>
    )
  }

  // 组合检查：isAuthenticated 或 token 存在
  const hasValidAuth = isAuthenticated || token !== null

  if (!hasValidAuth) {
    return <Navigate to="/login" replace />
  }

  return <>{children}</>
}
