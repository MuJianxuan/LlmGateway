import React, { useEffect } from 'react'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { useAuthStore } from './stores/authStore'

/**
 * 应用初始化组件
 * 在应用启动时验证token有效性
 */
const AppInitializer: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const validateToken = useAuthStore((state) => state.validateToken)
  const token = useAuthStore((state) => state.token)
  const [isInitialized, setIsInitialized] = React.useState(false)

  useEffect(() => {
    const initialize = async () => {
      // 如果有token，尝试验证其有效性
      if (token) {
        await validateToken()
      }
      setIsInitialized(true)
    }

    initialize()
  }, [token, validateToken])

  if (!isInitialized) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-50 via-blue-50 to-slate-50">
        <div className="text-center">
          <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-gradient-to-br from-primary-500 to-primary-700 mb-4 shadow-lg">
            <span className="text-white font-bold text-3xl">L</span>
          </div>
          <p className="text-slate-600">加载中...</p>
        </div>
      </div>
    )
  }

  return <>{children}</>
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AppInitializer>
      <App />
    </AppInitializer>
  </StrictMode>,
)
