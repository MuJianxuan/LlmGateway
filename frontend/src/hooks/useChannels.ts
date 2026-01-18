import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { getChannels, createChannel, updateChannel, deleteChannel, toggleChannel } from '../services/channelService'
import { getProviders } from '../services/providerService'
import type { CreateChannelDto } from '../types'

// 查询键
export const CHANNELS_QUERY_KEY = ['channels']

// 获取所有渠道
export const useChannels = () => {
  return useQuery({
    queryKey: CHANNELS_QUERY_KEY,
    queryFn: getChannels,
    refetchInterval: 30000, // 每30秒自动刷新
  })
}

// 获取所有提供商（用于渠道管理页面）
export const useProviders = () => {
  return useQuery({
    queryKey: ['providers'],
    queryFn: getProviders,
  })
}

// 创建渠道
export const useCreateChannel = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CreateChannelDto) => createChannel(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CHANNELS_QUERY_KEY })
    },
  })
}

// 更新渠道
export const useUpdateChannel = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: Partial<CreateChannelDto> }) =>
      updateChannel(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CHANNELS_QUERY_KEY })
    },
  })
}

// 删除渠道
export const useDeleteChannel = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => deleteChannel(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CHANNELS_QUERY_KEY })
    },
  })
}

// 切换渠道状态
export const useToggleChannel = () => {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => toggleChannel(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CHANNELS_QUERY_KEY })
    },
  })
}
