import React from 'react'
import Layout from '../components/layout/Layout'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/Card'
import { useStatistics } from '../hooks/useStatistics'
import { formatNumber, formatPercent, formatLatency, formatCurrency } from '../utils/format'
import { Activity, CheckCircle, Clock, DollarSign, TrendingUp, TrendingDown } from 'lucide-react'

const Dashboard: React.FC = () => {
  const { data: stats, isLoading, error } = useStatistics()

  if (isLoading) {
    return (
      <Layout>
        <div className="flex items-center justify-center h-64">
          <div className="text-slate-600">加载中...</div>
        </div>
      </Layout>
    )
  }

  if (error) {
    return (
      <Layout>
        <div className="flex items-center justify-center h-64">
          <div className="text-red-600">加载失败，请检查API连接</div>
        </div>
      </Layout>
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
    <Layout>
      <div className="space-y-6">
        {/* 页面标题 */}
        <div>
          <h1 className="font-heading text-3xl font-bold text-slate-900">仪表盘</h1>
          <p className="mt-2 text-slate-600">查看系统运行状态和关键指标</p>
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

        {/* 快速操作 */}
        <Card>
          <CardHeader>
            <CardTitle>快速操作</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="rounded-lg border border-slate-200 bg-white/50 p-4">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-medium text-slate-900">创建新渠道</h3>
                  <p className="mt-1 text-sm text-slate-600">
                    添加新的模型渠道并配置权重
                  </p>
                </div>
                <a
                  href="/channels"
                  className="rounded-md bg-primary-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-primary-700"
                >
                  创建
                </a>
              </div>
            </div>
            <div className="rounded-lg border border-slate-200 bg-white/50 p-4">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-medium text-slate-900">生成API密钥</h3>
                  <p className="mt-1 text-sm text-slate-600">
                    为您的应用创建访问密钥
                  </p>
                </div>
                <a
                  href="/keys"
                  className="rounded-md bg-secondary-500 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-secondary-600"
                >
                  生成
                </a>
              </div>
            </div>
          </CardContent>
        </Card>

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
          </CardContent>
        </Card>
      </div>
    </Layout>
  )
}

export default Dashboard
