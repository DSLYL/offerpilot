import { Statistic, Tag, Typography, Space } from 'antd'
import { BellOutlined, CheckCircleOutlined } from '@ant-design/icons'
import type { DashboardStats } from '../types/domain'

const { Text } = Typography

export function StatsBar({ stats }: { stats: DashboardStats | null }) {
  return (
    <section className="stats">
      <Statistic title="投递总数" value={stats?.totalApplications ?? 0} />
      <Statistic title="进入面试" value={stats?.interviewCount ?? 0} />
      <Statistic title="Offer" value={stats?.offerCount ?? 0} prefix={<CheckCircleOutlined />} />
      <div className="deadline">
        <Text strong>近期截止</Text>
        <Space size={[6, 6]} wrap>
          {(stats?.upcomingDeadlines ?? []).slice(0, 4).map((item) => (
            <Tag key={item.id}>{item.company} {item.deadline}</Tag>
          ))}
        </Space>
      </div>
    </section>
  )
}

export function FunnelPanel({ stats }: { stats: DashboardStats | null }) {
  const funnel = stats?.funnel
  if (!funnel) return null

  const stages = [
    { key: 'total', label: '投递', value: funnel.total },
    { key: 'applied', label: '已投递', value: funnel.applied },
    { key: 'writtenTest', label: '笔试', value: funnel.writtenTest },
    { key: 'firstInterview', label: '一面', value: funnel.firstInterview },
    { key: 'secondInterview', label: '二面', value: funnel.secondInterview },
    { key: 'hrInterview', label: 'HR面', value: funnel.hrInterview },
    { key: 'offer', label: 'Offer', value: funnel.offer },
  ]

  return (
    <section className="funnel-panel">
      <Text strong>转化漏斗</Text>
      <div className="funnel-bar-list">
        {stages.map((stage) => {
          const pct = funnel.total > 0 ? Math.round((stage.value / funnel.total) * 100) : 0
          return (
            <div key={stage.key} className="funnel-row">
              <span className="funnel-label">{stage.label}</span>
              <div className="funnel-bar-track">
                <div className="funnel-bar-fill" style={{ width: `${Math.max(pct, 2)}%` }} />
              </div>
              <span className="funnel-count">{stage.value}</span>
            </div>
          )
        })}
      </div>
    </section>
  )
}

export function TodayTasksPanel({ stats }: { stats: DashboardStats | null }) {
  const tasks = stats?.todayTasks ?? []
  return (
    <section className="today-panel">
      <Text strong>
        <BellOutlined /> 今日待办
      </Text>
      {tasks.length > 0 ? (
        <ul className="today-list">
          {tasks.map((task, i) => (
            <li key={`${task.applicationId}-${i}`}>
              <Tag color="red">DDL</Tag>
              <span>{task.company}｜{task.title}</span>
              <Text type="secondary">{task.label}</Text>
            </li>
          ))}
        </ul>
      ) : (
        <Text type="secondary">暂无紧急待办，继续保持！</Text>
      )}
    </section>
  )
}
