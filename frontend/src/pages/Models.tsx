import React, { useState } from 'react'
import Layout from '../components/layout/Layout'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { Button } from '../components/ui/Button'
import { Input } from '../components/ui/Input'
import { useModelsByProvider, useSyncModels, useSyncAllModels, useToggleModel } from '../hooks/useModels'
import { formatNumber, formatRelativeTime } from '../utils/format'
import { RefreshCw, CheckCircle, XCircle, Loader2, Search, ChevronDown, ChevronRight } from 'lucide-react'
import type { ModelsByProvider } from '../types'

const Models: React.FC = () => {
  const { data: modelsByProvider, isLoading, error } = useModelsByProvider()
  const syncMutation = useSyncModels()
  const syncAllMutation = useSyncAllModels()
  const toggleMutation = useToggleModel()
  
  const [searchQuery, setSearchQuery] = useState('')
  const [collapsedProviders, setCollapsedProviders] = useState<Set<number>>(new Set())

  const toggleProviderCollapse = (providerId: number) => {
    setCollapsedProviders(prev => {
      const newSet = new Set(prev)
      if (newSet.has(providerId)) {
        newSet.delete(providerId)
      } else {
        newSet.add(providerId)
      }
      return newSet
    })
  }

  const toggleAllProviders = (collapse: boolean) => {
    if (collapse) {
      setCollapsedProviders(new Set(modelsByProvider?.map(p => p.providerId) || []))
    } else {
      setCollapsedProviders(new Set())
    }
  }

  const allCollapsed = modelsByProvider && modelsByProvider.length > 0 &&
    collapsedProviders.size === modelsByProvider.length

  const filteredModels = modelsByProvider?.map(provider => ({
    ...provider,
    models: provider.models.filter(m => 
      m.modelId.toLowerCase().includes(searchQuery.toLowerCase()) ||
      m.displayName.toLowerCase().includes(searchQuery.toLowerCase())
    )
  })).filter(p => p.models.length > 0)
  
  if (error) {
    return (
      <Layout>
        <div className="flex items-center justify-center h-64">
          <div className="text-red-600">加载失败，请检查API连接</div>
        </div>
      </Layout>
    )
  }
  
  return (
    <Layout>
      <div className="space-y-6">
        {/* 标题栏 */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="font-heading text-3xl font-bold text-slate-900">模型管理</h1>
            <p className="mt-2 text-slate-600">从提供商同步和管理可用模型</p>
          </div>
          <div className="flex gap-2">
            {modelsByProvider && modelsByProvider.length > 0 && (
              <Button
                variant="outline"
                size="sm"
                onClick={() => toggleAllProviders(!allCollapsed)}
              >
                {allCollapsed ? '全部展开' : '全部收起'}
              </Button>
            )}
            <Button
              onClick={() => syncAllMutation.mutate()}
              disabled={syncAllMutation.isPending}
            >
              {syncAllMutation.isPending ? (
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
              ) : (
                <RefreshCw className="mr-2 h-4 w-4" />
              )}
              同步所有模型
            </Button>
          </div>
        </div>
        
        {/* 搜索栏 */}
        <Card>
          <CardContent className="p-4">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <Input
                placeholder="搜索模型..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="pl-10"
              />
            </div>
          </CardContent>
        </Card>
        
        {/* 模型列表 */}
        {isLoading ? (
          <div className="flex items-center justify-center h-64">
            <Loader2 className="h-6 w-6 animate-spin text-slate-600" />
          </div>
        ) : filteredModels && filteredModels.length > 0 ? (
          <div className="grid gap-6">
            {filteredModels.map((provider) => (
              <Card key={provider.providerId}>
                <CardHeader>
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => toggleProviderCollapse(provider.providerId)}
                        className="p-1 h-8 w-8"
                      >
                        {collapsedProviders.has(provider.providerId) ? (
                          <ChevronRight className="h-4 w-4" />
                        ) : (
                          <ChevronDown className="h-4 w-4" />
                        )}
                      </Button>
                      <CardTitle className="text-lg">{provider.providerName}</CardTitle>
                      <span className="text-sm text-slate-500">
                        ({provider.models.length} 个模型)
                      </span>
                    </div>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => syncMutation.mutate(provider.providerId)}
                      disabled={syncMutation.isPending}
                    >
                      {syncMutation.isPending ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <RefreshCw className="h-4 w-4" />
                      )}
                    </Button>
                  </div>
                </CardHeader>
                {!collapsedProviders.has(provider.providerId) && (
                  <CardContent>
                    <div className="overflow-x-auto">
                      <table className="w-full">
                        <thead>
                          <tr className="border-b border-slate-200">
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">模型ID</th>
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">显示名称</th>
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">上下文长度</th>
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">最后同步</th>
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">状态</th>
                            <th className="pb-3 text-left text-sm font-medium text-slate-600">操作</th>
                          </tr>
                        </thead>
                        <tbody>
                          {provider.models.map((model) => (
                            <tr key={model.id} className="border-b border-slate-100">
                              <td className="py-3 font-mono text-sm">{model.modelId}</td>
                              <td className="py-3 text-sm">{model.displayName}</td>
                              <td className="py-3 text-sm">
                                {model.contextLength ? formatNumber(model.contextLength) : '-'}
                              </td>
                              <td className="py-3 text-sm text-slate-600">
                                {formatRelativeTime(model.lastSyncedAt)}
                              </td>
                              <td className="py-3">
                                {model.enabled ? (
                                  <span className="inline-flex items-center text-green-700">
                                    <CheckCircle className="mr-1 h-3 w-3" />
                                    启用
                                  </span>
                                ) : (
                                  <span className="inline-flex items-center text-slate-500">
                                    <XCircle className="mr-1 h-3 w-3" />
                                    禁用
                                  </span>
                                )}
                              </td>
                              <td className="py-3">
                                <Button
                                  size="sm"
                                  variant="ghost"
                                  onClick={() => toggleMutation.mutate(model.id)}
                                  disabled={toggleMutation.isPending}
                                >
                                  切换
                                </Button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </CardContent>
                )}
              </Card>
            ))}
          </div>
        ) : (
          <Card>
            <CardContent className="p-12 text-center">
              <p className="text-slate-600">
                {searchQuery ? '未找到匹配的模型' : '未找到模型，请先同步提供商的模型列表'}
              </p>
            </CardContent>
          </Card>
        )}
      </div>
    </Layout>
  )
}

export default Models
