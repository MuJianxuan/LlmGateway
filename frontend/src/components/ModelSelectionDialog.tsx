import React, { useState, useMemo } from 'react'
import { Loader2, Check, Search, ChevronDown, ChevronUp } from 'lucide-react'
import { useProviderModels } from '../hooks/useProviders'
import type { Provider, ModelSelectionItem } from '../types'

interface ModelSelectionDialogProps {
  provider: Provider
  open: boolean
  onClose: () => void
  onSubmit: (selectedModelIds: string[]) => void
  isSyncing?: boolean
}

/**
 * 模型选择对话框组件
 * 用于在同步前选择要同步的模型
 */
const ModelSelectionDialog: React.FC<ModelSelectionDialogProps> = ({
  provider,
  open,
  onClose,
  onSubmit,
  isSyncing = false
}) => {
  const { data: providerModels, isLoading } = useProviderModels(provider.id)
  const [searchQuery, setSearchQuery] = useState('')
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set())
  const [showAll, setShowAll] = useState(false)

  // 当数据加载时，默认选中已同步的模型
  React.useEffect(() => {
    if (providerModels?.availableModels) {
      const defaultSelected = new Set(
        providerModels.availableModels
          .filter(m => m.synced)
          .map(m => m.modelId)
      )
      setSelectedIds(defaultSelected)
    }
  }, [providerModels])

  // 过滤模型
  const filteredModels = useMemo(() => {
    if (!providerModels?.availableModels) return []

    const query = searchQuery.toLowerCase().trim()
    if (!query) return providerModels.availableModels

    return providerModels.availableModels.filter(m =>
      m.modelId.toLowerCase().includes(query) ||
      m.displayName.toLowerCase().includes(query)
    )
  }, [providerModels, searchQuery])

  // 显示的模型列表（默认只显示前20个，点击"显示全部"展开）
  const displayModels = useMemo(() => {
    if (!filteredModels.length) return []
    if (showAll) return filteredModels
    return filteredModels.slice(0, 20)
  }, [filteredModels, showAll])

  const toggleModel = (modelId: string) => {
    setSelectedIds(prev => {
      const newSet = new Set(prev)
      if (newSet.has(modelId)) {
        newSet.delete(modelId)
      } else {
        newSet.add(modelId)
      }
      return newSet
    })
  }

  const toggleAll = () => {
    if (selectedIds.size === filteredModels.length) {
      // 全部取消选中
      setSelectedIds(new Set())
    } else {
      // 全部选中
      setSelectedIds(new Set(filteredModels.map(m => m.modelId)))
    }
  }

  const handleSubmit = () => {
    if (selectedIds.size === 0) {
      alert('请至少选择一个模型')
      return
    }
    onSubmit(Array.from(selectedIds))
  }

  const hasMore = filteredModels.length > 20

  if (!open) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-white rounded-lg shadow-xl w-full max-w-4xl max-h-[80vh] flex flex-col m-4">
        {/* 标题栏 */}
        <div className="flex items-center justify-between p-6 border-b">
          <div>
            <h2 className="text-2xl font-bold text-slate-900">选择要同步的模型</h2>
            <p className="mt-1 text-sm text-slate-600">
              提供商: {provider.name} ({provider.providerType === 'openai' ? 'OpenAI' : 'Anthropic'})
            </p>
          </div>
          <button
            onClick={onClose}
            disabled={isSyncing}
            className="text-slate-400 hover:text-slate-600 disabled:opacity-50"
          >
            ✕
          </button>
        </div>

        {/* 工具栏 */}
        <div className="flex items-center justify-between p-4 border-b bg-slate-50">
          <div className="flex items-center gap-4">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                placeholder="搜索模型..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="pl-10 pr-4 py-2 border border-slate-300 rounded-md text-sm focus:border-blue-500 focus:outline-none focus:ring-1 focus:ring-blue-500"
                disabled={isLoading || isSyncing}
              />
            </div>
            <button
              onClick={toggleAll}
              disabled={isLoading || isSyncing}
              className="px-3 py-2 text-sm text-blue-600 hover:text-blue-700 disabled:opacity-50"
            >
              {selectedIds.size === filteredModels.length ? '取消全选' : '全选'}
            </button>
            <span className="text-sm text-slate-600">
              已选择 <span className="font-semibold text-blue-600">{selectedIds.size}</span> / {filteredModels.length} 个模型
            </span>
          </div>
        </div>

        {/* 模型列表 */}
        <div className="flex-1 overflow-y-auto p-4">
          {isLoading ? (
            <div className="flex items-center justify-center py-12">
              <Loader2 className="h-6 w-6 animate-spin text-slate-600" />
              <span className="ml-2 text-slate-600">加载模型列表...</span>
            </div>
          ) : filteredModels.length === 0 ? (
            <div className="text-center py-12 text-slate-600">
              {searchQuery ? '未找到匹配的模型' : '该提供商没有可用模型'}
            </div>
          ) : (
            <div className="space-y-2">
              {displayModels.map((model) => {
                const isSelected = selectedIds.has(model.modelId)
                return (
                  <div
                    key={model.modelId}
                    onClick={() => toggleModel(model.modelId)}
                    className={`flex items-center justify-between p-4 rounded-lg border-2 cursor-pointer transition-all ${
                      isSelected
                        ? 'border-blue-500 bg-blue-50'
                        : 'border-slate-200 hover:border-slate-300 hover:bg-slate-50'
                    }`}
                  >
                    <div className="flex items-center gap-4 flex-1">
                      <div className={`w-5 h-5 rounded border-2 flex items-center justify-center ${
                        isSelected ? 'border-blue-500 bg-blue-500' : 'border-slate-300'
                      }`}>
                        {isSelected && <Check className="h-3 w-3 text-white" />}
                      </div>
                      <div className="flex-1">
                        <div className="flex items-center gap-2">
                          <span className="font-mono text-sm font-medium text-slate-900">
                            {model.modelId}
                          </span>
                          {model.synced && (
                            <span className="inline-flex items-center px-2 py-0.5 text-xs font-medium rounded-full bg-green-100 text-green-800">
                              已同步
                            </span>
                          )}
                          {model.enabled && (
                            <span className="inline-flex items-center px-2 py-0.5 text-xs font-medium rounded-full bg-blue-100 text-blue-800">
                              启用
                            </span>
                          )}
                        </div>
                        <div className="mt-1 text-sm text-slate-600">
                          {model.displayName}
                          {model.contextLength && (
                            <span className="ml-2 text-slate-500">
                              ({(model.contextLength / 1000).toFixed(0)}K 上下文)
                            </span>
                          )}
                        </div>
                      </div>
                    </div>
                  </div>
                )
              })}
              {hasMore && (
                <button
                  onClick={() => setShowAll(!showAll)}
                  disabled={isSyncing}
                  className="w-full py-3 text-sm text-blue-600 hover:text-blue-700 flex items-center justify-center gap-1 disabled:opacity-50"
                >
                  {showAll ? (
                    <>
                      <ChevronUp className="h-4 w-4" />
                      收起模型列表
                    </>
                  ) : (
                    <>
                      <ChevronDown className="h-4 w-4" />
                      显示剩余 {filteredModels.length - 20} 个模型
                    </>
                  )}
                </button>
              )}
            </div>
          )}
        </div>

        {/* 底部按钮 */}
        <div className="flex items-center justify-end gap-3 p-6 border-t bg-slate-50">
          <button
            onClick={onClose}
            disabled={isSyncing}
            className="px-4 py-2 text-sm font-medium text-slate-700 bg-white border border-slate-300 rounded-md hover:bg-slate-50 disabled:opacity-50"
          >
            取消
          </button>
          <button
            onClick={handleSubmit}
            disabled={isLoading || isSyncing || selectedIds.size === 0}
            className="px-4 py-2 text-sm font-medium text-white bg-blue-600 rounded-md hover:bg-blue-700 disabled:opacity-50 flex items-center gap-2"
          >
            {isSyncing ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" />
                同步中...
              </>
            ) : (
              <>
                <Check className="h-4 w-4" />
                同步选中的模型 ({selectedIds.size})
              </>
            )}
          </button>
        </div>
      </div>
    </div>
  )
}

export default ModelSelectionDialog
