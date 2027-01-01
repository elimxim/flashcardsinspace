import type { Locator, Page } from '@playwright/test'
import { fillSides } from '../../../helpers/card-editor.ts'
import {
  addFlashcard,
  expectNothingToReview,
  expectStages,
  expectStreak,
  expectWaiting,
  openControlPanel,
  openLater,
  openNewFlashcard,
} from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import {
  answer,
  expectSummary,
  finishReview,
  leaveEarly,
  startReview,
} from '../../../helpers/review.ts'
import {
  editFromGallery,
  expectShown,
  openEditor,
  openFromGallery,
} from '../../../helpers/space-card.ts'
import { expect, test } from '../../../helpers/test.ts'
import {
  button,
  dialog,
  expectToast,
  input,
  marked,
  middleOf,
  newFinger,
  toggle,
} from '../../../helpers/ui.ts'

const HOLD_TIME = 1_500
const FLASHCARD = /\/flashcards\/\d+$/
const VIEWS = /\/review-sessions\/\d+\/flashcards\/bulk$/

test('should remove the flashcard only when the button is held', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  const sent = removals(page)
  await page.clock.install()
  const modal = await editFromGallery(page, 'Mars')
  await button(modal, 'Remove').click()
  await expect(modal.getByText('Hold…')).toBeVisible()
  await page.clock.runFor(HOLD_TIME)
  await button(modal, 'Remove').hover()
  await page.mouse.down()
  await input(modal, 'Front side').hover()
  await page.clock.runFor(HOLD_TIME)
  await page.mouse.up()
  await expect(modal).toBeVisible()

  await button(modal, 'Remove').hover()
  await page.mouse.down()
  await page.keyboard.press('Escape')
  await expect(modal).toBeHidden()
  await page.clock.runFor(HOLD_TIME)
  await page.mouse.up()
  await expectShown(page, ['Mars', 'Mars, back'])
  expect(sent).toEqual([])

  await hold(button(await openEditor(page), 'Remove'))
  await expectToast(page, 'Success')
  await expect(modal).toBeHidden()
  await expect(page.getByRole('paragraph')).toHaveCount(0)
  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expect(page.getByText('1 flashcard', { exact: true })).toBeVisible()
    await expect(page.getByText('Venus', { exact: true })).toBeVisible()
    await expect(page.getByText('Mars', { exact: true })).toHaveCount(0)
  }
  expect(sent).toHaveLength(1)
})

test('should remove the flashcard by holding Delete, but not while typing', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const sent = removals(page)
  await page.clock.install()
  const modal = await editFromGallery(page, 'Mars')
  await input(modal, 'Front side').focus()
  await page.keyboard.down('Delete')
  await page.clock.runFor(HOLD_TIME)
  await page.keyboard.up('Delete')
  await modal.getByText('Edit Flashcard').click()
  await page.keyboard.press('Delete')
  await page.clock.runFor(HOLD_TIME)
  await expect(modal).toBeVisible()
  expect(sent).toEqual([])

  await page.keyboard.down('Delete')
  await expect(modal).toBeHidden()
  await page.keyboard.up('Delete')
  await expect(page.getByText('This flashcard set has no flashcards yet')).toBeVisible()
  expect(sent).toHaveLength(1)
})

test('should be gone from the control panel too, and can be added again', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Pluto', 'Ceres'], S1: ['Mars', 'Venus'], S3: ['Earth'] })
  const modal = await editFromGallery(page, 'Mars')
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()
  await button(page, 'Leave the gallery').click()
  await expectStages(page, { 1: 1, 3: 1 })

  await button(page, 'Waiting Room').click()
  await page.getByText('Pluto', { exact: true }).click()
  await openEditor(page)
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()
  await expect(page.getByText('1 flashcard', { exact: true })).toBeVisible()
  await button(page, 'Leave the waiting room').click()

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectWaiting(page, 1)
    await expectStages(page, { 1: 1, 3: 1 })
  }
  const creation = await openNewFlashcard(page)
  await fillSides(creation, 'Earth', backSideOf('Earth'))
  await expect(creation.getByText(/^Echo detected/)).toBeVisible()
  await fillSides(creation, 'Mars', backSideOf('Mars'))
  await expect(creation.getByText(/^Echo detected/)).toBeHidden()
  await button(creation, 'Create').click()
  await expectWaiting(page, 2)
})

