import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { modelService } from '../services/modelService'
import type { Model, ModelsByProvider, SyncModelsResponse, BatchSyncResponse } from '../types'

/**
 * 获取指定提供商的模型列表
 */
export function useModels(providerId?: number) {
  return useQuery({
    queryKey: ['models', 'provider', providerId],
    queryFn: () => modelService.getModelsByProviderId(providerId!),
    enabled: !!providerId,
  })
}

/**
 * 获取所有模型
 */
export function useAllModels() {
  return useQuery({
    queryKey: ['models', 'all'],
    queryFn: () => modelService.getModelsByProvider(),
  })
}

/**
 * 获取按提供商分组的模型列表
 */
export function useModelsByProvider() {
  return useQuery<ModelsByProvider[]>({
    queryKey: ['models', 'byProvider'],
    queryFn: () => modelService.getModelsByProvider(),
  })
}

/**
 * 同步指定提供商的模型
 */
export function useSyncModels() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (providerId: number) => modelService.syncModels(providerId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['models'] })
    },
  })
}

/**
 * 批量同步所有提供商
 */
export function useSyncAllModels() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: () => modelService.syncAllModels(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['models'] })
    },
  })
}

/**
 * 启用/禁用模型
 */
export function useToggleModel() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (modelId: number) => modelService.toggleModel(modelId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['models'] })
    },
  })
}
