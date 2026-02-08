import api from './api'
import type { LoginRequest, LoginResponse, UserInfo } from '../types'

/**
 * 认证服务
 * 处理登录、登出、获取用户信息等
 */
export const authService = {
  /**
   * 用户登录
   */
  async login(data: LoginRequest): Promise<LoginResponse> {
    const response = await api.post<LoginResponse>('/auth/login', data)
    return response.data
  },

  /**
   * 用户登出
   */
  async logout(): Promise<void> {
    await api.post('/auth/logout')
  },

  /**
   * 获取当前登录用户信息
   */
  async getCurrentUser(): Promise<UserInfo> {
    const response = await api.get<UserInfo>('/auth/me')
    return response.data
  },

  /**
   * 刷新Token
   */
  async refreshToken(token: string): Promise<{
    token: string
    type: string
    expiresIn: number
    needsRelogin: boolean
  }> {
    const response = await api.post('/auth/refresh-token', { token })
    return response.data
  },
}