test('should forget what was typed, and not mark the next flashcard as wrong', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  const modal = await editFromGallery(page, 'Mars')
  await fillSides(modal, '', 'The red one')
  await button(modal, 'Save').click()
  await expect(marked(page, 'Front side')).toBeVisible()
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()

  await page.getByText('Venus', { exact: true }).click()
  await openEditor(page)
  await expect(input(modal, 'Front side')).toHaveValue('Venus')
  await expect(input(modal, 'Back side')).toHaveValue('Venus, back')
  await expect(marked(page, 'Front side')).toBeHidden()
  await expect(button(modal, 'Save')).toBeDisabled()
})

test('should remove a flashcard on vacation', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  const vacation = { status: 'SUSPENDED' }
  await expect(await api.post(`/api/flashcard-sets/${setId}/suspend`, { data: vacation })).toBeOK()
  const modal = await editFromGallery(page, 'Mars')
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()

  await openControlPanel(page)
  await expect(button(page, 'Day 🌴')).toBeVisible()
  await expectStages(page, { 1: 1 })
})

test('should show the next flashcard in a review, and not count the removed one', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus', 'Earth', 'Saturn']
  const setId = await createSet(api, 'Planets', { S1: names })
  await openLater(page, setId)
  await startReview(page)
  const answered = await answer(page, names, { count: 1 })
  const removed = await removeShown(page)
  const left = names.filter((it) => it !== removed && !answered.includes(it))
  await expect(page.getByText(removed, { exact: true })).toHaveCount(0)
  await leaveEarly(page)
  await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 2 })
  await button(page, 'Continue').click()

  await answer(page, left, { unknown: [left[0]] })
  await expectSummary(page, { Correct: 2, Incorrect: 1, Remaining: 0 })
  await finishReview(page)
  await expectNothingToReview(page)
  await expectStages(page, { 2: 2 })
})

test('should show the summary and stop the clock when the last one is removed in a review', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus']
  const setId = await createSet(api, 'Planets', { S1: names })
  await page.clock.install()
  await openLater(page, setId)
  await startReview(page)
  await page.clock.runFor(65_000)
  await answer(page, names, { count: 1 })
  await removeShown(page)

  await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 0 })
  await expectStopped(page, 'Elapsed', /01\s*MIN/)
  await finishReview(page)
  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectNothingToReview(page)
    await expectStreak(page, 1)
    await expectStages(page, { 2: 1 })
  }
})

test('should complete the day when the only flashcard is removed in a review', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await startReview(page)
  await removeShown(page)
  await expectSummary(page, { Correct: 0, Incorrect: 0, Remaining: 0 })
  await finishReview(page)
  await expectNothingToReview(page)
  await expectStreak(page, 1)
  await addFlashcard(page, 'Venus', 'The hot one')
  await expectWaiting(page, 1)
})

test('should not count a viewed flashcard that is removed in Outer Space', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus', 'Earth']
  await createSet(api, 'Planets', { SP: names })
  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await expect(button(page, 'Prev')).toBeDisabled()
  const first = await shownFront(page)
  await nextFlashcard(page)
  await button(page, 'Prev').click()
  await expect(page.getByRole('paragraph').first()).toHaveText(first)
  await removeShown(page)
  await expect(button(page, 'Prev')).toBeDisabled()
  await button(page, 'Finish review and leave').click()
  await expectSummary(page, { Viewed: 0, Remaining: 2 })

  await button(page, 'Continue').click()
  await button(page, 'Next').click()
  await expect(button(page, 'Prev')).toBeEnabled()
  await button(page, 'Next').click()
  await expectSummary(page, { Viewed: 2, Remaining: 0 })
  await finishReview(page)
  await expect(page.getByText(/^Could not/)).toHaveCount(0)
})

