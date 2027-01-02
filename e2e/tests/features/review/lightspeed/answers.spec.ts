import {
  addFlashcard,
  createFlashcardSet,
  expectNothingToReview,
  expectStages,
  openControlPanel,
  openLater,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../../helpers/review.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button } from '../../../helpers/ui.ts'
import { launchAll } from '../../../helpers/waiting-room.ts'

test('should lead a flashcard from its creation to the first review', async ({ page, api }) => {
  await page.goto('/control-panel')
  await createFlashcardSet(page, 'Planets')
  await addFlashcard(page, 'Mars', 'Mars, back')
  await launchAll(page)
  // the first review is on the day after the launch
  await expectNothingToReview(page)
  await expectStages(page, { 1: 1 })

  const [{ id }] = (await (await api.get('/api/flashcard-sets')).json()) as { id: number }[]
  await openLater(page, id)
  await startReview(page)
  await answer(page, ['Mars'])
  await finishReview(page)

  await expectStages(page, { 2: 1 })
  await openControlPanel(page)
  await expectStages(page, { 2: 1 })
  await expectNothingToReview(page)
})

test('should move known flashcards up and the others back to S1', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars', 'Venus', 'Earth'] })
  await openLater(page, setId)

  await startReview(page)
  await answer(page, ['Mars', 'Venus', 'Earth'], { unknown: ['Venus'] })
  await finishReview(page)

  await expectNothingToReview(page)
  await openControlPanel(page)
  await expectStages(page, { 2: 2 })
  await expect(button(page, 'Attempted')).toBeEnabled()
})
