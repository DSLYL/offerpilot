import { useCallback, useEffect, useState } from 'react'
import {
  App as AntApp,
  Badge,
  Button,
  Drawer,
  Layout,
  Typography,
} from 'antd'
import {
  BellOutlined,
  PlusOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons'
import { type DragEndEvent } from '@dnd-kit/core'
import type {
  ApplicationDetail,
  ApplicationStatus,
  DashboardStats,
  InboxConfig,
  JobApplication,
  SignalStats,
} from './types/domain'
import { api } from './api/client'
import { columns } from './constants/application'
import { AppDetailDrawer } from './components/AppDetailDrawer'
import { SignalDrawer } from './components/SignalDrawer'
import { CreateAppModal, SignalModal, InboxConfigModal } from './components/Modals'
import { DashboardPage } from './pages/DashboardPage'
import './App.css'

const { Header, Content } = Layout
const { Title } = Typography

function App() {
  const { message } = AntApp.useApp()

  // Data
  const [applications, setApplications] = useState<JobApplication[]>([])
  const [stats, setStats] = useState<DashboardStats | null>(null)
  const [signalStats, setSignalStats] = useState<SignalStats | null>(null)
  const [inboxConfig, setInboxConfig] = useState<InboxConfig | null>(null)
  const [loading, setLoading] = useState(true)

  // Detail drawer
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [detail, setDetail] = useState<ApplicationDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)

  // Filters
  const [filterText, setFilterText] = useState('')
  const [filterStatus, setFilterStatus] = useState<ApplicationStatus | 'ALL'>('ALL')

  // Modals & drawers
  const [creating, setCreating] = useState(false)
  const [signalModalOpen, setSignalModalOpen] = useState(false)
  const [signalDrawerOpen, setSignalDrawerOpen] = useState(false)
  const [inboxConfigModalOpen, setInboxConfigModalOpen] = useState(false)

  const unreadCount = signalStats?.recentSignals?.length ?? 0

  const refresh = useCallback(async (showLoading = true) => {
    if (showLoading) {
      await Promise.resolve()
      setLoading(true)
    }
    try {
      const [applicationData, statData, signalData] =
        await Promise.all([
          api.applications(),
          api.dashboardStats(),
          api.signalStats(),
        ])
      setApplications(applicationData)
      setStats(statData)
      setSignalStats(signalData)
    } catch (error) {
      message.error(error instanceof Error ? error.message : '加载失败')
    } finally {
      if (showLoading) setLoading(false)
    }

    // inbox-config is non-critical; don't block the dashboard
    try {
      setInboxConfig(await api.inboxConfig())
    } catch {
      setInboxConfig(null)
    }
  }, [message])

  async function loadDetail(id: number) {
    setSelectedId(id)
    setDetailLoading(true)
    try {
      setDetail(await api.applicationDetail(id))
    } catch (error) {
      message.error(error instanceof Error ? error.message : '详情加载失败')
    } finally {
      setDetailLoading(false)
    }
  }

  async function onDragEnd(event: DragEndEvent) {
    const applicationId = Number(event.active.id)
    const targetKey = event.over?.id as string | undefined
    const current = applications.find((item) => item.id === applicationId)
    if (!targetKey || !current) return

    const targetCol = columns.find((c) => c.key === targetKey)
    if (!targetCol) return

    const newStatus: ApplicationStatus =
      targetCol.key === 'ENDED' ? 'WITHDRAWN' : targetCol.statuses[0]

    if (current.status === newStatus) return

    setApplications((items) =>
      items.map((item) => (item.id === applicationId ? { ...item, status: newStatus } : item)),
    )
    try {
      await api.updateStatus(applicationId, newStatus)
      await refresh()
    } catch (error) {
      message.error(error instanceof Error ? error.message : '状态更新失败')
      await refresh()
    }
  }

  useEffect(() => {
    const initialLoad = window.setTimeout(() => {
      void refresh()
    }, 0)
    const timer = window.setInterval(() => {
      void refresh(false)
    }, 15000)
    return () => {
      window.clearTimeout(initialLoad)
      window.clearInterval(timer)
    }
  }, [refresh])

  return (
    <Layout className="shell">
      <Header className="topbar">
        <div className="topbar-left">
          <ThunderboltOutlined className="topbar-logo" />
          <div>
            <Title level={3}>投递看板</Title>
          </div>
        </div>
        <div className="topbar-actions">
          <Badge count={unreadCount} size="small" offset={[-4, 4]}>
            <BellOutlined
              className="signal-bell"
              onClick={() => setSignalDrawerOpen(true)}
            />
          </Badge>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreating(true)}>
            新增岗位
          </Button>
        </div>
      </Header>
      <Content className="content">
        <DashboardPage
          applications={applications}
          stats={stats}
          loading={loading}
          filterText={filterText}
          filterStatus={filterStatus}
          onFilterTextChange={setFilterText}
          onFilterStatusChange={setFilterStatus}
          onOpenDetail={loadDetail}
          onDragEnd={onDragEnd}
        />
      </Content>

      {/* Job detail drawer */}
      <Drawer
        size="large"
        title={detail?.application ? `${detail.application.company}｜${detail.application.title}` : '岗位详情'}
        open={selectedId !== null}
        onClose={() => {
          setSelectedId(null)
          setDetail(null)
        }}
      >
        <AppDetailDrawer
          detail={detail}
          detailLoading={detailLoading}
          onChanged={() => {
            setSelectedId(null)
            setDetail(null)
            refresh()
          }}
        />
      </Drawer>

      {/* Signal drawer (bell icon) */}
      <SignalDrawer
        open={signalDrawerOpen}
        stats={signalStats}
        onClose={() => setSignalDrawerOpen(false)}
        onImport={() => setSignalModalOpen(true)}
        onConfigure={() => setInboxConfigModalOpen(true)}
      />

      {/* Modals */}
      <CreateAppModal open={creating} onClose={() => setCreating(false)} onCreated={() => { setCreating(false); refresh() }} />
      <SignalModal open={signalModalOpen} onClose={() => setSignalModalOpen(false)} onDone={() => { setSignalModalOpen(false); message.success('信号已解析'); refresh() }} />
      <InboxConfigModal
        open={inboxConfigModalOpen}
        inboxConfig={inboxConfig}
        onClose={() => setInboxConfigModalOpen(false)}
        onSaved={() => { setInboxConfigModalOpen(false); message.success('邮箱配置已保存'); refresh(false) }}
      />
    </Layout>
  )
}

export default App
