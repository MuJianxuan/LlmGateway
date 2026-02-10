import React, { useState } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { Button } from '../components/ui/Button'
import { Input } from '../components/ui/Input'
import { useChannels, useCreateChannel, useUpdateChannel, useDeleteChannel, useToggleChannel, useProviders } from '../hooks/useChannels'
import { useModels } from '../hooks/useModels'
import type { Channel, CreateChannelDto } from '../types'
import { Plus, Pencil, Trash2, Power, CheckCircle, XCircle, Loader2, Copy, Check } from 'lucide-react'

const Channels: React.FC = () => {
  const { data: channels, isLoading } = useChannels()
  const { data: providers } = useProviders()
  const [selectedProvider, setSelectedProvider] = useState<number>()
  const { data: models, isLoading: modelsLoading } = useModels(selectedProvider)
  const deleteChannelMutation = useDeleteChannel()
  const toggleChannelMutation = useToggleChannel()
  const createChannelMutation = useCreateChannel()
  const updateChannelMutation = useUpdateChannel()

  const [showForm, setShowForm] = useState(false)
  const [editingChannel, setEditingChannel] = useState<Channel | null>(null)
  const [copiedField, setCopiedField] = useState<string | null>(null)
  const [formData, setFormData] = useState<CreateChannelDto>({
    name: '',
    providerId: 0,
    modelAlias: '',
    modelName: '',
    weight: 10,
    timeoutMs: 30000,
    maxRetries: 3,
    rateLimitRpm: 500
  })

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!formData.providerId) {
      alert('请选择提供商')
      return
    }
    try {
      if (editingChannel) {
        // 编辑模式
        await updateChannelMutation.mutateAsync({ id: editingChannel.id, data: formData })
      } else {
        // 创建模式
        await createChannelMutation.mutateAsync(formData)
      }
      setShowForm(false)
      setEditingChannel(null)
      resetFormData()
    } catch (error) {
      console.error(editingChannel ? '更新渠道失败:' : '创建渠道失败:', error)
    }
  }

  const resetFormData = () => {
    setFormData({
      name: '',
      providerId: 0,
      modelAlias: '',
      modelName: '',
      weight: 10,
      timeoutMs: 30000,
      maxRetries: 3,
      rateLimitRpm: 500
    })
    setSelectedProvider(undefined)
  }

  const handleEdit = (channel: Channel) => {
    setEditingChannel(channel)
    setFormData({
      name: channel.name,
      providerId: channel.providerId,
      modelAlias: channel.modelAlias,
      modelName: channel.modelName,
      weight: channel.weight,
      timeoutMs: channel.timeoutMs || 30000,
      maxRetries: channel.maxRetries || 3,
      rateLimitRpm: channel.rateLimitRpm || 500
    })
    setSelectedProvider(channel.providerId)
    setShowForm(true)
  }

  const handleCloseForm = () => {
    setShowForm(false)
    setEditingChannel(null)
    resetFormData()
  }

  const handleDelete = (id: number) => {
    if (confirm('确定要删除此渠道吗？')) {
      deleteChannelMutation.mutate(id)
    }
  }

  const handleToggle = (id: number) => {
    toggleChannelMutation.mutate(id)
  }

  const handleCopy = async (text: string, fieldId: string) => {
    try {
      await navigator.clipboard.writeText(text)
      setCopiedField(fieldId)
      setTimeout(() => setCopiedField(null), 1000)
    } catch (error) {
      console.error('复制失败:', error)
    }
  }

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-6 w-6 animate-spin text-slate-600" />
      </div>
    )
  }

  return (
    <div className="space-y-6">
        {/* 页面标题 */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="font-heading text-3xl font-bold text-slate-900">渠道管理</h1>
            <p className="mt-2 text-slate-600">管理模型渠道和调度权重</p>
          </div>
          <Button onClick={() => setShowForm(true)} className="cursor-pointer">
            <Plus className="mr-2 h-4 w-4" />
            创建渠道
          </Button>
        </div>

        {/* 渠道列表 */}
        <div className="grid gap-4">
          {channels && channels.length > 0 ? (
            channels.map((channel) => (
              <Card key={channel.id} className="transition-shadow hover:shadow-md">
                <CardContent className="p-6">
                  <div className="flex items-center justify-between">
                    <div className="flex-1">
                      <div className="flex items-center space-x-3">
                        <h3 className="font-heading text-lg font-semibold text-slate-900">
                          {channel.name}
                        </h3>
                        <div className="flex items-center space-x-2">
                          {channel.enabled ? (
                            <span className="inline-flex items-center rounded-full bg-green-50 px-2 py-1 text-xs font-medium text-green-700">
                              <CheckCircle className="mr-1 h-3 w-3" />
                              启用
                            </span>
                          ) : (
                            <span className="inline-flex items-center rounded-full bg-slate-100 px-2 py-1 text-xs font-medium text-slate-600">
                              <XCircle className="mr-1 h-3 w-3" />
                              禁用
                            </span>
                          )}
                          {channel.healthStatus === 'healthy' ? (
                            <span className="inline-flex items-center rounded-full bg-blue-50 px-2 py-1 text-xs font-medium text-blue-700">
                              健康
                            </span>
                          ) : (
                            <span className="inline-flex items-center rounded-full bg-red-50 px-2 py-1 text-xs font-medium text-red-700">
                              不健康
                            </span>
                          )}
                        </div>
                      </div>
                      <div className="mt-2 grid grid-cols-2 gap-4 text-sm text-slate-600 sm:grid-cols-4">
                        <div>
                          <span className="font-medium">提供商:</span>{' '}
                          {channel.providerName || `Provider #${channel.providerId}`}
                        </div>
                        <div>
                          <span className="font-medium">模型:</span>{' '}
                          <span className="text-slate-900">{channel.modelName}</span>
                          <button
                            onClick={() => handleCopy(channel.modelName, `modelName-${channel.id}`)}
                            className="ml-1.5 inline-flex items-center p-1 text-slate-400 hover:text-primary-600 transition-colors rounded hover:bg-slate-100"
                            title="复制模型名称"
                          >
                            {copiedField === `modelName-${channel.id}` ? (
                              <Check className="h-3.5 w-3.5 text-green-600" />
                            ) : (
                              <Copy className="h-3.5 w-3.5" />
                            )}
                          </button>
                        </div>
                        <div>
                          <span className="font-medium">别名:</span>{' '}
                          <code className="rounded bg-slate-100 px-1.5 py-0.5 text-xs">
                            {channel.modelAlias}
                          </code>
                          <button
                            onClick={() => handleCopy(channel.modelAlias, `modelAlias-${channel.id}`)}
                            className="ml-1.5 inline-flex items-center p-1 text-slate-400 hover:text-primary-600 transition-colors rounded hover:bg-slate-100"
                            title="复制模型别名"
                          >
                            {copiedField === `modelAlias-${channel.id}` ? (
                              <Check className="h-3.5 w-3.5 text-green-600" />
                            ) : (
                              <Copy className="h-3.5 w-3.5" />
                            )}
                          </button>
                        </div>
                        <div>
                          <span className="font-medium">权重:</span>{' '}
                          <span className="font-heading font-semibold text-primary-600">
                            {channel.weight}
                          </span>
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center space-x-2">
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleToggle(channel.id)}
                        className="cursor-pointer"
                        title={channel.enabled ? '禁用' : '启用'}
                      >
                        <Power className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleEdit(channel)}
                        className="cursor-pointer"
                        title="编辑"
                      >
                        <Pencil className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleDelete(channel.id)}
                        className="cursor-pointer text-red-600 hover:text-red-700"
                        title="删除"
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </div>
                </CardContent>
              </Card>
            ))
          ) : (
            <Card>
              <CardContent className="flex flex-col items-center justify-center py-12">
                <div className="text-center">
                  <p className="text-slate-600">还没有配置任何渠道</p>
                  <p className="mt-2 text-sm text-slate-500">
                    点击"创建渠道"按钮添加您的第一个渠道
                  </p>
                </div>
              </CardContent>
            </Card>
          )}
        </div>

        {/* 创建/编辑渠道表单 */}
        {showForm && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
            <Card className="w-full max-w-md">
              <CardHeader>
                <CardTitle>{editingChannel ? '编辑渠道' : '创建新渠道'}</CardTitle>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleSubmit} className="space-y-4">
                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      渠道名称 <span className="text-red-500">*</span>
                    </label>
                    <Input
                      type="text"
                      value={formData.name}
                      onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                      placeholder="例如: GPT-4 主渠道"
                      required
                      className="cursor-text"
                    />
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      提供商 <span className="text-red-500">*</span>
                    </label>
                    <select
                      value={formData.providerId}
                      onChange={(e) => {
                        const providerId = Number(e.target.value)
                        setFormData({ ...formData, providerId })
                        setSelectedProvider(providerId)
                      }}
                      disabled={!!editingChannel}
                      className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-primary-500 focus:outline-none focus:ring-1 focus:ring-primary-500 disabled:bg-slate-100 disabled:cursor-not-allowed"
                      required
                    >
                      <option value="0">请选择提供商</option>
                      {providers?.map((provider) => (
                        <option key={provider.id} value={provider.id}>
                          {provider.name} ({provider.providerType})
                        </option>
                      ))}
                    </select>
                    {editingChannel && (
                      <p className="mt-1 text-xs text-slate-500">编辑模式下不允许修改提供商</p>
                    )}
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      模型别名 <span className="text-red-500">*</span>
                    </label>
                    <Input
                      type="text"
                      value={formData.modelAlias}
                      onChange={(e) => setFormData({ ...formData, modelAlias: e.target.value })}
                      placeholder="例如: gpt-4"
                      required
                      className="cursor-text"
                    />
                    <p className="mt-1 text-xs text-slate-500">客户端调用时使用的模型名称</p>
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      实际模型名称 <span className="text-red-500">*</span>
                    </label>
                    {modelsLoading ? (
                      <div className="flex items-center text-sm text-slate-600 py-2">
                        <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                        加载模型列表...
                      </div>
                    ) : (
                      <select
                        value={formData.modelName}
                        onChange={(e) => {
                          const selectedModelId = e.target.value
                          const selectedModel = models?.find(m => m.modelId === selectedModelId)

                          setFormData({
                            ...formData,
                            modelName: selectedModelId,
                            name: selectedModel?.displayName || formData.name,
                            modelAlias: selectedModel?.modelId || formData.modelAlias
                          })
                        }}
                        disabled={!selectedProvider || !models || models.length === 0}
                        className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-primary-500 focus:outline-none focus:ring-1 focus:ring-primary-500 disabled:bg-slate-100 disabled:cursor-not-allowed"
                        required
                      >
                        <option value="">请选择模型</option>
                        {models?.map((model) => (
                          <option key={model.id} value={model.modelId}>
                            {model.displayName} ({model.modelId})
                          </option>
                        ))}
                      </select>
                    )}
                    {!selectedProvider && (
                      <p className="mt-1 text-xs text-slate-500">请先选择提供商</p>
                    )}
                    {selectedProvider && models && models.length === 0 && (
                      <p className="mt-1 text-xs text-orange-500">该提供商暂无可用模型，请先在模型管理页面同步</p>
                    )}
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      权重
                    </label>
                    <Input
                      type="number"
                      value={formData.weight}
                      onChange={(e) => setFormData({ ...formData, weight: Number(e.target.value) })}
                      min="1"
                      max="100"
                      className="cursor-text"
                    />
                    <p className="mt-1 text-xs text-slate-500">负载均衡权重 (1-100)</p>
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      超时时间 (ms)
                    </label>
                    <Input
                      type="number"
                      value={formData.timeoutMs}
                      onChange={(e) => setFormData({ ...formData, timeoutMs: Number(e.target.value) })}
                      min="1000"
                      step="1000"
                      className="cursor-text"
                    />
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      最大重试次数
                    </label>
                    <Input
                      type="number"
                      value={formData.maxRetries}
                      onChange={(e) => setFormData({ ...formData, maxRetries: Number(e.target.value) })}
                      min="0"
                      max="10"
                      className="cursor-text"
                    />
                  </div>

                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-1">
                      速率限制 (RPM)
                    </label>
                    <Input
                      type="number"
                      value={formData.rateLimitRpm}
                      onChange={(e) => setFormData({ ...formData, rateLimitRpm: Number(e.target.value) })}
                      min="1"
                      className="cursor-text"
                    />
                    <p className="mt-1 text-xs text-slate-500">每分钟请求限制</p>
                  </div>

                  <div className="flex justify-end space-x-2 pt-4">
                    <Button
                      type="button"
                      variant="outline"
                      onClick={handleCloseForm}
                      className="cursor-pointer"
                    >
                      取消
                    </Button>
                    <Button
                      type="submit"
                      disabled={createChannelMutation.isPending || updateChannelMutation.isPending}
                      className="cursor-pointer"
                    >
                      {(createChannelMutation.isPending || updateChannelMutation.isPending) ? (
                        <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                      ) : null}
                      {editingChannel ? '保存' : '创建'}
                    </Button>
                  </div>
                </form>
              </CardContent>
            </Card>
          </div>
        )}
      </div>
  )
}

export default Channels
