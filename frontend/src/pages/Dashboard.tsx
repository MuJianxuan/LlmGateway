import React from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { useStatistics } from '../hooks/useStatistics'
import { useHealth } from '../hooks/useHealth'
import { formatNumber, formatPercent, formatLatency, formatCurrency } from '../utils/format'
import { Activity, CheckCircle, Clock, DollarSign, TrendingUp, TrendingDown, XCircle, HelpCircle } from 'lucide-react'

const Dashboard: React.FC = () => {
  const { data: stats, isLoading, error } = useStatistics()
  const { healthState, lastCheckTime } = useHealth(30000)

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="text-slate-600">加载中...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="text-red-600">加载失败，请检查API连接</div>
      </div>
    )
  }

  // 健康状态指示器组件
  const HealthIndicator = () => {
    const config = {
      healthy: { icon: CheckCircle, color: 'text-green-600', bg: 'bg-green-50', text: '系统正常' },
      unhealthy: { icon: XCircle, color: 'text-red-600', bg: 'bg-red-50', text: '系统异常' },
      checking: { icon: HelpCircle, color: 'text-yellow-600', bg: 'bg-yellow-50', text: '检测中...' },
    }

    const { icon: Icon, color, bg, text } = config[healthState]
    const timeStr = lastCheckTime?.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' }) || '--:--:--'

    return (
      <div className={`flex items-center gap-2 px-3 py-1.5 rounded-lg ${bg}`} title={`最后检测: ${timeStr}`}>
        <Icon className={`h-4 w-4 ${color}`} />
        <span className={`text-sm font-medium ${color}`}>{text}</span>
      </div>
    )
  }

  const metrics = [
    {
      title: '今日请求数',
      value: formatNumber(stats?.totalRequests || 0),
      change: stats?.requestsChange || 0,
      icon: Activity,
      color: 'text-blue-600',
      bgColor: 'bg-blue-50',
    },
    {
      title: '成功率',
      value: formatPercent(stats?.successRate || 0),
      change: null,
      icon: CheckCircle,
      color: 'text-green-600',
      bgColor: 'bg-green-50',
    },
    {
      title: 'P99 延迟',
      value: formatLatency(stats?.p99Latency || 0),
      change: null,
      icon: Clock,
      color: 'text-orange-600',
      bgColor: 'bg-orange-50',
    },
    {
      title: '今日成本',
      value: formatCurrency(stats?.estimatedCost || 0),
      change: stats?.costChange || 0,
      icon: DollarSign,
      color: 'text-purple-600',
      bgColor: 'bg-purple-50',
    },
  ]

  return (
    <div className="space-y-6">
        {/* 页面标题 */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="font-heading text-3xl font-bold text-slate-900">仪表盘</h1>
            <p className="mt-2 text-slate-600">查看系统运行状态和关键指标</p>
          </div>
          <HealthIndicator />
        </div>

        {/* 指标卡片 */}
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {metrics.map((metric) => {
            const Icon = metric.icon
            const isPositive = metric.change && metric.change > 0

            return (
              <Card key={metric.title} className="transition-shadow hover:shadow-lg">
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium text-slate-600">
                    {metric.title}
                  </CardTitle>
                  <div className={`rounded-lg p-2 ${metric.bgColor}`}>
                    <Icon className={`h-5 w-5 ${metric.color}`} />
                  </div>
                </CardHeader>
                <CardContent>
                  <div className="font-heading text-2xl font-bold text-slate-900">
                    {metric.value}
                  </div>
                  {metric.change !== null && (
                    <div className="mt-2 flex items-center text-xs">
                      {isPositive ? (
                        <TrendingUp className="mr-1 h-3 w-3 text-green-600" />
                      ) : (
                        <TrendingDown className="mr-1 h-3 w-3 text-red-600" />
                      )}
                      <span className={isPositive ? 'text-green-600' : 'text-red-600'}>
                        {isPositive ? '+' : ''}
                        {formatPercent(Math.abs(metric.change))}
                      </span>
                      <span className="ml-1 text-slate-600">vs 昨日</span>
                    </div>
                  )}
                </CardContent>
              </Card>
            )
          })}
        </div>

        {/* 系统提示 */}
        <Card>
          <CardHeader>
            <CardTitle>欢迎使用 LLM Gateway</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-slate-600">
              LLM Gateway 是一个多供应商大语言模型统一接入平台。您可以：
            </p>
            <ul className="mt-4 space-y-2 text-slate-600">
              <li className="flex items-start">
                <span className="mr-2 text-primary-600">✓</span>
                <span>统一接入 OpenAI 和 Anthropic 模型</span>
              </li>
              <li className="flex items-start">
                <span className="mr-2 text-primary-600">✓</span>
                <span>基于权重策略智能调度请求</span>
              </li>
              <li className="flex items-start">
                <span className="mr-2 text-primary-600">✓</span>
                <span>实时监控请求日志和成本</span>
              </li>
              <li className="flex items-start">
                <span className="mr-2 text-primary-600">✓</span>
                <span>渠道健康检查和自动故障转移</span>
              </li>
            </ul>
            <div className="mt-6 rounded-lg bg-blue-50 p-4">
              <p className="text-sm font-medium text-blue-900">
                📚 接入文档：请查看 <code className="mx-1 rounded bg-blue-100 px-1.5 py-0.5">.docs/INTEGRATION_GUIDE.md</code> 了解如何接入 OpenAI 和 Anthropic 接口
              </p>
            </div>
          </CardContent>
        </Card>
      </div>
  )
}

export default Dashboard
