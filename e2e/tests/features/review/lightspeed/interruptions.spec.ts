import {
  expectNothingToReview,
  expectStages,
  expectStreak,
  openControlPanel,
  openLater,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../../helpers/review.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button } from '../../../helpers/ui.ts'

const PLANETS = ['Mars', 'Venus', 'Earth']

test('should keep the answers after a reload', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: PLANETS })
  await openLater(page, setId)
  await startReview(page)
  const saved = page.waitForResponse((it) => it.url().endsWith('/flashcards/bulk') && it.ok())
  const answered = await answer(page, PLANETS, { count: 1 })
  await saved

  await page.reload()
  await expect(button(page, 'Know')).toBeVisible()
  await answer(page, PLANETS.filter((it) => !answered.includes(it)))
  await finishReview(page)

  await openControlPanel(page)
  await expectStages(page, { 2: 3 })
  await expectNothingToReview(page)
})

test.describe('without a connection', () => {
  test.use({ allowedErrors: [/ERR_INTERNET_DISCONNECTED/, /Network Error/] })

  test('should save the answers once the server is back', async ({ page, context, api }) => {
    const setId = await createSet(api, 'Planets', { S1: PLANETS })
    await openLater(page, setId)
    await startReview(page)

    await context.setOffline(true)
    const answered = await answer(page, PLANETS, { count: 2 })
    await context.setOffline(false)
    await answer(page, PLANETS.filter((it) => !answered.includes(it)))
    await finishReview(page)

    await openControlPanel(page)
    await expectStages(page, { 2: 3 })
    await expectStreak(page, 1)
  })
})
