import React, { useState } from 'react'
import Layout from '../components/layout/Layout'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { Button } from '../components/ui/Button'
import { Input } from '../components/ui/Input'
import { useApiKeys, useCreateApiKey, useDeleteApiKey, useToggleApiKey, useUpdateApiKey, useRevealApiKey } from '../hooks/useKeys'
import { Plus, Trash2, Power, Copy, CheckCircle, XCircle, Loader2, Eye, Edit3 } from 'lucide-react'

const Keys: React.FC = () => {
  const { data: keys, isLoading } = useApiKeys()
  const createKeyMutation = useCreateApiKey()
  const deleteKeyMutation = useDeleteApiKey()
  const toggleKeyMutation = useToggleApiKey()
  const updateKeyMutation = useUpdateApiKey()
  const revealKeyMutation = useRevealApiKey()

  const [showForm, setShowForm] = useState(false)
  const [showEditForm, setShowEditForm] = useState(false)
  const [editingKeyId, setEditingKeyId] = useState<number | null>(null)
  const [editKeyName, setEditKeyName] = useState('')
  const [editKeyRpm, setEditKeyRpm] = useState(1000)
  const [editKeyRpd, setEditKeyRpd] = useState(10000)
  const [editKeyEnabled, setEditKeyEnabled] = useState(true)
  const [newKeyName, setNewKeyName] = useState('')
  const [copiedKey, setCopiedKey] = useState<string | null>(null)
  const [revealedKey, setRevealedKey] = useState<{ id: number; fullKey: string } | null>(null)

  const handleCreate = async () => {
    if (!newKeyName.trim()) return
    
    try {
      const result = await createKeyMutation.mutateAsync({
        name: newKeyName,
      }) as { fullKey?: string }

      // 自动复制到剪贴板
      if (result.fullKey) {
        await navigator.clipboard.writeText(result.fullKey)
        setCopiedKey(result.fullKey)
        setTimeout(() => setCopiedKey(null), 3000)
      }

      setNewKeyName('')
      setShowForm(false)
    } catch (error) {
      console.error('创建密钥失败:', error)
    }
  }

  const handleEdit = (key: any) => {
    setEditingKeyId(key.id)
    setEditKeyName(key.name)
    setEditKeyRpm(key.rateLimitRpm)
    setEditKeyRpd(key.rateLimitRpd)
    setEditKeyEnabled(key.enabled)
    setShowEditForm(true)
  }

  const handleUpdate = async () => {
    if (!editingKeyId) return

    try {
      await updateKeyMutation.mutateAsync({
        id: editingKeyId,
        data: {
          name: editKeyName,
          rateLimitRpm: editKeyRpm,
          rateLimitRpd: editKeyRpd,
          enabled: editKeyEnabled,
        },
      })
      setShowEditForm(false)
      setEditingKeyId(null)
    } catch (error) {
      console.error('更新密钥失败:', error)
    }
  }

  const handleReveal = async (id: number) => {
    try {
      const result = await revealKeyMutation.mutateAsync(id)
      if (result.fullKey) {
        setRevealedKey({ id, fullKey: result.fullKey })
      }
    } catch (error) {
      console.error('查看密钥失败:', error)
    }
  }

  const handleDelete = (id: number) => {
    if (confirm('确定要删除此API密钥吗？此操作不可撤销。')) {
      deleteKeyMutation.mutate(id)
    }
  }

  const handleToggle = (id: number, currentEnabled: boolean) => {
    toggleKeyMutation.mutate({ id, enabled: currentEnabled })
  }

  const handleCopy = (key: string) => {
    navigator.clipboard.writeText(key)
    setCopiedKey(key)
    setTimeout(() => setCopiedKey(null), 2000)
  }

  if (isLoading) {
    return (
      <Layout>
        <div className="flex items-center justify-center h-64">
          <Loader2 className="h-6 w-6 animate-spin text-slate-600" />
        </div>
      </Layout>
    )
  }

  return (
    <Layout>
      <div className="space-y-6">
        {/* 页面标题 */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="font-heading text-3xl font-bold text-slate-900">API 密钥</h1>
            <p className="mt-2 text-slate-600">管理您的API访问密钥</p>
          </div>
          <Button onClick={() => setShowForm(true)} className="cursor-pointer">
            <Plus className="mr-2 h-4 w-4" />
            生成密钥
          </Button>
        </div>

        {/* 密钥列表 */}
        <div className="grid gap-4">
          {keys && keys.length > 0 ? (
            keys.map((key) => (
              <Card key={key.id} className="transition-shadow hover:shadow-md">
                <CardContent className="p-6">
                  <div className="flex items-center justify-between">
                    <div className="flex-1">
                      <div className="flex items-center space-x-3">
                        <h3 className="font-heading text-lg font-semibold text-slate-900">
                          {key.name}
                        </h3>
                        {key.enabled ? (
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
                      </div>
                      <div className="mt-3 rounded-lg bg-slate-50 p-3">
                        <code className="text-sm text-slate-700">
                          lgw_....................{' '}
                          <span className="text-primary-600">{key.keyPrefix}</span>
                        </code>
                      </div>
                      <div className="mt-3 grid grid-cols-2 gap-4 text-sm text-slate-600 sm:grid-cols-3">
                        <div>
                          <span className="font-medium">速率限制:</span>{' '}
                          {key.rateLimitRpm} RPM
                        </div>
                        <div>
                          <span className="font-medium">每日限制:</span>{' '}
                          {key.rateLimitRpd.toLocaleString()} RPD
                        </div>
                        <div>
                          <span className="font-medium">创建时间:</span>{' '}
                          {new Date(key.createdAt).toLocaleDateString()}
                        </div>
                      </div>
                    </div>
                    <div className="flex items-center space-x-2">
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleReveal(key.id)}
                        className="cursor-pointer"
                        title="查看完整密钥"
                        disabled={key.isLegacy}
                      >
                        <Eye className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleEdit(key)}
                        className="cursor-pointer"
                        title="编辑"
                      >
                        <Edit3 className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleToggle(key.id, key.enabled)}
                        className="cursor-pointer"
                        title={key.enabled ? '禁用' : '启用'}
                      >
                        <Power className="h-4 w-4" />
                      </Button>
                      <Button
                        variant="outline"
                        size="icon"
                        onClick={() => handleDelete(key.id)}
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
                  <p className="text-slate-600">还没有生成任何API密钥</p>
                  <p className="mt-2 text-sm text-slate-500">
                    点击"生成密钥"按钮创建您的第一个密钥
                  </p>
                </div>
              </CardContent>
            </Card>
          )}
        </div>

        {/* 生成密钥表单 */}
        {showForm && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
            <Card className="w-full max-w-md">
              <CardHeader>
                <CardTitle>生成新API密钥</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-slate-700">
                    密钥名称
                  </label>
                  <Input
                    placeholder="例如: 生产环境"
                    value={newKeyName}
                    onChange={(e) => setNewKeyName(e.target.value)}
                    className="mt-1"
                  />
                </div>
                <div className="rounded-lg bg-blue-50 border border-blue-200 p-3 text-sm text-blue-800">
                  ℹ️ 密钥已生成并自动复制到剪贴板
                </div>
                <div className="flex justify-end space-x-2 pt-4">
                  <Button
                    variant="outline"
                    onClick={() => {
                      setShowForm(false)
                      setNewKeyName('')
                    }}
                    className="cursor-pointer"
                  >
                    取消
                  </Button>
                  <Button
                    onClick={handleCreate}
                    disabled={!newKeyName.trim() || createKeyMutation.isPending}
                    className="cursor-pointer"
                  >
                    {createKeyMutation.isPending ? (
                      <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    ) : null}
                    生成
                  </Button>
                </div>
              </CardContent>
            </Card>
          </div>
        )}

        {/* 复制成功提示 */}
        {copiedKey && (
          <div className="fixed bottom-4 right-4 z-50 bg-green-600 text-white px-6 py-3 rounded-lg shadow-lg">
            <div className="flex items-center space-x-2">
              <CheckCircle className="h-5 w-5" />
              <span>密钥已复制到剪贴板</span>
            </div>
          </div>
        )}

        {/* 查看密钥弹窗 */}
        {revealedKey && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
            <Card className="w-full max-w-lg">
              <CardHeader>
                <CardTitle>完整API密钥</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="rounded-lg bg-slate-50 border border-slate-200 p-4">
                  <p className="text-sm text-slate-600 mb-2">您的完整API密钥：</p>
                  <div className="flex items-center space-x-2">
                    <code className="flex-1 break-all rounded bg-white border border-slate-300 px-3 py-2 text-sm">
                      {revealedKey.fullKey}
                    </code>
                    <Button
                      variant="outline"
                      size="icon"
                      onClick={() => {
                        navigator.clipboard.writeText(revealedKey.fullKey)
                        setCopiedKey(revealedKey.fullKey)
                        setTimeout(() => setCopiedKey(null), 2000)
                      }}
                      className="cursor-pointer flex-shrink-0"
                    >
                      {copiedKey === revealedKey.fullKey ? (
                        <CheckCircle className="h-4 w-4 text-green-600" />
                      ) : (
                        <Copy className="h-4 w-4" />
                      )}
                    </Button>
                  </div>
                </div>
                <div className="flex justify-end pt-4">
                  <Button
                    onClick={() => setRevealedKey(null)}
                    className="cursor-pointer"
                  >
                    关闭
                  </Button>
                </div>
              </CardContent>
            </Card>
          </div>
        )}

        {/* 编辑密钥表单 */}
        {showEditForm && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
            <Card className="w-full max-w-md">
              <CardHeader>
                <CardTitle>编辑API密钥</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-slate-700">
                    密钥名称
                  </label>
                  <Input
                    value={editKeyName}
                    onChange={(e) => setEditKeyName(e.target.value)}
                    className="mt-1"
                  />
                </div>
                <div className="grid grid-cols-2 gap-4">
                  <div>
                    <label className="block text-sm font-medium text-slate-700">
                      RPM限制
                    </label>
                    <Input
                      type="number"
                      value={editKeyRpm}
                      onChange={(e) => setEditKeyRpm(parseInt(e.target.value) || 1000)}
                      className="mt-1"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-slate-700">
                      RPD限制
                    </label>
                    <Input
                      type="number"
                      value={editKeyRpd}
                      onChange={(e) => setEditKeyRpd(parseInt(e.target.value) || 10000)}
                      className="mt-1"
                    />
                  </div>
                </div>
                <div className="flex items-center space-x-2">
                  <input
                    type="checkbox"
                    id="edit-enabled"
                    checked={editKeyEnabled}
                    onChange={(e) => setEditKeyEnabled(e.target.checked)}
                    className="rounded border-gray-300"
                  />
                  <label htmlFor="edit-enabled" className="text-sm text-slate-700">
                    启用此密钥
                  </label>
                </div>
                <div className="flex justify-end space-x-2 pt-4">
                  <Button
                    variant="outline"
                    onClick={() => {
                      setShowEditForm(false)
                      setEditingKeyId(null)
                    }}
                    className="cursor-pointer"
                  >
                    取消
                  </Button>
                  <Button
                    onClick={handleUpdate}
                    disabled={!editKeyName.trim() || updateKeyMutation.isPending}
                    className="cursor-pointer"
                  >
                    {updateKeyMutation.isPending ? (
                      <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    ) : null}
                    保存
                  </Button>
                </div>
              </CardContent>
            </Card>
          </div>
        )}
      </div>
    </Layout>
  )
}

export default Keys
