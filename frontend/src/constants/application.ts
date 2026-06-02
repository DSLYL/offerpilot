import type { ApplicationStatus } from '../types/domain'

export interface ColumnDef {
  key: string
  label: string
  tone: string
  statuses: ApplicationStatus[]
}

export const columns: ColumnDef[] = [
  { key: 'SAVED', label: '收藏中', tone: 'default', statuses: ['SAVED'] },
  { key: 'PREPARING', label: '准备中', tone: 'processing', statuses: ['PREPARING'] },
  { key: 'APPLIED', label: '已投递', tone: 'blue', statuses: ['APPLIED'] },
  { key: 'WRITTEN_TEST', label: '笔试中', tone: 'purple', statuses: ['WRITTEN_TEST'] },
  { key: 'FIRST_INTERVIEW', label: '一面', tone: 'cyan', statuses: ['FIRST_INTERVIEW'] },
  { key: 'SECOND_INTERVIEW', label: '二面', tone: 'geekblue', statuses: ['SECOND_INTERVIEW'] },
  { key: 'HR_INTERVIEW', label: 'HR 面', tone: 'gold', statuses: ['HR_INTERVIEW'] },
  { key: 'OFFER', label: 'Offer', tone: 'success', statuses: ['OFFER'] },
  { key: 'ENDED', label: '已结束', tone: 'default', statuses: ['REJECTED', 'WITHDRAWN'] },
]

export const statusOptions: Array<{ value: ApplicationStatus; label: string }> = [
  { value: 'SAVED', label: '收藏中' },
  { value: 'PREPARING', label: '准备中' },
  { value: 'APPLIED', label: '已投递' },
  { value: 'WRITTEN_TEST', label: '笔试中' },
  { value: 'FIRST_INTERVIEW', label: '一面' },
  { value: 'SECOND_INTERVIEW', label: '二面' },
  { value: 'HR_INTERVIEW', label: 'HR 面' },
  { value: 'OFFER', label: 'Offer' },
  { value: 'REJECTED', label: '已拒绝' },
  { value: 'WITHDRAWN', label: '已放弃' },
]

export const priorityColor: Record<string, string> = {
  LOW: 'default',
  MEDIUM: 'blue',
  HIGH: 'red',
}
