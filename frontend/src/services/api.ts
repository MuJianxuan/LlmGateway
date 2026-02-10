import axios, { AxiosError } from 'axios'
import { API_BASE_URL } from '../utils/constants'
import { authActions } from '../stores/authStore'

// 创建Axios实例
export const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// 请求拦截器 - 添加认证token
api.interceptors.request.use(
  (config) => {
    // 从localStorage获取token
    const token = localStorage.getItem('auth_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器 - 统一错误处理
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as any

    // 统一错误处理
    if (error.response) {
      const { status, data } = error.response

      switch (status) {
        case 401:
          // 未授权处理
          if (!originalRequest._retry) {
            originalRequest._retry = true

            try {
              // 尝试刷新token
              const refreshed = await authActions.refreshToken()

              if (refreshed) {
                // 刷新成功，重试原请求
                const newToken = localStorage.getItem('auth_token')
                if (newToken) {
                  originalRequest.headers.Authorization = `Bearer ${newToken}`
                  return api(originalRequest)
                }
              }
            } catch (refreshError) {
              console.error('Token refresh failed:', refreshError)
            }
          }

          // 刷新失败或重试后仍然401，清除认证状态并跳转登录
          authActions.clearAuth()
          window.location.href = '/login'
          break
        case 403:
          console.error('没有权限访问')
          break
        case 404:
          console.error('请求的资源不存在')
          break
        case 500:
          console.error('服务器内部错误')
          break
        default:
          console.error('请求失败:', data)
      }
    } else if (error.request) {
      // 请求发送但没有收到响应
      console.error('网络错误，请检查连接')
    } else {
      // 请求配置出错
      console.error('请求配置错误:', error.message)
    }
    
    return Promise.reject(error)
  }
)

export default api
