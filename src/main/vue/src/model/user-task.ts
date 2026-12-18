export const weekdays = [
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
  'SATURDAY',
  'SUNDAY',
] as const

export type Weekday = (typeof weekdays)[number]

export interface UserTaskScheduleDay {
  day: Weekday
  times: string[]
}

export interface UserTaskSchedule {
  days: UserTaskScheduleDay[]
}

export type UserTaskStatus = 'ACTIVE' | 'FROZEN' | 'ARCHIVED'

export type UserTaskSettableStatus = Exclude<UserTaskStatus, 'ARCHIVED'>

export type FlashcardsLaunchOrderField = 'FRONT_SIDE' | 'CREATED' | 'RANDOM'

export type SortDirection = 'ASC' | 'DESC'

export interface FlashcardsLaunchOrder {
  field: FlashcardsLaunchOrderField
  direction?: SortDirection | undefined
}

export interface FlashcardsLaunchSettings {
  count: number
  s1Limit?: number | undefined
  order: FlashcardsLaunchOrder
}

interface UserTaskFields {
  id: number
  name: string
  status: UserTaskStatus
  schedule: UserTaskSchedule
  createdAt: Date // ZonedDateTime
  lastUpdatedAt?: Date | undefined // ZonedDateTime
}

export interface FlashcardsLaunchTask extends UserTaskFields {
  type: 'FLASHCARDS_LAUNCH'
  settings: FlashcardsLaunchSettings
}

export type UserTask = FlashcardsLaunchTask

export type UserTaskType = UserTask['type']

export interface UserTaskLimits {
  maxPerDay: number
  scheduleStepMinutes: number
  minScheduleGapMinutes: number
}

export interface UserTaskState {
  nextRunAt?: Date | undefined // ZonedDateTime
  failedAttempts: number
}

export type UserTaskRunStatus = 'SUCCEEDED' | 'SKIPPED' | 'FAILED'

export type UserTaskRunReason =
  'SET_SUSPENDED' | 'WAITING_ROOM_EMPTY' | 'S1_LIMIT_EXCEEDED' | 'ERROR'

export interface FlashcardsLaunchRunResult {
  flashcardIds: number[]
  initialized: boolean
}

export interface UserTaskRun {
  id: number
  status: UserTaskRunStatus
  reason?: UserTaskRunReason | undefined
  attempt: number
  scheduledAt: Date // ZonedDateTime
  startedAt: Date // ZonedDateTime
  finishedAt: Date // ZonedDateTime
  durationMs: number
  result?: FlashcardsLaunchRunResult | undefined
}

export interface FlashcardsLaunchTaskRequest {
  type: 'FLASHCARDS_LAUNCH'
  schedule: UserTaskSchedule
  settings: FlashcardsLaunchSettings
}

export type UserTaskRequest = FlashcardsLaunchTaskRequest
