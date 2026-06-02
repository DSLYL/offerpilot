import { useMemo, useState } from 'react'
import {
  Collapse,
  Empty,
  Input,
  Select,
  Spin,
  Typography,
} from 'antd'
import { SearchOutlined } from '@ant-design/icons'
import {
  DndContext,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
} from '@dnd-kit/core'
import type { DragEndEvent } from '@dnd-kit/core'
import type { ApplicationStatus, DashboardStats, JobApplication } from '../types/domain'
import { StatsBar, FunnelPanel, TodayTasksPanel } from '../components/InsightPanels'
import { BoardColumn } from '../components/BoardColumn'
import { columns } from '../constants/application'

const { Text } = Typography

interface Props {
  applications: JobApplication[]
  stats: DashboardStats | null
  loading: boolean
  filterText: string
  filterStatus: ApplicationStatus | 'ALL'
  onFilterTextChange: (v: string) => void
  onFilterStatusChange: (v: ApplicationStatus | 'ALL') => void
  onOpenDetail: (id: number) => void
  onDragEnd: (event: DragEndEvent) => void
}

export function DashboardPage({
  applications,
  stats,
  loading,
  filterText,
  filterStatus,
  onFilterTextChange,
  onFilterStatusChange,
  onOpenDetail,
  onDragEnd,
}: Props) {
  const [overviewOpen, setOverviewOpen] = useState(false)

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
    useSensor(KeyboardSensor),
  )

  const grouped = useMemo(() => {
    const result = new Map<string, JobApplication[]>()
    columns.forEach((col) => result.set(col.key, []))
    applications
      .filter((item) => {
        if (filterStatus !== 'ALL' && item.status !== filterStatus) return false
        if (filterText) {
          const q = filterText.toLowerCase()
          return (
            item.company.toLowerCase().includes(q) ||
            item.title.toLowerCase().includes(q) ||
            (item.city ?? '').toLowerCase().includes(q)
          )
        }
        return true
      })
      .forEach((item) => {
        const col = columns.find((c) => c.statuses.includes(item.status))
        if (col) result.get(col.key)?.push(item)
      })
    return result
  }, [applications, filterText, filterStatus])

  const allStatuses = columns.flatMap((c) => c.statuses)
  const labelMap: Record<string, string> = {
    SAVED: '收藏中', PREPARING: '准备中', APPLIED: '已投递',
    WRITTEN_TEST: '笔试中', FIRST_INTERVIEW: '一面',
    SECOND_INTERVIEW: '二面', HR_INTERVIEW: 'HR面',
    OFFER: 'Offer', REJECTED: '已拒绝', WITHDRAWN: '已放弃',
  }

  return (
    <>
      {/* Overview — collapsed by default */}
      <Collapse
        className="overview-collapse"
        activeKey={overviewOpen ? ['overview'] : []}
        onChange={(keys) => setOverviewOpen(keys.includes('overview'))}
        items={[
          {
            key: 'overview',
            label: (
              <span className="overview-summary">
                <Text strong>概览</Text>
                <Text type="secondary">
                  {stats?.totalApplications ?? 0} 个岗位
                  {' · '}{stats?.interviewCount ?? 0} 面试中
                  {' · '}{stats?.offerCount ?? 0} Offer
                </Text>
                <Text type="secondary">展开 ▸</Text>
              </span>
            ),
            children: (
              <>
                <StatsBar stats={stats} />
                <div className="insight-row">
                  <FunnelPanel stats={stats} />
                  <TodayTasksPanel stats={stats} />
                </div>
              </>
            ),
          },
        ]}
        size="small"
      />

      {/* Filter bar */}
      <div className="filter-bar">
        <Input
          prefix={<SearchOutlined />}
          placeholder="搜索公司、岗位、城市..."
          value={filterText}
          onChange={(e) => onFilterTextChange(e.target.value)}
          allowClear
          style={{ width: 280 }}
        />
        <Select
          value={filterStatus}
          onChange={(value) => onFilterStatusChange(value)}
          style={{ width: 140 }}
          options={[
            { value: 'ALL', label: '全部状态' },
            ...allStatuses.map((s) => ({ value: s, label: labelMap[s] })),
          ]}
        />
        {filterText || filterStatus !== 'ALL' ? (
          <Text type="secondary">
            筛选结果：{columns.reduce((sum, c) => sum + (grouped.get(c.key)?.length ?? 0), 0)} 个岗位
          </Text>
        ) : null}
      </div>

      {/* Kanban board or empty state */}
      <Spin spinning={loading}>
        {applications.length === 0 ? (
          <Empty
            className="board-empty"
            description={
              <div>
                <Text strong>还没有投递记录</Text>
                <br />
                <Text type="secondary">点击右上角「新增岗位」开始追踪你的校招投递</Text>
              </div>
            }
          />
        ) : (
          <DndContext sensors={sensors} onDragEnd={onDragEnd}>
            <div className="board">
              {columns.map((col) => (
                <BoardColumn
                  key={col.key}
                  column={col}
                  items={grouped.get(col.key) ?? []}
                  onOpen={onOpenDetail}
                />
              ))}
            </div>
          </DndContext>
        )}
      </Spin>
    </>
  )
}
