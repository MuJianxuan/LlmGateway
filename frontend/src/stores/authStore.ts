import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { UserInfo } from '../types'
import { authService } from '../services/authService'

interface AuthState {
  user: UserInfo | null
  token: string | null
  isAuthenticated: boolean
  isRefreshing: boolean
  setAuth: (token: string, user: UserInfo) => void
  setUser: (user: UserInfo) => void
  clearAuth: () => void
  refreshToken: () => Promise<boolean>
  validateToken: () => Promise<boolean>
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      user: null,
      token: null,
      isAuthenticated: false,
      isRefreshing: false,

      setAuth: (token, user) => {
        localStorage.setItem('auth_token', token)
        set({ token, user, isAuthenticated: true })
      },

      setUser: (user) => {
        set({ user })
      },

      clearAuth: () => {
        localStorage.removeItem('auth_token')
        set({ token: null, user: null, isAuthenticated: false })
      },

      /**
       * 刷新Token
       * 返回 true 表示刷新成功，false 表示需要重新登录
       */
      refreshToken: async () => {
        const state = get()
        if (!state.token || state.isRefreshing) {
          return false
        }

        set({ isRefreshing: true })

        try {
          const response = await authService.refreshToken(state.token)

          if (response.needsRelogin) {
            // 需要重新登录
            get().clearAuth()
            set({ isRefreshing: false })
            return false
          }

          // 更新token
          localStorage.setItem('auth_token', response.token)
          set({
            token: response.token,
            isRefreshing: false
          })

          return true
        } catch (error) {
          console.error('Token refresh failed:', error)
          get().clearAuth()
          set({ isRefreshing: false })
          return false
        }
      },

      /**
       * 验证Token有效性
       * 返回 true 表示token有效，false 表示需要重新登录
       */
      validateToken: async () => {
        const state = get()
        if (!state.token) {
          return false
        }

        try {
          const user = await authService.getCurrentUser()
          set({
            user,
            isAuthenticated: true
          })
          return true
        } catch (error: any) {
          console.error('Token validation failed:', error)

          // 如果是401错误，尝试刷新token
          if (error.response?.status === 401) {
            const refreshed = await get().refreshToken()
            return refreshed
          }

          // 其他错误，清除认证状态
          get().clearAuth()
          return false
        }
      },
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({
        token: state.token,
        user: state.user,
        isAuthenticated: state.isAuthenticated  // ✅ 持久化认证状态
      }),
    }
  )
)

// ✅ 导出plain actions供非React环境使用
export const authActions = {
  clearAuth: () => useAuthStore.getState().clearAuth(),
  setAuth: (token: string, user: UserInfo) =>
    useAuthStore.getState().setAuth(token, user),
  refreshToken: () => useAuthStore.getState().refreshToken(),
}
