import React, { useState } from 'react'
import { Card, CardContent } from '../components/ui/Card'
import { Input } from '../components/ui/Input'
import { Button } from '../components/ui/Button'
import { useLogs, useLogDetail } from '../hooks/useLogs'
import { Search, CheckCircle, XCircle, Loader2, ChevronLeft, ChevronRight, MoreVertical, Eye, Copy } from 'lucide-react'
import { formatRelativeTime, formatLatency } from '../utils/format'
import { cn } from '../utils/cn'
import type { LogFilters, RequestLog, RequestLogDetail } from '../types'
import { getLogDetail } from '../services/logService'

const Logs: React.FC = () => {
  const [filters, setFilters] = useState<LogFilters>({
    page: 0,
    size: 50,
  })
  const [selectedLog, setSelectedLog] = useState<RequestLogDetail | null>(null)
  const [showDetail, setShowDetail] = useState(false)
  const [copied, setCopied] = useState<string | null>(null)

  const { data: logsData, isLoading } = useLogs(filters)

  const logs = logsData?.content || []
  const pageInfo = logsData?.pageable

  const getStatusIcon = (statusCode: number) => {
    if (statusCode >= 200 && statusCode < 300) {
      return <CheckCircle className="h-4 w-4 text-green-600" />
    }
    return <XCircle className="h-4 w-4 text-red-600" />
  }

  const getStatusClass = (statusCode: number) => {
    if (statusCode >= 200 && statusCode < 300) return 'text-green-700'
    if (statusCode >= 400 && statusCode < 500) return 'text-orange-700'
    return 'text-red-700'
  }

  const getLatencyClass = (latencyMs: number) => {
    if (latencyMs < 500) return 'text-green-600'
    if (latencyMs < 2000) return 'text-orange-600'
    return 'text-red-600'
  }

  const handleFilterChange = (key: keyof LogFilters, value: any) => {
    setFilters(prev => ({
      ...prev,
      [key]: value,
      page: 0, // 重置到第一页
    }))
  }

  const handlePageChange = (newPage: number) => {
    setFilters(prev => ({
      ...prev,
      page: newPage,
    }))
  }

  const handleViewDetail = async (log: RequestLog) => {
    try {
      const detail = await getLogDetail(log.id)
      setSelectedLog(detail)
      setShowDetail(true)
    } catch (error) {
      console.error('Failed to fetch log detail:', error)
    }
  }

  const formatDate = (dateString: string) => {
    try {
      const date = new Date(dateString)
      return date.toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
      })
    } catch (e) {
      return dateString
    }
  }

  const handleCopy = async (text: string, label: string) => {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(label)
      setTimeout(() => setCopied(null), 2000)
    } catch (err) {
      console.error('复制失败:', err)
    }
  }

  if (isLoading && !logsData) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-6 w-6 animate-spin text-slate-600" />
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* 页面标题 */}
      <div>
        <h1 className="font-heading text-3xl font-bold text-slate-900">请求日志</h1>
        <p className="mt-2 text-slate-600">查看和分析API请求日志</p>
      </div>

      {/* 筛选器 */}
      <Card>
        <CardContent className="p-4">
          <div className="flex flex-wrap gap-4 items-end">
            {/* 时间范围 - 开始 */}
            <div className="flex-1 min-w-[200px]">
              <label className="block text-sm font-medium text-slate-700 mb-1">开始时间</label>
              <Input
                type="datetime-local"
                value={filters.startTime || ''}
                onChange={(e) => handleFilterChange('startTime', e.target.value || undefined)}
                className="w-full"
              />
            </div>
            
            {/* 时间范围 - 结束 */}
            <div className="flex-1 min-w-[200px]">
              <label className="block text-sm font-medium text-slate-700 mb-1">结束时间</label>
              <Input
                type="datetime-local"
                value={filters.endTime || ''}
                onChange={(e) => handleFilterChange('endTime', e.target.value || undefined)}
                className="w-full"
              />
            </div>

            {/* 状态码筛选 */}
            <div className="flex-1 min-w-[150px]">
              <label className="block text-sm font-medium text-slate-700 mb-1">状态码</label>
              <select
                value={filters.statusCode || 'all'}
                onChange={(e) => handleFilterChange('statusCode', e.target.value === 'all' ? undefined : parseInt(e.target.value))}
                className="w-full px-3 py-2 border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
              >
                <option value="all">全部</option>
                <option value="200">200 (成功)</option>
                <option value="400">400 (客户端错误)</option>
                <option value="401">401 (未授权)</option>
                <option value="429">429 (速率限制)</option>
                <option value="500">500 (服务器错误)</option>
              </select>
            </div>

            {/* 协议类型筛选 */}
            <div className="flex-1 min-w-[150px]">
              <label className="block text-sm font-medium text-slate-700 mb-1">协议类型</label>
              <select
                value={filters.protocolType || 'all'}
                onChange={(e) => handleFilterChange('protocolType', e.target.value === 'all' ? undefined : e.target.value)}
                className="w-full px-3 py-2 border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
              >
                <option value="all">全部</option>
                <option value="openai">OpenAI</option>
                <option value="anthropic">Anthropic</option>
              </select>
            </div>

            {/* 重置按钮 */}
            <Button
              onClick={() => setFilters({ page: 0, size: 50 })}
              variant="secondary"
            >
              重置筛选
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* 统计信息 */}
      {pageInfo && (
        <div className="flex items-center justify-between text-sm text-slate-600">
          <span>共找到 {pageInfo.totalElements} 条日志</span>
        </div>
      )}

      {/* 日志表格 */}
      <Card>
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 border-b border-slate-200">
              <tr>
                <th className="px-4 py-3 font-medium text-slate-700">时间</th>
                <th className="px-4 py-3 font-medium text-slate-700">API密钥</th>
                <th className="px-4 py-3 font-medium text-slate-700">渠道</th>
                <th className="px-4 py-3 font-medium text-slate-700">协议</th>
                <th className="px-4 py-3 font-medium text-slate-700">类型</th>
                <th className="px-4 py-3 font-medium text-slate-700">状态</th>
                <th className="px-4 py-3 font-medium text-slate-700">延迟</th>
                <th className="px-4 py-3 font-medium text-slate-700">Tokens</th>
                <th className="px-4 py-3 font-medium text-slate-700">操作</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {logs.length > 0 ? (
                logs.map((log) => (
                  <tr key={log.id} className="hover:bg-slate-50/50">
                    <td className="px-4 py-3 text-slate-600 whitespace-nowrap">
                      {formatDate(log.createdAt)}
                    </td>
                    <td className="px-4 py-3 text-slate-900">
                      <div className="flex flex-col">
                        <span className="font-medium">{log.apiKeyName || `ID: ${log.apiKeyId}`}</span>
                        <span className="text-xs text-slate-500">ID: {log.apiKeyId}</span>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      <div className="flex flex-col">
                        <span>{log.channelName || `ID: ${log.channelId}`}</span>
                        <span className="text-xs text-slate-500">ID: {log.channelId}</span>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      <span className={cn(
                        "px-2 py-1 rounded text-xs font-medium",
                        log.protocolType === 'openai' ? "bg-green-100 text-green-800" : "bg-purple-100 text-purple-800"
                      )}>
                        {log.protocolType.toUpperCase()}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      {log.isStreaming ? (
                        <span className="px-2 py-1 rounded text-xs font-medium bg-blue-100 text-blue-800">
                          流式
                        </span>
                      ) : (
                        <span className="px-2 py-1 rounded text-xs font-medium bg-slate-100 text-slate-800">
                          非流式
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center space-x-2">
                        {getStatusIcon(log.statusCode)}
                        <span className={cn('font-medium', getStatusClass(log.statusCode))}>
                          {log.statusCode}
                        </span>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      <span className={getLatencyClass(log.latencyMs)}>
                        {formatLatency(log.latencyMs)}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {log.tokenCount !== null && log.tokenCount !== undefined ? log.tokenCount : '-'}
                    </td>
                    <td className="px-4 py-3">
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => handleViewDetail(log)}
                      >
                        <Eye className="h-4 w-4" />
                      </Button>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan={9} className="px-4 py-12 text-center text-slate-600">
                    <p>暂无日志记录</p>
                    <p className="mt-1 text-sm text-slate-500">
                      {Object.values(filters).filter(v => v !== undefined && v !== 0 && v !== 'all').length > 0
                        ? '尝试调整筛选条件'
                        : '发送API请求后将在此显示日志'}
                    </p>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>

      {/* 分页 */}
      {pageInfo && pageInfo.totalPages > 1 && (
        <Card>
          <CardContent className="p-4">
            <div className="flex items-center justify-between">
              <div className="text-sm text-slate-600">
                第 {pageInfo.pageNumber + 1} 页，共 {pageInfo.totalPages} 页
              </div>
              <div className="flex items-center space-x-2">
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => handlePageChange(pageInfo.pageNumber - 1)}
                  disabled={pageInfo.pageNumber === 0}
                >
                  <ChevronLeft className="h-4 w-4" />
                  上一页
                </Button>
                
                <span className="px-3 text-sm text-slate-600">
                  {pageInfo.pageNumber + 1} / {pageInfo.totalPages}
                </span>
                
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => handlePageChange(pageInfo.pageNumber + 1)}
                  disabled={pageInfo.pageNumber === pageInfo.totalPages - 1}
                >
                  下一页
                  <ChevronRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          </CardContent>
        </Card>
      )}

      {/* 日志详情弹窗 */}
      {showDetail && selectedLog && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg shadow-xl max-w-4xl w-full max-h-[90vh] overflow-hidden flex flex-col">
            <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">日志详情 - ID: {selectedLog.id}</h2>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  setShowDetail(false)
                  setSelectedLog(null)
                }}
              >
                关闭
              </Button>
            </div>
            
            <div className="flex-1 overflow-y-auto p-6 space-y-6">
              {/* 基本信息 */}
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">创建时间</label>
                  <div className="text-slate-900">{formatDate(selectedLog.createdAt)}</div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">API密钥</label>
                  <div className="text-slate-900">{selectedLog.apiKeyName || `ID: ${selectedLog.apiKeyId}`}</div>
                  <div className="text-xs text-slate-500">ID: {selectedLog.apiKeyId}</div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">渠道</label>
                  <div className="text-slate-900">{selectedLog.channelName || `ID: ${selectedLog.channelId}`}</div>
                  <div className="text-xs text-slate-500">ID: {selectedLog.channelId}</div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">协议类型</label>
                  <div className="text-slate-900">{selectedLog.protocolType.toUpperCase()}</div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">HTTP状态码</label>
                  <div className={cn('font-medium', getStatusClass(selectedLog.statusCode))}>
                    {selectedLog.statusCode}
                  </div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">延迟</label>
                  <div className={getLatencyClass(selectedLog.latencyMs)}>
                    {formatLatency(selectedLog.latencyMs)}
                  </div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">Token数量</label>
                  <div className="text-slate-900">{selectedLog.tokenCount || '-'}</div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-1">请求类型</label>
                  <div>
                    {selectedLog.isStreaming ? (
                      <span className="px-2 py-1 rounded text-xs font-medium bg-blue-100 text-blue-800">流式</span>
                    ) : (
                      <span className="px-2 py-1 rounded text-xs font-medium bg-slate-100 text-slate-800">非流式</span>
                    )}
                  </div>
                </div>
              </div>

              {/* 错误信息 */}
              {selectedLog.errorMessage && (
                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-2">错误信息</label>
                  <div className="p-3 bg-red-50 border border-red-200 rounded-md text-red-800">
                    {selectedLog.errorMessage}
                  </div>
                </div>
              )}

              {/* 请求体 */}
              <div>
                <div className="flex items-center justify-between mb-2">
                  <label className="block text-sm font-medium text-slate-700">
                    请求体 (JSON)
                  </label>
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={() => handleCopy(selectedLog.requestBody, '请求体')}
                    className="text-xs"
                  >
                    <Copy className="h-3 w-3 mr-1" />
                    {copied === '请求体' ? '已复制' : '复制'}
                  </Button>
                </div>
                <pre className="p-4 bg-slate-50 border border-slate-200 rounded-md overflow-x-auto text-xs text-slate-800">
                  {selectedLog.requestBody}
                </pre>
              </div>

              {/* 响应体 */}
              {selectedLog.responseBody && (
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <label className="block text-sm font-medium text-slate-700">
                      响应体 (JSON)
                    </label>
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => handleCopy(selectedLog.responseBody!, '响应体')}
                      className="text-xs"
                    >
                      <Copy className="h-3 w-3 mr-1" />
                      {copied === '响应体' ? '已复制' : '复制'}
                    </Button>
                  </div>
                  <pre className="p-4 bg-slate-50 border border-slate-200 rounded-md overflow-x-auto text-xs text-slate-800">
                    {selectedLog.responseBody}
                  </pre>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default Logs