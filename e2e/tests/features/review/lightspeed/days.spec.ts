import type { Page } from '@playwright/test'
import {
  expectNothingToReview,
  expectStages,
  expectStreak,
  openLater,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../../helpers/review.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button } from '../../../helpers/ui.ts'

test('should grow the streak every day and start it again after a missed one', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await review(page, 'Mars', "Don't know")
  await expectStreak(page, 1)

  await openLater(page, setId)
  await review(page, 'Mars', "Don't know")
  await expectStreak(page, 2)

  await openLater(page, setId, 2)
  await expectStreak(page, 0)
  await review(page, 'Mars', "Don't know")
  await expectStreak(page, 1)
})

test('should count a day with nothing to review as completed', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S7: ['Mars'] })

  await openLater(page, setId)

  await expectNothingToReview(page)
  await expectStreak(page, 1)
})

test('should let a flashcard rest in S3 before it is due again', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S2: ['Mars'] })
  await passDaysUntilDue(page, setId)
  await review(page, 'Mars', 'Know')
  await expectStages(page, { 3: 1 })

  const restDays = await passDaysUntilDue(page, setId)

  expect(restDays).toBeGreaterThanOrEqual(3)
})

async function review(page: Page, frontSide: string, reply: 'Know' | "Don't know") {
  await startReview(page)
  await answer(page, [frontSide], { unknown: reply === 'Know' ? [] : [frontSide] })
  await finishReview(page)
}

/** Opens the set day by day, and returns how many days it took until there was something to review */
async function passDaysUntilDue(page: Page, setId: number) {
  for (let days = 1; days <= 10; days++) {
    await openLater(page, setId)
    if (await button(page, 'Start Review').isEnabled()) return days
  }
  throw new Error('Nothing is due after 10 days')
}
