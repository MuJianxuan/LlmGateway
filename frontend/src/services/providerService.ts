import api from './api'
import type { ProviderModelsResponse, SyncModelsResponse, Provider, CreateProviderDto, UpdateProviderDto, TestConnectionResponse } from '../types'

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

/**
 * 获取提供商的可用模型列表（含同步状态）
 */
export const getProviderModels = async (providerId: number): Promise<ProviderModelsResponse> => {
  const response = await api.get(`/admin/api/providers/${providerId}/models`)
  return response.data
}

/**
 * 选择性同步模型
 */
export const syncSelectedModels = async (providerId: number, selectedModelIds: string[]): Promise<SyncModelsResponse> => {
  const response = await api.post(`/admin/api/providers/${providerId}/sync-models`, {
    selectedModelIds
  })
  return response.data
}
