import api from './api'
import type { Channel, CreateChannelDto } from '../types'

// 获取所有渠道
export const getChannels = async (): Promise<Channel[]> => {
  const response = await api.get('/admin/api/channels')
  return response.data
}

// 获取单个渠道
export const getChannel = async (id: number): Promise<Channel> => {
  const response = await api.get(`/admin/api/channels/${id}`)
  return response.data
}

// 创建渠道
export const createChannel = async (data: CreateChannelDto): Promise<Channel> => {
  const response = await api.post('/admin/api/channels', data)
  return response.data
}

// 更新渠道
export const updateChannel = async (id: number, data: Partial<CreateChannelDto>): Promise<Channel> => {
  const response = await api.put(`/admin/api/channels/${id}`, data)
  return response.data
}

// 删除渠道
export const deleteChannel = async (id: number): Promise<void> => {
  await api.delete(`/admin/api/channels/${id}`)
}

// 启用/禁用渠道
export const toggleChannel = async (id: number): Promise<Channel> => {
  const response = await api.patch(`/admin/api/channels/${id}/toggle`)
  return response.data
}

// 测试渠道连通性
export const testChannel = async (id: number): Promise<{ success: boolean; latency: number }> => {
  const response = await api.post(`/admin/api/channels/${id}/test`)
  return response.data
}
