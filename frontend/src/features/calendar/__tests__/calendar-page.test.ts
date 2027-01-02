import { describe, expect, it } from 'vitest'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { calcCalendarPage, describeCalendarDay } from '@/features/calendar/calendar-page.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'

describe('calcCalendarPage', () => {
  const august = new Date(2025, 7, 1)
  const noStreak = { streak: 0, lastDate: '2025-08-10' }

  const creationDays = (chronodays: Chronoday[]) =>
    calcCalendarPage(august, chronodays[chronodays.length - 1], chronodays, noStreak)
      .filter((day) => day.isCreationDay)
      .map((day) => day.status)

  it('should mark the created day as the creation day', () => {
    const chronodays = [
      makeChronoday(0, null, chronodayStatuses.CREATED),
      makeChronoday(1, null, chronodayStatuses.PRELAUNCH),
      makeChronoday(2, 0, chronodayStatuses.INITIAL),
    ]

    expect(creationDays(chronodays)).toEqual([chronodayStatuses.CREATED])
  })

  it('should show the initial day on the creation day when the set started on it', () => {
    const chronodays = [
      { ...makeChronoday(0, null, chronodayStatuses.CREATED), chronodate: '2025-08-11' },
      makeChronoday(1, 0, chronodayStatuses.INITIAL),
      makeChronoday(2, 1, chronodayStatuses.NOT_STARTED),
    ]

    expect(creationDays(chronodays)).toEqual([chronodayStatuses.INITIAL])
  })
})

describe('the streak', () => {
  const august = new Date(2025, 7, 1)
  const chronodays = [
    makeChronoday(1, 0, chronodayStatuses.INITIAL),
    makeChronoday(2, 1, chronodayStatuses.COMPLETED),
    makeChronoday(3, 2, chronodayStatuses.NOT_STARTED),
    makeChronoday(4, 3, chronodayStatuses.COMPLETED),
    makeChronoday(5, null, chronodayStatuses.OFF),
    makeChronoday(6, null, chronodayStatuses.OFF),
    makeChronoday(7, 4, chronodayStatuses.COMPLETED),
    makeChronoday(8, 5, chronodayStatuses.NOT_STARTED),
  ]

  const streakDays = (streak: number, lastDate: string) =>
    calcCalendarPage(august, chronodays[7], chronodays, { streak, lastDate })
      .filter((day) => day.isStreak)
      .map((day) => day.number)

  it('should be the completed days on both sides of a vacation', () => {
    expect(streakDays(2, '2025-08-17')).toEqual([14, 17])
  })

  it('should end on its last day', () => {
    expect(streakDays(1, '2025-08-14')).toEqual([14])
  })

  it('should be empty without a streak', () => {
    expect(streakDays(0, '2025-08-17')).toEqual([])
  })
})

describe('describeCalendarDay', () => {
  const august = new Date(2025, 7, 1)

  it('should name everything that the cell shows', () => {
    const chronodays = [
      makeChronoday(1, null, chronodayStatuses.CREATED),
      makeChronoday(1, 0, chronodayStatuses.INITIAL),
      { ...makeChronoday(2, 1, chronodayStatuses.COMPLETED), stages: ['S1', 'S2'] },
      { ...makeChronoday(3, 2, chronodayStatuses.NOT_STARTED), stages: ['S1'] },
    ]
    const page = calcCalendarPage(august, chronodays[2], chronodays, {
      streak: 1,
      lastDate: '2025-08-12',
    })

    const names = page.filter((day) => day.isCurrMonth).map(describeCalendarDay)

    expect(names.slice(9, 14)).toEqual([
      'August 10',
      'August 11: created, launched',
      'August 12: completed, today, streak, day 1, stages 2, 1',
      'August 13: not started, day 2, stages 1',
      'August 14',
    ])
  })
})

function makeChronoday(id: number, seqNumber: number | null, status: string): Chronoday {
  return {
    id,
    chronodate: `2025-08-${10 + id}`,
    seqNumber,
    status,
    stages: [],
  }
}
