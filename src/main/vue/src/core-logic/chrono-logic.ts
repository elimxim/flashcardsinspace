import { toSortedOrderNumbers } from '@/core-logic/stage-logic.ts'
import type { Chronoday, DayStreak } from '@/model/chrono.ts'
import { asIsoDateStr, dateMinusDays, parseIsoDate } from '@/utils/utils.ts'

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

export function calcCalendarPage(
  currMonth: Date,
  currDay: Chronoday,
  chronodays: Chronoday[],
  dayStreak: DayStreak,
): CalendarDay[] {
  // on a CREATED + INITIAL date the INITIAL day, which comes later, takes the cell
  const chronodayMap = new Map(chronodays.map((day) => [day.chronodate, day]))
  const creationDate = chronodays.find(
    (day) => day.status === chronodayStatuses.CREATED,
  )?.chronodate
  const year = currMonth.getFullYear()
  const month = currMonth.getMonth()

  const streakTo = parseIsoDate(dayStreak.lastDate)
  const daysBack = dayStreak.streak - 1 < 0 ? 0 : dayStreak.streak - 1
  const streakFrom = dateMinusDays(streakTo, daysBack)

  const firstMonthDay = new Date(year, month, 1)
  const firstWeekDay = firstMonthDay.getDay()
  const prevYear = month === 0 ? year - 1 : year
  const prevMonth = month === 0 ? 11 : month - 1
  const totalDaysInPrevMonth = totalDays(prevYear, prevMonth + 1)

  // filling empty slots at the start
  const result: CalendarDay[] = []
  for (let i = firstWeekDay - 1; i >= 0; i--) {
    const date = new Date(prevYear, prevMonth, totalDaysInPrevMonth - i)

    result.push({
      number: date.getDate(),
      date: date.toDateString(),
      isCurrMonth: false,
      isCreationDay: false,
      isCurrDay: false,
      isStreak: false,
    })
  }

  const totalDaysInMonth = totalDays(year, month + 1)

  // filling the current month
  for (let i = 1; i <= totalDaysInMonth; i++) {
    const date = new Date(year, month, i)
    const isoDateStr = asIsoDateStr(date)
    const chronoday = chronodayMap.get(isoDateStr)

    result.push({
      number: i,
      date: date.toDateString(),
      status: chronoday?.status,
      stages: toSortedOrderNumbers(chronoday?.stages ?? []).toString(),
      seqNumber: chronoday?.seqNumber ?? undefined,
      isCurrMonth: true,
      isCreationDay: isoDateStr === creationDate,
      isCurrDay: isoDateStr === currDay.chronodate,
      isStreak: date >= streakFrom && date <= streakTo && dayStreak.streak > 0,
    })
  }

  const lastMonthDay = new Date(year, month + 1, 0)
  const lastWeekDay = lastMonthDay.getDay()
  const nextMonth = month === 11 ? 0 : month + 1
  const nextYear = month === 11 ? year + 1 : year

  // filling empty slots at the end to complete the last week
  const endPadding = 6 - lastWeekDay
  for (let i = 1; i <= endPadding; i++) {
    const date = new Date(nextYear, nextMonth, i)

    result.push({
      number: date.getDate(),
      date: date.toDateString(),
      isCurrMonth: false,
      isCreationDay: false,
      isCurrDay: false,
      isStreak: false,
    })
  }

  // ensure exactly 6 rows (42 cells) by filling from the next month
  const totalCells = 42
  if (result.length < totalCells) {
    const extra = totalCells - result.length
    for (let i = 1; i <= extra; i++) {
      const date = new Date(nextYear, nextMonth, endPadding + i)
      result.push({
        number: date.getDate(),
        date: date.toDateString(),
        isCurrMonth: false,
        isCreationDay: false,
        isCurrDay: false,
        isStreak: false,
      })
    }
  }

  return result
}

function totalDays(year: number, month: number): number {
  return new Date(year, month, 0).getDate()
}
