import { expectStages, openControlPanel, openLater } from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, expectSummary, finishReview, leaveEarly, startReview } from '../../../helpers/review.ts'
import { test } from '../../../helpers/test.ts'
import { button } from '../../../helpers/ui.ts'

const PLANETS = ['Mars', 'Venus', 'Earth']

test('should count the answers', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: PLANETS })
  await openLater(page, setId)
  await startReview(page)

  await answer(page, PLANETS, { unknown: ['Venus'] })

  await expectSummary(page, { Correct: 2, Incorrect: 1, Remaining: 0 })
})

test('should open the summary early and continue', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: PLANETS })
  await openLater(page, setId)
  await startReview(page)
  const answered = await answer(page, PLANETS, { count: 1 })

  await leaveEarly(page)
  await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 2 })
  await button(page, 'Continue').click()
  await answer(page, PLANETS.filter((it) => !answered.includes(it)))

  await expectSummary(page, { Correct: 3, Incorrect: 0, Remaining: 0 })
})

test('should finish early and review the rest later', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: PLANETS })
  await openLater(page, setId)
  await startReview(page)
  const answered = await answer(page, PLANETS, { count: 1 })
  await leaveEarly(page)
  await finishReview(page)
  await openControlPanel(page)
  await expectStages(page, { 1: 2, 2: 1 })

  await startReview(page)
  await answer(page, PLANETS.filter((it) => !answered.includes(it)))
  await finishReview(page)

  await expectStages(page, { 2: 3 })
})
