import type { Page } from '@playwright/test'
import { daysFromToday, openCalendar } from '../../../helpers/calendar.ts'
import { openLater } from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../../helpers/review.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button } from '../../../helpers/ui.ts'

const YESTERDAY = daysFromToday(-1)
const TODAY = daysFromToday(0)
const TOMORROW = daysFromToday(1)

test('should mark today as completed after the review', async ({ page, api }) => {
  await openLater(page, await createSet(api, 'Planets', { S1: ['Mars'] }))
  await expectDays(page, [
    `${YESTERDAY}: created, launched`,
    `${TODAY}: not started, today, day 1, stages 1`,
    new RegExp(`^${TOMORROW}: not started, day 2, stages 1`),
  ])

  await startReview(page)
  await answer(page, ['Mars'])
  await finishReview(page)

  await expectDays(page, [`${TODAY}: completed, today, streak, day 1, stages 1`])
})

test('should mark the days of the streak', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S7: ['Mars'] })
  await openLater(page, setId)
  await openLater(page, setId)

  await expectDays(page, [
    `${daysFromToday(-2)}: created, launched`,
    new RegExp(`^${YESTERDAY}: completed, streak, day 1, stages`),
    new RegExp(`^${TODAY}: completed, today, streak, day 2, stages`),
  ])
})

async function expectDays(page: Page, names: (string | RegExp)[]) {
  const calendar = await openCalendar(page)
  for (const name of names) {
    await expect(calendar.getByRole('img', { name, exact: true })).toBeVisible()
  }
  await button(calendar, 'Close').click()
  await expect(calendar).toBeHidden()
}
