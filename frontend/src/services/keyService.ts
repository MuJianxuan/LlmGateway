import api from './api'
import type { ApiKey, CreateApiKeyDto } from '../types'

// 获取所有API密钥
export const getApiKeys = async (): Promise<ApiKey[]> => {
  const response = await api.get('/admin/api/keys')
  return response.data
}

// 获取单个API密钥(含统计数据)
export const getApiKey = async (id: number): Promise<ApiKey> => {
  const response = await api.get(`/admin/api/keys/${id}`)
  return response.data
}

// 创建API密钥
export const createApiKey = async (data: CreateApiKeyDto): Promise<ApiKey> => {
  const response = await api.post('/admin/api/keys', data)
  return response.data
}

// 删除API密钥
export const deleteApiKey = async (id: number): Promise<void> => {
  await api.delete(`/admin/api/keys/${id}`)
}

// 启用/禁用API密钥
export const toggleApiKey = async (id: number): Promise<ApiKey> => {
  const response = await api.patch(`/admin/api/keys/${id}/toggle`)
  return response.data
}
