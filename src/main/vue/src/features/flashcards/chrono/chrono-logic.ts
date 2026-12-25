import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'

export const chronodayStatuses = {
  CREATED: 'CREATED',
  PRELAUNCH: 'PRELAUNCH',
  INITIAL: 'INITIAL',
  NOT_STARTED: 'NOT_STARTED',
  IN_PROGRESS: 'IN_PROGRESS',
  COMPLETED: 'COMPLETED',
  OFF: 'OFF',
}

export interface CalendarDay {
  number: number
  date: string
  status?: string
  stages?: string
  seqNumber?: number
  isCurrMonth: boolean
  isCreationDay: boolean
  isCurrDay: boolean
  isStreak: boolean
}

export const chronodayStatusesBeforeLaunch = new Set([
  chronodayStatuses.CREATED,
  chronodayStatuses.PRELAUNCH,
])

export const chronodayStatusesToProgressDay = new Set([chronodayStatuses.NOT_STARTED])

export const chronodayStatusesToCompleteDay = new Set([
  chronodayStatuses.NOT_STARTED,
  chronodayStatuses.IN_PROGRESS,
])

export const chronodayStatusesToStartReview = new Set([
  chronodayStatuses.NOT_STARTED,
  chronodayStatuses.IN_PROGRESS,
])

export function selectConsecutiveDaysBefore(
  chronodays: Chronoday[],
  startDay: Chronoday,
  acceptedStatues: Set<string>,
  including: boolean = true,
): Chronoday[] {
  if (chronodays.length === 0) return []
  if (startDay.status === chronodayStatuses.INITIAL) return []

  const startDayIndex = chronodays.findIndex((day) => day.id === startDay.id)
  const startIndex = including ? startDayIndex : startDayIndex - 1
  if (startIndex === -1) {
    throw Error(`Start day ${startDay.id} not found in chronodays`)
  }

  const result: Chronoday[] = []
  for (let i = startIndex; i >= 0; i--) {
    const chronoday = chronodays[i]
    if (chronoday && acceptedStatues.has(chronoday.status)) {
      result.push(chronoday)
    } else if (chronoday && chronoday.status !== chronodayStatuses.OFF) {
      break
    }
  }
  return result
}

export function nextChronoday(chronodays: Chronoday[], currDay: Chronoday): Chronoday | undefined {
  const currIndex = chronodays.map((day) => day.chronodate).lastIndexOf(currDay.chronodate)
  if (currIndex === -1) return undefined
  return chronodays[currIndex + 1]
}
