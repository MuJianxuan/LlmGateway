import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { getApiKeys, createApiKey, deleteApiKey, toggleApiKey, updateApiKey, revealApiKey } from '../services/keyService'
import type { CreateApiKeyDto, UpdateApiKeyDto } from '../types'

// 查询键
export const KEYS_QUERY_KEY = ['keys']

// 获取所有API密钥
export const useApiKeys = () => {
  return useQuery({
    queryKey: KEYS_QUERY_KEY,
    queryFn: getApiKeys,
  })
}

// 创建API密钥
export const useCreateApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CreateApiKeyDto) => createApiKey(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 删除API密钥
export const useDeleteApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => deleteApiKey(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 切换API密钥状态
export const useToggleApiKey = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: ({ id, enabled }: { id: number; enabled: boolean }) => toggleApiKey(id, enabled),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 更新API密钥（新增）
export const useUpdateApiKey = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateApiKeyDto }) => updateApiKey(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: KEYS_QUERY_KEY })
    },
  })
}

// 查看完整密钥（新增）
export const useRevealApiKey = () => {
  return useMutation({
    mutationFn: (id: number) => revealApiKey(id),
  })
}
