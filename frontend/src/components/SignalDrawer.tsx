import { Button, Drawer, Empty, Space, Tag, Typography } from 'antd'
import { MailOutlined, SettingOutlined, WarningOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import type { SignalOutcome, SignalStats, StatusSignal } from '../types/domain'

const { Text } = Typography

const outcomeMeta: Record<SignalOutcome, { label: string; color: string }> = {
  INVITED: { label: '面试通知', color: 'blue' },
  PASSED: { label: '通过', color: 'green' },
  FAILED: { label: '未过', color: 'red' },
  OFFERED: { label: 'Offer', color: 'gold' },
  UNKNOWN: { label: '待判定', color: 'default' },
}

export function SignalDrawer({
  open,
  stats,
  onClose,
  onImport,
  onConfigure,
}: {
  open: boolean
  stats: SignalStats | null
  onClose: () => void
  onImport: () => void
  onConfigure: () => void
}) {
  const recent = stats?.recentSignals ?? []
  const stale = stats?.staleApplications ?? []

  return (
    <Drawer
      title="实时结果信号"
      open={open}
      onClose={onClose}
      size="default"
      extra={
        <Space>
          <Button size="small" icon={<SettingOutlined />} onClick={onConfigure}>
            邮箱配置
          </Button>
          <Button size="small" type="primary" icon={<MailOutlined />} onClick={onImport}>
            导入信号
          </Button>
        </Space>
      }
    >
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        {/* Metrics */}
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 10 }}>
          <div className="signal-stat-card">
            <Text type="secondary">面试通知</Text>
            <Text strong style={{ fontSize: 22 }}>{stats?.invitationsDetected ?? 0}</Text>
          </div>
          <div className="signal-stat-card">
            <Text type="secondary">通过</Text>
            <Text strong style={{ fontSize: 22, color: '#22C55E' }}>{(stats?.firstRoundPassed ?? 0) + (stats?.writtenTestPassed ?? 0)}</Text>
          </div>
          <div className="signal-stat-card">
            <Text type="secondary">未过</Text>
            <Text strong style={{ fontSize: 22, color: '#EF4444' }}>{(stats?.firstRoundFailed ?? 0) + (stats?.writtenTestFailed ?? 0)}</Text>
          </div>
        </div>

        {/* Stale warnings */}
        {stale.length > 0 && (
          <div className="stale-panel" style={{ margin: 0 }}>
            <div className="stale-head">
              <WarningOutlined style={{ color: '#faad14' }} />
              <Text strong>沉默预警</Text>
            </div>
            <Space size={[6, 6]} wrap>
              {stale.map((item) => (
                <Tag key={item.applicationId} color="warning">
                  {item.company}｜{item.title}｜{item.daysSinceActivity}天无回复
                </Tag>
              ))}
            </Space>
          </div>
        )}

        {/* Signal feed */}
        <div>
          <Text strong style={{ display: 'block', marginBottom: 8 }}>最近信号</Text>
          {recent.length > 0 ? (
            <Space direction="vertical" size="small" style={{ width: '100%' }}>
              {recent.map((signal) => (
                <SignalChip key={signal.id} signal={signal} />
              ))}
            </Space>
          ) : (
            <Empty description="暂无信号" image={Empty.PRESENTED_IMAGE_SIMPLE} />
          )}
        </div>
      </Space>
    </Drawer>
  )
}

export function SignalChip({ signal }: { signal: StatusSignal }) {
  const meta = outcomeMeta[signal.outcome]
  const company = signal.detectedCompany ?? '未识别公司'
  return (
    <div className="signal-chip">
      <Tag color={meta.color}>{signal.corrected ? '已忽略' : meta.label}</Tag>
      <Text strong delete={signal.corrected}>{company}</Text>
      <Text type="secondary">{signal.detectedRound ?? '未知轮次'}</Text>
      {signal.subject && (
        <Text type="secondary" className="signal-subject">{signal.subject}</Text>
      )}
      {signal.autoApplied && !signal.corrected && <Tag color="green">已更新</Tag>}
      <Text type="secondary">{dayjs(signal.receivedAt).format('MM-DD HH:mm')}</Text>
    </div>
  )
}
