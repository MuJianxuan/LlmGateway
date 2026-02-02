import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { getProviders, createProvider, deleteProvider, toggleProvider, testProviderConnection, updateProvider, getProviderModels, syncSelectedModels } from '../services/providerService'
import type { Provider, CreateProviderDto, UpdateProviderDto } from './../types'
import type { ProviderModelsResponse, SyncModelsResponse } from '../types'

/**
 * 获取所有提供商
 */
export const useProviders = () => {
  return useQuery({
    queryKey: ['providers'],
    queryFn: getProviders,
  })
}

/**
 * 获取单个提供商
 */
export const useProvider = (id: number) => {
  return useQuery({
    queryKey: ['providers', id],
    queryFn: () => getProvider(id),
    enabled: !!id,
  })
}

/**
 * 创建提供商
 */
export const useCreateProvider = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (data: CreateProviderDto) => createProvider(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['providers'] })
    },
  })
}

/**
 * 删除提供商
 */
export const useDeleteProvider = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (id: number) => deleteProvider(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['providers'] })
    },
  })
}

/**
 * 切换提供商状态
 */
export const useToggleProvider = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ id, enabled }: { id: number; enabled: boolean }) =>
      toggleProvider(id, enabled),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['providers'] })
    },
  })
}

/**
 * 测试提供商连接
 */
export const useTestProvider = () => {
  return useMutation({
    mutationFn: (id: number) => testProviderConnection(id),
  })
}

/**
 * 更新提供商
 */
export const useUpdateProvider = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateProviderDto }) =>
      updateProvider(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['providers'] })
    },
  })
}

/**
 * 获取提供商的可用模型列表（含同步状态）
 */
export const useProviderModels = (providerId: number) => {
  return useQuery({
    queryKey: ['providerModels', providerId],
    queryFn: () => getProviderModels(providerId),
    enabled: !!providerId,
  })
}

/**
 * 选择性同步模型
 */
export const useSyncSelectedModels = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ providerId, selectedModelIds }: { providerId: number; selectedModelIds: string[] }) =>
      syncSelectedModels(providerId, selectedModelIds),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['models'] })
      queryClient.invalidateQueries({ queryKey: ['providerModels'] })
    },
  })
}


// 为了避免循环依赖，在这里动态导入
async function getProvider(id: number): Promise<Provider> {
  const { default: api } = await import('../services/api')
  const response = await api.get(`/admin/api/providers/${id}`)
  return response.data
}
