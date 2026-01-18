import React, { useState } from 'react'
import Layout from '../components/layout/Layout'
import { Card, CardContent } from '../components/ui/Card'
import { Input } from '../components/ui/Input'
import { useLogs } from '../hooks/useLogs'
import { Search, CheckCircle, XCircle, Loader2 } from 'lucide-react'
import { formatRelativeTime, formatLatency } from '../utils/format'
import { cn } from '../utils/cn'

const Logs: React.FC = () => {
  const [filters, setFilters] = useState({
    model: '',
    channel: '',
  })
  
  const { data: logs, isLoading } = useLogs(filters)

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
        <div>
          <h1 className="font-heading text-3xl font-bold text-slate-900">请求日志</h1>
          <p className="mt-2 text-slate-600">查看和分析API请求日志</p>
        </div>

        {/* 筛选器 */}
        <Card>
          <CardContent className="p-4">
            <div className="flex flex-wrap gap-4">
              <div className="flex-1 min-w-[200px]">
                <div className="relative">
                  <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <Input
                    placeholder="搜索模型..."
                    value={filters.model}
                    onChange={(e) => setFilters({ ...filters, model: e.target.value })}
                    className="pl-10"
                  />
                </div>
              </div>
              <div className="flex-1 min-w-[200px]">
                <div className="relative">
                  <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <Input
                    placeholder="搜索渠道..."
                    value={filters.channel}
                    onChange={(e) => setFilters({ ...filters, channel: e.target.value })}
                    className="pl-10"
                  />
                </div>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* 日志表格 */}
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3 font-medium text-slate-700">时间</th>
                  <th className="px-4 py-3 font-medium text-slate-700">模型</th>
                  <th className="px-4 py-3 font-medium text-slate-700">渠道</th>
                  <th className="px-4 py-3 font-medium text-slate-700">提供商</th>
                  <th className="px-4 py-3 font-medium text-slate-700">状态</th>
                  <th className="px-4 py-3 font-medium text-slate-700">延迟</th>
                  <th className="px-4 py-3 font-medium text-slate-700">Tokens</th>
                  <th className="px-4 py-3 font-medium text-slate-700">成本</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {logs && logs.length > 0 ? (
                  logs.map((log) => (
                    <tr key={log.id} className="hover:bg-slate-50/50">
                      <td className="px-4 py-3 text-slate-600 whitespace-nowrap">
                        {formatRelativeTime(log.timestamp)}
                      </td>
                      <td className="px-4 py-3 font-medium text-slate-900">
                        {log.model}
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {log.channel}
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {log.provider}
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
                        {formatLatency(log.latency)}
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        <div className="flex flex-col">
                          <span>P: {log.promptTokens}</span>
                          <span>C: {log.completionTokens}</span>
                          <span className="font-medium">T: {log.totalTokens}</span>
                        </div>
                      </td>
                      <td className="px-4 py-3 font-medium text-slate-900">
                        ${log.estimatedCost.toFixed(4)}
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={8} className="px-4 py-12 text-center text-slate-600">
                      <p>暂无日志记录</p>
                      <p className="mt-1 text-sm text-slate-500">
                        发送API请求后将在此显示日志
                      </p>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </Card>
      </div>
    </Layout>
  )
}

export default Logs
