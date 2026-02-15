import React, { useState } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { Button } from '../components/ui/Button'
import { Input } from '../components/ui/Input'
import { useProviders, useCreateProvider, useDeleteProvider, useToggleProvider, useTestProvider, useUpdateProvider, useSyncSelectedModels } from '../hooks/useProviders'
import type { Provider, CreateProviderDto, UpdateProviderDto } from '../types'
import ModelSelectionDialog from '../components/ModelSelectionDialog'
import { Plus, Trash2, Power, CheckCircle, XCircle, Loader2, Globe, TestTube, RefreshCw, Edit } from 'lucide-react'

const Providers: React.FC = () => {
  const { data: providers, isLoading } = useProviders()
  const createProviderMutation = useCreateProvider()
  const deleteProviderMutation = useDeleteProvider()
  const toggleProviderMutation = useToggleProvider()
  const testProviderMutation = useTestProvider()
  const updateProviderMutation = useUpdateProvider()
  const syncModelsMutation = useSyncSelectedModels()

  const [showForm, setShowForm] = useState(false)
  const [testingProvider, setTestingProvider] = useState<number | null>(null)
  const [editingProvider, setEditingProvider] = useState<Provider | null>(null)
  const [syncingProvider, setSyncingProvider] = useState<Provider | null>(null)
  const [showModelDialog, setShowModelDialog] = useState(false)
  const [editFormData, setEditFormData] = useState<UpdateProviderDto>({
    baseUrl: '',
    apiKey: '',
    supportsResponsesApi: false
  })

  const [formData, setFormData] = useState<CreateProviderDto>({
    name: '',
    providerType: 'openai',
    apiKey: '',
    baseUrl: 'https://api.openai.com',
    supportsResponsesApi: false
  })

  const handleDelete = (id: number) => {
    if (confirm('确定要删除此提供商吗？删除后关联的渠道将无法使用。')) {
      deleteProviderMutation.mutate(id)
    }
  }

  const handleToggle = (id: number, enabled: boolean) => {
    toggleProviderMutation.mutate({ id, enabled: !enabled })
  }

  const handleTest = async (id: number) => {
    setTestingProvider(id)
    try {
      const result = await testProviderMutation.mutateAsync(id)
      alert(result.message)
    } catch (error) {
      alert('连接测试失败')
    } finally {
      setTestingProvider(null)
    }
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    await createProviderMutation.mutateAsync(formData)
    setShowForm(false)
    setFormData({
      name: '',
      providerType: 'openai',
      apiKey: '',
      baseUrl: 'https://api.openai.com',
      supportsResponsesApi: false
    })
  }

  const updateBaseUrl = (providerType: 'openai' | 'anthropic') => {
    if (providerType === 'openai') {
      setFormData({ ...formData, providerType, baseUrl: 'https://api.openai.com' })
    } else {
      setFormData({ ...formData, providerType, baseUrl: 'https://api.anthropic.com' })
    }
  }

  const handleEdit = (provider: Provider) => {
    setEditingProvider(provider)
    setEditFormData({
      baseUrl: provider.baseUrl || '',
      apiKey: '',
      supportsResponsesApi: provider.supportsResponsesApi || false
    })
  }

  const handleEditSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (editingProvider) {
      await updateProviderMutation.mutateAsync({
        id: editingProvider.id,
        data: editFormData
      })
      setEditingProvider(null)
      setEditFormData({ baseUrl: '', apiKey: '', supportsResponsesApi: false })
    }
  }

  const cancelEdit = () => {
    setEditingProvider(null)
    setEditFormData({ baseUrl: '', apiKey: '', supportsResponsesApi: false })
  }

  const handleSyncClick = (provider: Provider) => {
    setSyncingProvider(provider)
    setShowModelDialog(true)
  }

  const handleSyncSubmit = async (selectedModelIds: string[]) => {
    if (syncingProvider) {
      await syncModelsMutation.mutateAsync({
        providerId: syncingProvider.id,
        selectedModelIds
      })
      setShowModelDialog(false)
      setSyncingProvider(null)
    }
  }

  const handleCloseDialog = () => {
    setShowModelDialog(false)
    setSyncingProvider(null)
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
            <h1 className="font-heading text-3xl font-bold text-slate-900">提供商管理</h1>
            <p className="mt-2 text-slate-600">管理LLM服务提供商配置</p>
          </div>
          <Button onClick={() => setShowForm(true)} className="cursor-pointer">
            <Plus className="mr-2 h-4 w-4" />
            添加提供商
          </Button>
        </div>

        {/* 创建表单 */}
        {showForm && (
          <Card>
            <CardHeader>
              <CardTitle>添加新提供商</CardTitle>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    提供商名称
                  </label>
                  <Input
                    type="text"
                    value={formData.name}
                    onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                    placeholder="例如: OpenAI 主账号"
                    required
                    className="cursor-text"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    提供商类型
                  </label>
                  <select
                    value={formData.providerType}
                    onChange={(e) => updateBaseUrl(e.target.value as 'openai' | 'anthropic')}
                    className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-primary-500 focus:outline-none focus:ring-1 focus:ring-primary-500"
                  >
                    <option value="openai">OpenAI</option>
                    <option value="anthropic">Anthropic</option>
                  </select>
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    API密钥
                  </label>
                  <Input
                    type="password"
                    value={formData.apiKey}
                    onChange={(e) => setFormData({ ...formData, apiKey: e.target.value })}
                    placeholder="sk-..."
                    required
                    className="cursor-text"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    Base URL
                  </label>
                  <Input
                    type="url"
                    value={formData.baseUrl}
                    onChange={(e) => setFormData({ ...formData, baseUrl: e.target.value })}
                    placeholder="https://api.openai.com"
                    required
                    className="cursor-text"
                  />
                </div>

                <div className="flex items-center space-x-2">
                  <input
                    type="checkbox"
                    id="supportsResponsesApi"
                    checked={formData.supportsResponsesApi || false}
                    onChange={(e) => setFormData({ ...formData, supportsResponsesApi: e.target.checked })}
                    className="h-4 w-4 rounded border-slate-300 text-primary-600 focus:ring-primary-500 cursor-pointer"
                  />
                  <label htmlFor="supportsResponsesApi" className="text-sm font-medium text-slate-700 cursor-pointer">
                    支持Responses API (/v1/responses)
                  </label>
                </div>

                <div className="flex space-x-2">
                  <Button
                    type="submit"
                    disabled={createProviderMutation.isPending}
                    className="cursor-pointer"
                  >
                    {createProviderMutation.isPending ? (
                      <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    ) : null}
                    创建
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => setShowForm(false)}
                    className="cursor-pointer"
                  >
                    取消
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        )}

        {/* 编辑表单 */}
        {editingProvider && (
          <Card>
            <CardHeader>
              <CardTitle>编辑提供商: {editingProvider.name}</CardTitle>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleEditSubmit} className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    API密钥
                  </label>
                  <Input
                    type="password"
                    value={editFormData.apiKey}
                    onChange={(e) => setEditFormData({ ...editFormData, apiKey: e.target.value })}
                    placeholder="填写则覆盖原密钥，留空则不修改"
                    className="cursor-text"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">
                    Base URL
                  </label>
                  <Input
                    type="url"
                    value={editFormData.baseUrl}
                    onChange={(e) => setEditFormData({ ...editFormData, baseUrl: e.target.value })}
                    placeholder="https://api.openai.com"
                    required
                    className="cursor-text"
                  />
                </div>

                <div className="flex items-center space-x-2">
                  <input
                    type="checkbox"
                    id="editSupportsResponsesApi"
                    checked={editFormData.supportsResponsesApi || false}
                    onChange={(e) => setEditFormData({ ...editFormData, supportsResponsesApi: e.target.checked })}
                    className="h-4 w-4 rounded border-slate-300 text-primary-600 focus:ring-primary-500 cursor-pointer"
                  />
                  <label htmlFor="editSupportsResponsesApi" className="text-sm font-medium text-slate-700 cursor-pointer">
                    支持Responses API (/v1/responses)
                  </label>
                </div>

                <div className="flex space-x-2">
                  <Button
                    type="submit"
                    disabled={updateProviderMutation.isPending}
                    className="cursor-pointer"
                  >
                    {updateProviderMutation.isPending ? (
                      <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    ) : null}
                    保存
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    onClick={cancelEdit}
                    className="cursor-pointer"
                  >
                    取消
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        )}

        {/* 提供商列表 */}
        <div className="grid gap-4">
          {providers && providers.length > 0 ? (
            providers.map((provider) => (
              <Card key={provider.id} className="transition-shadow hover:shadow-md">
                <CardContent className="p-6">
                  <div className="flex items-center justify-between">
                    <div className="flex-1">
                      <div className="flex items-center space-x-3">
                        <h3 className="font-heading text-lg font-semibold text-slate-900">
                          {provider.name}
                        </h3>
                        <div className="flex items-center space-x-2">
                          {provider.enabled ? (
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
                          <span className="inline-flex items-center rounded-full bg-blue-50 px-2 py-1 text-xs font-medium text-blue-700">
                            {provider.providerType === 'openai' ? 'OpenAI' : 'Anthropic'}
                          </span>
                        </div>
                      </div>
                      <div className="mt-2 grid grid-cols-2 gap-4 text-sm text-slate-600">
                        <div className="flex items-center">
                          <Globe className="mr-2 h-4 w-4 text-slate-400" />
                          <span className="font-medium">Base URL:</span>{' '}
                          <span className="ml-1 truncate">{provider.baseUrl}</span>
                        </div>
                        <div className="flex items-center">
                          <span className="font-medium">创建时间:</span>{' '}
                          <span className="ml-1">
                            {new Date(provider.createdAt).toLocaleString('zh-CN')}
                          </span>
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center space-x-2">
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleEdit(provider)}
                        className="cursor-pointer"
                        title="编辑"
                      >
                        <Edit className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleTest(provider.id)}
                        disabled={testingProvider === provider.id}
                        className="cursor-pointer"
                        title="测试连接"
                      >
                        {testingProvider === provider.id ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : (
                          <TestTube className="h-4 w-4" />
                        )}
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleSyncClick(provider)}
                        disabled={syncModelsMutation.isPending}
                        className="cursor-pointer"
                        title="同步模型"
                      >
                        {syncModelsMutation.isPending && syncingProvider?.id === provider.id ? (
                          <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                        ) : (
                          <RefreshCw className="mr-2 h-4 w-4" />
                        )}
                        同步模型
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleToggle(provider.id, provider.enabled)}
                        className="cursor-pointer"
                        title={provider.enabled ? '禁用' : '启用'}
                      >
                        <Power className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleDelete(provider.id)}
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
                  <p className="text-slate-600">还没有配置任何提供商</p>
                  <p className="mt-2 text-sm text-slate-500">
                    点击"添加提供商"按钮添加您的第一个提供商
                  </p>
                </div>
              </CardContent>
            </Card>
          )}
        </div>

        {/* 模型选择对话框 */}
        {syncingProvider && (
          <ModelSelectionDialog
            provider={syncingProvider}
            open={showModelDialog}
            onClose={handleCloseDialog}
            onSubmit={handleSyncSubmit}
            isSyncing={syncModelsMutation.isPending}
          />
        )}
      </div>
  )
}

export default Providers
