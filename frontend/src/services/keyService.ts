import api from './api'
import type { ApiKey, CreateApiKeyDto, UpdateApiKeyDto, RevealApiKeyResponse } from '../types'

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

// 更新API密钥（新增）
export const updateApiKey = async (id: number, data: UpdateApiKeyDto): Promise<ApiKey> => {
  const response = await api.patch(`/admin/api/keys/${id}`, data)
  return response.data
}

// 查看完整密钥（新增）
export const revealApiKey = async (id: number): Promise<RevealApiKeyResponse> => {
  const response = await api.get(`/admin/api/keys/${id}/reveal`)
  return response.data
}

// 重新生成密钥（新增，可选）
export const regenerateApiKey = async (id: number): Promise<ApiKey> => {
  const response = await api.post(`/admin/api/keys/${id}/regenerate`)
  return response.data
}

// 删除API密钥
export const deleteApiKey = async (id: number): Promise<void> => {
  await api.delete(`/admin/api/keys/${id}`)
}

// 启用/禁用API密钥
export const toggleApiKey = async (id: number, enabled: boolean): Promise<ApiKey> => {
  const response = await api.patch(`/admin/api/keys/${id}/toggle`, {}, {
    params: { enabled: !enabled }
  })
  return response.data
}
