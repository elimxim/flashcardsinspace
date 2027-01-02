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

export enum UserTaskStatus {
  ACTIVE = 'ACTIVE',
  FROZEN = 'FROZEN',
  ARCHIVED = 'ARCHIVED',
}

export type UserTaskSettableStatus = Exclude<UserTaskStatus, UserTaskStatus.ARCHIVED>

export type FlashcardsLaunchOrderField = 'FRONT_SIDE' | 'CREATED' | 'RANDOM'

export type SortDirection = 'ASC' | 'DESC'

export interface FlashcardsLaunchOrder {
  field: FlashcardsLaunchOrderField
  direction: SortDirection | null
}

export interface FlashcardsLaunchSettings {
  count: number
  s1Limit: number | null
  order: FlashcardsLaunchOrder
}

interface UserTaskFields {
  id: number
  name: string
  status: UserTaskStatus
  schedule: UserTaskSchedule
  createdAt: Date // ZonedDateTime
  lastUpdatedAt: Date | null // ZonedDateTime
}

export enum UserTaskType {
  FLASHCARDS_LAUNCH = 'FLASHCARDS_LAUNCH',
}

export interface FlashcardsLaunchTask extends UserTaskFields {
  type: UserTaskType.FLASHCARDS_LAUNCH
  settings: FlashcardsLaunchSettings
}

export type UserTask = FlashcardsLaunchTask

export interface UserTaskLimits {
  maxPerDay: number
  scheduleStepMinutes: number
  minScheduleGapMinutes: number
}

export interface UserTaskState {
  nextRunAt: Date | null // ZonedDateTime
  failedAttempts: number
}

export enum UserTaskRunStatus {
  SUCCEEDED = 'SUCCEEDED',
  SKIPPED = 'SKIPPED',
  FAILED = 'FAILED',
}

export type UserTaskRunReason =
  'SET_SUSPENDED' | 'WAITING_ROOM_EMPTY' | 'S1_LIMIT_EXCEEDED' | 'ERROR'

export interface FlashcardsLaunchRunResult {
  flashcardIds: number[]
  initialized: boolean
}

export interface UserTaskRun {
  id: number
  status: UserTaskRunStatus
  reason: UserTaskRunReason | null
  attempt: number
  scheduledAt: Date // ZonedDateTime
  startedAt: Date // ZonedDateTime
  finishedAt: Date // ZonedDateTime
  durationMs: number
  result: FlashcardsLaunchRunResult | null
}

interface TypedFlashcardsLaunchSettings {
  type: UserTaskType.FLASHCARDS_LAUNCH
  settings: FlashcardsLaunchSettings
}

export interface UserTaskCreateRequest extends TypedFlashcardsLaunchSettings {
  status: UserTaskSettableStatus
  schedule: UserTaskSchedule
}

/** The server keeps the values that are left out. The settings need their type */
export type UserTaskUpdateRequest = Partial<Pick<UserTaskCreateRequest, 'status' | 'schedule'>> &
  (TypedFlashcardsLaunchSettings | { type?: never; settings?: never })
