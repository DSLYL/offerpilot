import { useState } from 'react'
import {
  Button,
  Empty,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Spin,
  Tabs,
  Tag,
  Timeline,
  Typography,
} from 'antd'
import { EditOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import type { ApplicationDetail, JobApplication } from '../types/domain'
import { api } from '../api/client'
import { priorityColor, statusOptions } from '../constants/application'
import { SignalChip } from './SignalDrawer'

const { Text, Paragraph } = Typography

function EditAppButton({ application, onDone }: { application: JobApplication; onDone: () => void }) {
  const [open, setOpen] = useState(false)
  const [form] = Form.useForm()

  async function save() {
    const values = await form.validateFields()
    await api.editApplication(application.id, values)
    setOpen(false)
    onDone()
  }

  return (
    <>
      <Button size="small" icon={<EditOutlined />} onClick={() => setOpen(true)}>
        编辑
      </Button>
      <Modal title="编辑岗位" open={open} onCancel={() => setOpen(false)} onOk={save} okText="保存">
        <Form layout="vertical" form={form} initialValues={application}>
          <Form.Item name="company" label="公司" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="title" label="岗位" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Space.Compact block>
            <Form.Item name="city" label="城市" className="compact-item">
              <Input />
            </Form.Item>
            <Form.Item name="jobType" label="类型" className="compact-item">
              <Input />
            </Form.Item>
          </Space.Compact>
          <Form.Item name="priority" label="优先级">
            <Select
              options={[
                { value: 'HIGH', label: '高' },
                { value: 'MEDIUM', label: '中' },
                { value: 'LOW', label: '低' },
              ]}
            />
          </Form.Item>
          <Form.Item name="status" label="当前阶段">
            <Select options={statusOptions} />
          </Form.Item>
          <Form.Item name="deadline" label="截止日期">
            <Input placeholder="YYYY-MM-DD" />
          </Form.Item>
          <Form.Item name="sourceUrl" label="投递链接">
            <Input />
          </Form.Item>
          <Form.Item name="jdText" label="JD">
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  )
}

export function AppDetailDrawer({
  detail,
  detailLoading,
  onChanged,
}: {
  detail: ApplicationDetail | null
  detailLoading: boolean
  onChanged: () => void
}) {
  if (!detail) return <Empty description="选择一个岗位查看详情" />

  const { application } = detail

  return (
    <Spin spinning={detailLoading}>
      <Tabs
        items={[
          {
            key: 'info',
            label: '岗位信息',
            children: (
              <Space direction="vertical" size="middle" className="full">
                <Space>
                  <Tag color={priorityColor[application.priority]}>{application.priority}</Tag>
                  {application.city && <Tag>{application.city}</Tag>}
                  {application.jobType && <Tag>{application.jobType}</Tag>}
                  {application.deadline && <Tag color="orange">DDL {application.deadline}</Tag>}
                </Space>
                {application.jdText && <Paragraph>{application.jdText}</Paragraph>}
                {application.sourceUrl && (
                  <a href={application.sourceUrl} target="_blank">
                    投递链接
                  </a>
                )}
                <Space>
                  <EditAppButton application={application} onDone={onChanged} />
                  <Button
                    size="small"
                    danger
                    onClick={async () => {
                      if (!window.confirm('确定删除这个岗位？删除后不可恢复。')) return
                      await api.deleteApplication(application.id)
                      onChanged()
                    }}
                  >
                    删除岗位
                  </Button>
                </Space>
              </Space>
            ),
          },
          {
            key: 'timeline',
            label: '时间线',
            children: (
              <Space direction="vertical" size="middle" className="full">
                <Timeline
                  items={detail.timeline.map((item) => ({
                    children: `${dayjs(item.createdAt).format('MM-DD HH:mm')} ${item.note ?? item.eventType}`,
                  }))}
                />
                {detail.signals.length > 0 && (
                  <>
                    <Text strong>关联信号</Text>
                    <Space direction="vertical" size="small">
                      {detail.signals.map((signal) => (
                        <SignalChip key={signal.id} signal={signal} />
                      ))}
                    </Space>
                  </>
                )}
              </Space>
            ),
          },
        ]}
      />
    </Spin>
  )
}
