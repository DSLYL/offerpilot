export type ApplicationStatus =
  | 'SAVED'
  | 'PREPARING'
  | 'APPLIED'
  | 'WRITTEN_TEST'
  | 'FIRST_INTERVIEW'
  | 'SECOND_INTERVIEW'
  | 'HR_INTERVIEW'
  | 'OFFER'
  | 'REJECTED'
  | 'WITHDRAWN'

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH'
export type SignalSourceType = 'EMAIL' | 'SMS' | 'WEBHOOK' | 'MANUAL'
export type SignalOutcome = 'INVITED' | 'PASSED' | 'FAILED' | 'OFFERED' | 'UNKNOWN'

export interface JobApplication {
  id: number
  company: string
  title: string
  city?: string
  jobType?: string
  sourceUrl?: string
  jdText?: string
  status: ApplicationStatus
  priority: Priority
  deadline?: string
  createdAt: string
  updatedAt: string
}

export interface TimelineItem {
  id: number
  eventType: string
  fromStatus?: ApplicationStatus
  toStatus?: ApplicationStatus
  note?: string
  createdAt: string
}

export interface ApplicationDetail {
  application: JobApplication
  timeline: TimelineItem[]
  signals: StatusSignal[]
}

export interface DashboardStats {
  totalApplications: number
  interviewCount: number
  offerCount: number
  statusCounts: Array<{ status: ApplicationStatus; count: number }>
  upcomingDeadlines: JobApplication[]
  funnel: FunnelStats
  todayTasks: DailyTask[]
}

export interface StatusSignal {
  id: number
  applicationId?: number
  sourceType: SignalSourceType
  sender?: string
  subject?: string
  content?: string
  detectedCompany?: string
  detectedRound?: string
  outcome: SignalOutcome
  suggestedStatus?: ApplicationStatus
  confidence: number
  autoApplied: boolean
  corrected: boolean
  receivedAt: string
  processedAt?: string
}

export interface StaleApplication {
  applicationId: number
  company: string
  title: string
  status: string
  daysSinceActivity: number
  thresholdDays: number
  lastActivityAt: string
}

export interface FunnelStats {
  total: number
  applied: number
  writtenTest: number
  firstInterview: number
  secondInterview: number
  hrInterview: number
  offer: number
}

export interface DailyTask {
  applicationId: number
  company: string
  title: string
  taskType: string
  label: string
  status: string
  detail: string
}

export interface SignalStats {
  totalSignals: number
  firstRoundPassed: number
  firstRoundFailed: number
  offersDetected: number
  rejectionsDetected: number
  invitationsDetected: number
  writtenTestPassed: number
  writtenTestFailed: number
  recentSignals: StatusSignal[]
  staleApplications: StaleApplication[]
}

export interface InboxConfig {
  enabled: boolean
  username: string
  host: string
  port: number
  passwordConfigured: boolean
  savedInApp: boolean
}

export interface TestInboxConfigResult {
  success: boolean
  message: string
}
