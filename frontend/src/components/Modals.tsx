import { Button, Form, Input, Modal, Select, Space, Switch } from 'antd'
import dayjs from 'dayjs'
import type { InboxConfig } from '../types/domain'
import { api } from '../api/client'
import { statusOptions } from '../constants/application'

export function CreateAppModal({
  open,
  onClose,
  onCreated,
}: {
  open: boolean
  onClose: () => void
  onCreated: () => void
}) {
  const [form] = Form.useForm()

  async function submit() {
    const values = await form.validateFields()
    await api.createApplication({
      ...values,
      priority: values.priority ?? 'MEDIUM',
    })
    form.resetFields()
    onClose()
    onCreated()
  }

  return (
    <Modal
      title="新增岗位"
      open={open}
      onCancel={onClose}
      onOk={submit}
      okText="创建"
    >
      <Form layout="vertical" form={form} initialValues={{ status: 'SAVED', priority: 'MEDIUM' }}>
        <Form.Item name="company" label="公司" rules={[{ required: true }]}>
          <Input placeholder="例如：腾讯" />
        </Form.Item>
        <Form.Item name="title" label="岗位" rules={[{ required: true }]}>
          <Input placeholder="例如：Java 后端实习生" />
        </Form.Item>
        <Space.Compact block>
          <Form.Item name="city" label="城市" className="compact-item">
            <Input placeholder="深圳" />
          </Form.Item>
          <Form.Item name="jobType" label="类型" className="compact-item">
            <Input placeholder="实习/校招" />
          </Form.Item>
        </Space.Compact>
        <Space.Compact block>
          <Form.Item name="status" label="当前阶段" className="compact-item">
            <Select options={statusOptions} />
          </Form.Item>
          <Form.Item name="priority" label="优先级" className="compact-item">
            <Select
              options={[
                { value: 'HIGH', label: '高' },
                { value: 'MEDIUM', label: '中' },
                { value: 'LOW', label: '低' },
              ]}
            />
          </Form.Item>
        </Space.Compact>
        <Form.Item name="deadline" label="截止日期">
          <Input placeholder={dayjs().add(14, 'day').format('YYYY-MM-DD')} />
        </Form.Item>
        <Form.Item name="sourceUrl" label="投递链接">
          <Input placeholder="https://..." />
        </Form.Item>
        <Form.Item name="jdText" label="JD" rules={[{ required: true }]}>
          <Input.TextArea rows={6} placeholder="粘贴岗位 JD，方便后续查看和追踪" />
        </Form.Item>
      </Form>
    </Modal>
  )
}

export function SignalModal({
  open,
  onClose,
  onDone,
}: {
  open: boolean
  onClose: () => void
  onDone: () => void
}) {
  const [form] = Form.useForm()

  async function submit() {
    const values = await form.validateFields()
    await api.ingestSignal(values)
    form.resetFields()
    onClose()
    onDone()
  }

  return (
    <Modal
      title="导入邮件/短信信号"
      open={open}
      onCancel={onClose}
      onOk={submit}
      okText="解析并更新"
    >
      <Form layout="vertical" form={form} initialValues={{ sourceType: 'EMAIL' }}>
        <Form.Item name="sourceType" label="来源">
          <Select
            options={[
              { value: 'EMAIL', label: '邮件' },
              { value: 'SMS', label: '短信' },
              { value: 'WEBHOOK', label: 'Webhook' },
              { value: 'MANUAL', label: '手动记录' },
            ]}
          />
        </Form.Item>
        <Form.Item name="sender" label="发送方">
          <Input placeholder="campus@example.com / 招聘短信号码" />
        </Form.Item>
        <Form.Item name="subject" label="标题">
          <Input placeholder="例如：腾讯初试结果通知" />
        </Form.Item>
        <Form.Item name="content" label="正文" rules={[{ required: true }]}>
          <Input.TextArea
            rows={7}
            placeholder="粘贴邮件或短信内容，例如：恭喜你通过腾讯 Java 后端开发实习生初试，请准备进入下一轮二面。"
          />
        </Form.Item>
      </Form>
    </Modal>
  )
}

export function InboxConfigModal({
  open,
  inboxConfig,
  onClose,
  onSaved,
}: {
  open: boolean
  inboxConfig: InboxConfig | null
  onClose: () => void
  onSaved: () => void
}) {
  const [form] = Form.useForm()

  async function save() {
    const values = await form.validateFields()
    await api.saveInboxConfig({
      enabled: values.enabled ?? true,
      username: values.username,
      appPassword: values.appPassword,
    })
    form.resetFields()
    onClose()
    onSaved()
  }

  async function test() {
    const username = form.getFieldValue('username')
    const appPassword = form.getFieldValue('appPassword')
    const result = await api.testInboxConfig({ username, appPassword })
    if (result.success) {
      Modal.success({ content: result.message })
    } else {
      Modal.error({ content: result.message })
    }
  }

  return (
    <Modal
      title="网易邮箱配置"
      open={open}
      onCancel={onClose}
      onOk={save}
      okText="保存"
      footer={(_, { OkBtn, CancelBtn }) => (
        <>
          <Button onClick={test}>测试连接</Button>
          <CancelBtn />
          <OkBtn />
        </>
      )}
    >
      <Form layout="vertical" form={form} initialValues={{ enabled: true }}>
        <Form.Item name="enabled" label="启用邮箱轮询" valuePropName="checked">
          <Switch />
        </Form.Item>
        <Form.Item label="IMAP 服务">
          <Input value={`${inboxConfig?.host ?? 'imap.163.com'}:${inboxConfig?.port ?? 993}`} disabled />
        </Form.Item>
        <Form.Item
          name="username"
          label="OFFERPILOT_IMAP_USERNAME"
          rules={[{ required: true, message: '请填写网易邮箱账号' }]}
        >
          <Input placeholder="例如：name@163.com" />
        </Form.Item>
        <Form.Item
          name="appPassword"
          label="客户端授权码"
          extra={inboxConfig?.passwordConfigured ? '已保存授权码；留空保存时会继续使用当前授权码。' : undefined}
          rules={[
            {
              validator: async (_, value) => {
                if (inboxConfig?.passwordConfigured || value) return
                throw new Error('请填写客户端授权码')
              },
            },
          ]}
        >
          <Input.Password placeholder="网易邮箱生成的客户端授权码" autoComplete="new-password" />
        </Form.Item>
      </Form>
    </Modal>
  )
}
