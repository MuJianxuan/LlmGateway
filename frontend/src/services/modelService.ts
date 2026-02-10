import api from './api'
import type { Model, ModelsByProvider, SyncModelsResponse, BatchSyncResponse } from '../types'

/**
 * 模型管理服务
 */
export const modelService = {
  /**
   * 获取所有模型（按提供商分组）
   */
  async getModelsByProvider(): Promise<ModelsByProvider[]> {
    const response = await api.get('/admin/api/models')
    // 按提供商分组
    const models: Model[] = response.data
    const grouped = models.reduce((acc, model) => {
      const key = model.providerId
      if (!acc[key]) {
        acc[key] = {
          providerId: model.providerId,
          providerName: model.providerName,
          models: []
        }
      }
      acc[key].models.push(model)
      return acc
    }, {} as Record<number, ModelsByProvider>)
    
    return Object.values(grouped)
  },
  
  /**
   * 获取指定提供商的模型列表
   */
  async getModelsByProviderId(providerId: number): Promise<Model[]> {
    const response = await api.get(`/admin/api/models/provider/${providerId}`)
    return response.data
  },
  
  /**
   * 同步指定提供商的模型
   */
  async syncModels(providerId: number): Promise<SyncModelsResponse> {
    const response = await api.post(`/admin/api/models/sync/${providerId}`)
    return response.data
  },
  
  /**
   * 批量同步所有提供商
   */
  async syncAllModels(): Promise<BatchSyncResponse> {
    const response = await api.post('/admin/api/models/sync/all')
    return response.data
  },
  
  /**
   * 启用/禁用模型
   */
  async toggleModel(modelId: number): Promise<void> {
    await api.put(`/admin/api/models/${modelId}/toggle`)
  },
}