test('should only offer to finish when nothing is left in Outer Space', async ({ page, api }) => {
  await createSet(api, 'Planets', { SP: ['Mars'] })
  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await removeShown(page)
  await expectSummary(page, { Viewed: 0, Remaining: 0 })
  await expect(button(page, 'Continue')).toHaveCount(0)
  await finishReview(page)
  await expect(page.getByText('Void', { exact: true })).toBeVisible()
})

test('should go on without an error when the removed flashcard is not saved as viewed yet', async ({
  page,
  api,
}) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await createSet(api, 'Planets', { SP: ['Mars', 'Venus', 'Earth'] })
  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await page.route(VIEWS, async (route) => {
    await connected
    await route.continue()
  })
  const sending = page.waitForRequest(VIEWS)
  await nextFlashcard(page)
  await sending
  const second = await shownFront(page)
  await nextFlashcard(page)
  await shownFront(page)
  await button(page, 'Prev').click()
  await expect(page.getByRole('paragraph').first()).toHaveText(second)
  await removeShown(page)
  connect()
  await nextFlashcard(page)
  await expectSummary(page, { Viewed: 2, Remaining: 0 })
  await finishReview(page)
  await expect(page.getByText(/^Could not/)).toHaveCount(0)
})

test('should end the round when the last one is removed in a quiz, and repeat only the missed ones', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus']
  await createSet(api, 'Planets', { WR: names })
  await page.clock.install()
  await openControlPanel(page)
  await page.getByText('Start Quiz').click()
  const settings = dialog(page, 'Quiz Settings')
  await toggle(settings, 'Waiting Room').locator('..').click()
  await settings.getByRole('button', { name: /^Start/ }).click()
  const saved = page.waitForResponse(VIEWS)
  const [missed] = await answer(page, names, { count: 1, unknown: names })
  await saved
  await page.clock.runFor(65_000)
  await removeShown(page)
  await expect(page.getByText('Quiz Round 1')).toBeVisible()
  await expectSummary(page, { Correct: 0, Incorrect: 1, Remaining: 0 })
  await button(page, 'Exit Quiz').click()

  await page.getByText('Start Quiz').click()
  await button(settings, 'Continue').click()
  await expectSummary(page, { Correct: 0, Incorrect: 1, Remaining: 0 })
  await expectStopped(page, 'Round Time', /01\s*MIN/)

  await button(page, 'Next Round').click()
  await answer(page, [missed])
  await expect(page.getByText('Quiz Round 2')).toBeVisible()
  await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 0 })
  await button(page, 'Exit Quiz').click()
  await expectWaiting(page, 1)
})

