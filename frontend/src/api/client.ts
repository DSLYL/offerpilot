import type {
  ApplicationDetail,
  ApplicationStatus,
  DashboardStats,
  InboxConfig,
  JobApplication,
  SignalSourceType,
  SignalStats,
  StatusSignal,
  TestInboxConfigResult,
} from '../types/domain'

const API_BASE = '/api'

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {}),
    },
    ...init,
  })

  if (!response.ok) {
    const body = await response.json().catch(() => ({}))
    throw new Error(body.message ?? `HTTP ${response.status}`)
  }

  return response.json() as Promise<T>
}

export const api = {
  applications: () => request<JobApplication[]>('/applications'),
  applicationDetail: (id: number) => request<ApplicationDetail>(`/applications/${id}`),
  dashboardStats: () => request<DashboardStats>('/dashboard/stats'),
  signalStats: () => request<SignalStats>('/status-signals/stats'),
  inboxConfig: () => request<InboxConfig>('/inbox-config'),

  createApplication: (payload: Partial<JobApplication>) =>
    request<JobApplication>('/applications', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updateStatus: (id: number, status: ApplicationStatus) =>
    request<JobApplication>(`/applications/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, note: '看板拖拽更新状态' }),
    }),

  editApplication: (id: number, payload: Partial<JobApplication>) =>
    request<JobApplication>(`/applications/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),

  deleteApplication: (id: number) =>
    request(`/applications/${id}/delete`, { method: 'POST' }),

  ingestSignal: (payload: {
    sourceType: SignalSourceType
    applicationId?: number
    sender?: string
    subject?: string
    content: string
  }) =>
    request<StatusSignal>('/status-signals/ingest', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  saveInboxConfig: (payload: { username: string; appPassword?: string; enabled?: boolean }) =>
    request<InboxConfig>('/inbox-config', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  testInboxConfig: (payload: { username?: string; appPassword?: string }) =>
    request<TestInboxConfigResult>('/inbox-config/test', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
}
