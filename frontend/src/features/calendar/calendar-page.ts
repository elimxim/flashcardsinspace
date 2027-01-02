import type { Chronoday, DayStreak } from '@/features/flashcards/chrono/chrono.ts'
import { asIsoDateStr } from '@/shared/dates.ts'
import { toSortedOrderNumbers } from '@/features/flashcards/flashcard-stages.ts'
import { CalendarDay, chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'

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

  const streakDates = calcStreakDates(chronodays, dayStreak)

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
      isStreak: streakDates.has(isoDateStr),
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

/** The last completed days: the days off between them don't break the streak, but aren't a part of it */
function calcStreakDates(chronodays: Chronoday[], { streak, lastDate }: DayStreak): Set<string> {
  const completedDates = chronodays
    .filter((day) => day.status === chronodayStatuses.COMPLETED && day.chronodate <= lastDate)
    .map((day) => day.chronodate)
  return new Set(streak > 0 ? completedDates.slice(-streak) : [])
}

const dayFormatter = new Intl.DateTimeFormat('en', { month: 'long', day: 'numeric' })

const statusNames = new Map([
  [chronodayStatuses.CREATED, 'created'],
  [chronodayStatuses.PRELAUNCH, 'before the launch'],
  [chronodayStatuses.INITIAL, 'launched'],
  [chronodayStatuses.NOT_STARTED, 'not started'],
  [chronodayStatuses.IN_PROGRESS, 'in progress'],
  [chronodayStatuses.COMPLETED, 'completed'],
  [chronodayStatuses.OFF, 'vacation'],
])

/** Says what the cell shows with colors and icons, like "August 10: completed, today, streak, day 5, stages 2, 1" */
export function describeCalendarDay(day: CalendarDay): string {
  const createdAndLaunched = day.isCreationDay && day.status === chronodayStatuses.INITIAL
  const details = [
    createdAndLaunched && 'created',
    day.status && statusNames.get(day.status),
    day.isCurrDay && 'today',
    day.isStreak && 'streak',
    day.seqNumber && `day ${day.seqNumber}`,
    day.stages && `stages ${day.stages.replaceAll(',', ', ')}`,
  ].filter(Boolean)
  const date = dayFormatter.format(new Date(day.date))
  return details.length > 0 ? `${date}: ${details.join(', ')}` : date
}

function totalDays(year: number, month: number): number {
  return new Date(year, month, 0).getDate()
}