test('should keep the window until a slow removal is done, and not skip the next flashcard', async ({
  page,
  api,
}) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  const names = ['Mars', 'Venus']
  const setId = await createSet(api, 'Planets', { S1: names })
  await openLater(page, setId)
  await startReview(page)
  const sent = removals(page)
  await page.route(FLASHCARD, async (route) => {
    await connected
    await route.continue()
  })
  const removed = await shownFront(page)
  const modal = await openEditor(page)
  await input(modal, 'Front side').fill('Pluto')
  await hold(button(modal, 'Remove'))
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await expect(button(modal, 'Save')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(modal).toBeVisible()
  connect()

  await expect(modal).toBeHidden()
  const [left] = names.filter((it) => it !== removed)
  await expectShown(page, [left, backSideOf(left)])
  await answer(page, [left])
  await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 0 })
  await expect(modal).toBeHidden()
  expect(sent).toHaveLength(1)
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['status of 404', 'ERR_INTERNET_DISCONNECTED', 'ERR_FAILED'] })

  test('should keep the flashcard without connection, and remove it when it is back', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
    const modal = await editFromGallery(page, 'Mars')
    await input(modal, 'Front side').fill('Pluto')
    await context.setOffline(true)
    await hold(button(modal, 'Remove'))
    await expectToast(page, 'Could not remove the flashcard', { timeout: 15_000 })
    await expect(input(modal, 'Front side')).toHaveValue('Pluto')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
    await expectShown(page, ['Mars', 'Mars, back'])

    await context.setOffline(false)
    await hold(button(await openEditor(page), 'Remove'))
    await expect(modal).toBeHidden()
    await expect(page.getByText('1 flashcard', { exact: true })).toBeVisible()
  })

  test('should remove the flashcard although the answer of the server got lost', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
    const sent = removals(page)
    const modal = await editFromGallery(page, 'Mars')
    await page.route(
      FLASHCARD,
      async (route) => {
        await route.fetch()
        await route.abort()
      },
      { times: 1 },
    )
    await hold(button(modal, 'Remove'))
    await expectToast(page, 'Success')
    await expect(modal).toBeHidden()
    await expect(page.getByText('1 flashcard', { exact: true })).toBeVisible()
    expect(sent).toHaveLength(2)
  })

  test('should remove a flashcard that is already removed in another tab, and go on with the review', async ({
    page,
    context,
    api,
  }) => {
    const names = ['Mars', 'Venus']
    const setId = await createSet(api, 'Planets', { S1: names })
    await openLater(page, setId)
    await startReview(page)
    const shown = await shownFront(page)
    const otherTab = await context.newPage()
    const otherModal = await editFromGallery(otherTab, shown)
    await hold(button(otherModal, 'Remove'))
    await expect(otherModal).toBeHidden()

    await removeShown(page)
    await expectToast(page, 'Success')
    await answer(page, names.filter((it) => it !== shown))
    await expectSummary(page, { Correct: 1, Incorrect: 0, Remaining: 0 })
    await finishReview(page)
    await expectStages(page, { 2: 1 })
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should remove the flashcard with a finger, but not when it slides off', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
    const sent = removals(page)
    await page.clock.install()
    await openFromGallery(page, 'Mars')
    const modal = dialog(page, 'Edit Flashcard')
    const finger = await newFinger(page)
    await button(page, 'Edit flashcard').first().tap()
    const place = await middleOf(button(modal, 'Remove'))
    await finger.down(place)
    await expect(modal.getByText('Hold…')).toBeVisible()
    await finger.move({ ...place, y: place.y - 80 })
    await page.clock.runFor(HOLD_TIME)
    await finger.up()
    await button(modal, 'Cancel').tap()
    await expect(modal).toBeHidden()
    expect(sent).toEqual([])

    await button(page, 'Edit flashcard').first().tap()
    await finger.down(await middleOf(button(modal, 'Remove')))
    await expect(modal).toBeHidden()
    await finger.up()
    await expect(page.getByText('1 flashcard', { exact: true })).toBeVisible()
    await expect(page.getByText('Mars', { exact: true })).toHaveCount(0)
  })
})

/** Checks a clock of the summary: what it shows, and that it doesn't run */
async function expectStopped(page: Page, name: string, time: RegExp) {
  const clock = page.getByText(name, { exact: true }).locator('..')
  await expect(clock).toHaveText(time)
  const text = await clock.innerText()
  await page.clock.runFor(5_000)
  expect(await clock.innerText()).toBe(text)
}

/** Goes to the next flashcard of Outer Space, and waits until the old one has left */
async function nextFlashcard(page: Page) {
  const frontSide = await shownFront(page)
  await button(page, 'Next').click()
  await expect(page.getByRole('paragraph').first()).not.toHaveText(frontSide)
}

function removals(page: Page) {
  const urls: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'DELETE' && FLASHCARD.test(request.url())) urls.push(request.url())
  })
  return urls
}

async function hold(remove: Locator) {
  await remove.click({ delay: HOLD_TIME })
}

/** Removes the flashcard that the review shows, and returns its front side */
async function removeShown(page: Page) {
  const frontSide = await shownFront(page)
  const modal = await openEditor(page)
  await expect(input(modal, 'Front side')).toHaveValue(frontSide)
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()
  return frontSide
}

async function shownFront(page: Page) {
  // clicks nothing, only waits until the flashcard has stopped moving
  await button(page, 'Edit flashcard').first().click({ trial: true })
  return page.getByRole('paragraph').first().innerText()
}
