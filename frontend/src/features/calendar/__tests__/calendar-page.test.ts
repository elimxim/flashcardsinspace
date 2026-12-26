import { describe, expect, it } from 'vitest'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { calcCalendarPage } from '@/features/calendar/calendar-page.ts'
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

const makeChronoday = (id: number, seqNumber: number | null, status: string): Chronoday => ({
  id,
  chronodate: `2025-08-${10 + id}`,
  seqNumber,
  status,
  stages: [],
})
