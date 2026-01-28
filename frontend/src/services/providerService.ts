import api from './api'

// 提供商类型
export interface Provider {
  id: number
  name: string
  providerType: 'openai' | 'anthropic'
  baseUrl: string
  enabled: boolean
  createdAt: string
  updatedAt: string
}

// 创建提供商DTO
export interface CreateProviderDto {
  name: string
  providerType: 'openai' | 'anthropic'
  apiKey: string
  baseUrl: string
}

// 更新提供商DTO
export interface UpdateProviderDto {
  baseUrl?: string
  apiKey?: string
}

// 测试连接响应
export interface TestConnectionResponse {
  success: boolean
  message: string
  latencyMs: number
}

/**
 * 获取所有提供商
 */
export const getProviders = async (): Promise<Provider[]> => {
  const response = await api.get('/admin/api/providers')
  return response.data
}

/**
 * 获取单个提供商
 */
export const getProvider = async (id: number): Promise<Provider> => {
  const response = await api.get(`/admin/api/providers/${id}`)
  return response.data
}

/**
 * 创建提供商
 */
export const createProvider = async (data: CreateProviderDto): Promise<Provider> => {
  const response = await api.post('/admin/api/providers', data)
  return response.data
}

/**
 * 测试提供商连接
 */
export const testProviderConnection = async (id: number): Promise<TestConnectionResponse> => {
  const response = await api.post(`/admin/api/providers/${id}/test`)
  return response.data
}

export const updateProvider = async (id: number, data: UpdateProviderDto): Promise<Provider> => {
  const response = await api.put(`/admin/api/providers/${id}`, data)
  return response.data
}

/**
 * 删除提供商
 */
export const deleteProvider = async (id: number): Promise<void> => {
  await api.delete(`/admin/api/providers/${id}`)
}

/**
 * 切换提供商状态
 */
export const toggleProvider = async (id: number, enabled: boolean): Promise<Provider> => {
  const response = await api.patch(`/admin/api/providers/${id}/toggle`, null, {
    params: { enabled }
  })
  return response.data
}
