import type { Page } from '@playwright/test'
import { fillSides } from '../../../helpers/card-editor.ts'
import { openControlPanel, openLater } from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import { answer, expectSummary, finishReview, startReview } from '../../../helpers/review.ts'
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
  swipeDown,
} from '../../../helpers/ui.ts'

const TEXT_UPDATE = /\/flashcards\/\d+$/

test('should change both sides in the gallery', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  const modal = await editFromGallery(page, 'Mars')
  await fillSides(modal, 'Earth', 'The blue one')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectShown(page, ['Earth', 'The blue one'])
  await page.keyboard.press('Escape')
  await expect(page.getByRole('paragraph')).toHaveCount(0)

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expect(page.getByText('Earth', { exact: true })).toBeVisible()
    await expect(page.getByText('Venus', { exact: true })).toBeVisible()
    await expect(page.getByText('Mars', { exact: true })).toHaveCount(0)
  }
  await page.getByText('Earth', { exact: true }).click()
  await expectShown(page, ['Earth', 'The blue one'])
})

test('should keep the stage and the viewed times', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await startReview(page)
  await answer(page, ['Mars'])
  await finishReview(page)

  const modal = await editFromGallery(page, 'Mars')
  await expectProgress(page, 'Stage 2', 1)
  await input(modal, 'Front side').fill('Venus')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectProgress(page, 'Stage 2', 1)

  await openFromGallery(page, 'Venus')
  await expectProgress(page, 'Stage 2', 1)
})

test('should save only when something has changed', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')
  await expect(button(modal, 'Save')).toBeDisabled()

  for (const side of ['Front side', 'Back side'] as const) {
    const text = await input(modal, side).inputValue()
    await input(modal, side).fill('Venus')
    await expect(button(modal, 'Save')).toBeEnabled()
    await input(modal, side).fill(text)
    await expect(button(modal, 'Save')).toBeDisabled()
  }
  await input(modal, 'Front side').press('Control+Enter')
  await expect(modal).toBeVisible()
})

test('should refuse an empty and a too long side until they are changed', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')

  for (const side of ['Front side', 'Back side'] as const) {
    for (const text of ['', ' \n ', 'x'.repeat(513)]) {
      await input(modal, side).fill(text)
      await button(modal, 'Save').click()
      await expect(page.getByText(/^(Front|Back) side!$/)).toHaveText(`${side}!`)
      await expect(button(modal, 'Save')).toBeDisabled()

      await input(modal, side).fill('x'.repeat(512))
      await expect(marked(page, side)).toBeHidden()
      await expect(button(modal, 'Save')).toBeEnabled()
    }
  }
  await button(modal, 'Cancel').click()
  await openFromGallery(page, 'Mars')
  await expectShown(page, ['Mars', 'Mars, back'])
})

test('should change nothing when the window is closed, and forget what was typed', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await openFromGallery(page, 'Mars')
  const modal = dialog(page, 'Edit Flashcard')
  const ways = [
    () => button(modal, 'Cancel').click(),
    () => button(modal, 'Close').click(),
    () => page.keyboard.press('Escape'),
    () => button(modal, 'Cancel').press('Enter'),
  ]

  for (const close of ways) {
    await openEditor(page)
    await expect(input(modal, 'Front side')).toHaveValue('Mars')
    await expect(input(modal, 'Back side')).toHaveValue('Mars, back')
    await expect(page.getByText(/^(Front|Back) side!$/)).toHaveCount(0)
    await fillSides(modal, 'Venus', '')
    await button(modal, 'Save').click()
    await expect(marked(page, 'Back side')).toBeVisible()
    await close()
    await expect(modal).toBeHidden()
    await expectShown(page, ['Mars', 'Mars, back'])
  }
  await openFromGallery(page, 'Mars')
  await expectShown(page, ['Mars', 'Mars, back'])
})

test('should show the new text at once in a review, and keep it after the answer', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S2: ['Mars'] })
  await openLater(page, setId, 3)
  await startReview(page)
  const modal = await openEditor(page)
  await fillSides(modal, 'Venus', backSideOf('Venus'))
  await input(modal, 'Back side').press('Control+Enter')
  await expect(modal).toBeHidden()
  await expectShown(page, ['Venus', backSideOf('Venus')])
  await answer(page, ['Venus'])
  await expectSummary(page, { Correct: 1, Incorrect: 0 })
  await finishReview(page)

  await button(page, 'Gallery').click()
  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await page.getByText('Venus', { exact: true }).click()
    await expectShown(page, ['Venus', backSideOf('Venus')])
    await expectProgress(page, 'Stage 3', 1)
  }
})

test('should not answer or leave the review with the keys pressed in the window', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await startReview(page)
  const modal = await openEditor(page)
  await input(modal, 'Front side').focus()
  for (const key of ['ArrowLeft', 'ArrowRight', 'Space', 'ArrowUp', 'Escape']) {
    await page.keyboard.press(key)
  }
  await expect(modal).toBeHidden()

  await answer(page, ['Mars'])
  await expectSummary(page, { Correct: 1, Incorrect: 0 })
})

test('should keep the text when the user looks something up in another browser tab during a review', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await startReview(page)
  const modal = await openEditor(page)
  await input(modal, 'Front side').fill('Venus')
  // the browser tells this only when a real tab is switched
  await page.evaluate(() => {
    Object.defineProperty(document, 'visibilityState', { value: 'hidden', configurable: true })
    document.dispatchEvent(new Event('visibilitychange'))
  })
  await expect(button(page, 'Continue')).toBeVisible()
  await expect(input(modal, 'Front side')).toHaveValue('Venus')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await button(page, 'Continue').click()
  await expectShown(page, ['Venus', 'Mars, back'])
})

test('should not open for a flashcard that is already leaving', async ({ page, api }) => {
  const names = ['Mars', 'Venus']
  const setId = await createSet(api, 'Planets', { S1: names })
  await page.clock.install()
  await openLater(page, setId)
  await startReview(page)
  const edit = button(page, 'Edit flashcard').first()
  // clicks nothing, only waits until the flashcard has stopped moving
  await edit.click({ trial: true })
  const { x, y, width, height } = (await edit.boundingBox())!
  const leaving = await page.getByRole('paragraph').first().innerText()
  const next = names.find((it) => it !== leaving)!
  // it stays where it is until the time goes on
  await page.clock.pauseAt(Date.now() + 60_000)
  await page.keyboard.press('ArrowRight')
  await page.mouse.click(x + width / 2, y + height / 2)
  await page.clock.resume()

  await expectShown(page, [next, backSideOf(next)])
  await expect(dialog(page, 'Edit Flashcard')).toBeHidden()
  await openEditor(page)
})

test('should edit the right sides when the back side is shown first, and keep them on the way back', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus']
  await createSet(api, 'Planets', { SP: names })
  await openControlPanel(page)
  const enter = button(page, 'Enter Outer Space')
  await enter.click({ delay: 1_000 })
  await enter.click()
  const modal = await openEditor(page)
  const frontSide = await input(modal, 'Front side').inputValue()
  const other = names.find((it) => it !== frontSide)!
  await expect(input(modal, 'Back side')).toHaveValue(backSideOf(frontSide))
  await input(modal, 'Back side').fill('The new one')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectShown(page, ['The new one', frontSide])

  await button(page, 'Next').click()
  await expectShown(page, [backSideOf(other), other])
  await button(page, 'Prev').click()
  await expectShown(page, ['The new one', frontSide])
})

test('should keep the window until a slow save is done, and save once', async ({ page, api }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  let sent = 0
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')
  await page.route(TEXT_UPDATE, async (route) => {
    sent++
    await connected
    await route.continue()
  })
  await input(modal, 'Front side').fill('Venus')
  await button(modal, 'Save').dblclick()
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(modal).toBeVisible()
  connect()

  await expect(modal).toBeHidden()
  await expectShown(page, ['Venus', 'Mars, back'])
  expect(sent).toBe(1)
})

test('should change only the edited side, and keep the change of another tab', async ({
  page,
  context,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')
  const otherTab = await context.newPage()
  const otherModal = await editFromGallery(otherTab, 'Mars')
  await input(otherModal, 'Back side').fill('The red one')
  await button(otherModal, 'Save').click()
  await expect(otherModal).toBeHidden()

  await input(modal, 'Front side').fill('Venus')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()

  await page.reload()
  await editFromGallery(page, 'Venus')
  await expect(input(modal, 'Back side')).toHaveValue('The red one')
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['status of 40', 'ERR_INTERNET_DISCONNECTED', 'ERR_FAILED'] })

  test('should keep the text without connection, and save it when it is back', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await input(modal, 'Front side').fill('Venus')
    await context.setOffline(true)
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard', { timeout: 15_000 })
    await expect(input(modal, 'Front side')).toHaveValue('Venus')
    await expectShown(page, ['Mars', 'Mars, back'])

    await context.setOffline(false)
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await openFromGallery(page, 'Venus')
    await expectShown(page, ['Venus', 'Mars, back'])
  })

  test('should save the text when the answer of the server gets lost', async ({ page, api }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await page.route(
      TEXT_UPDATE,
      async (route) => {
        await route.fetch()
        await route.abort()
      },
      { times: 1 },
    )
    await input(modal, 'Front side').fill('Venus')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await expect(page.getByRole('alert')).toHaveCount(0)
    await openFromGallery(page, 'Venus')
  })

  test('should show an error when the flashcard was removed in another tab', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    const otherTab = await context.newPage()
    const otherModal = await editFromGallery(otherTab, 'Mars')
    await button(otherModal, 'Remove').click({ delay: 1_500 })
    await expect(otherModal).toBeHidden()

    await input(modal, 'Front side').fill('Venus')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard')
    await expect(input(modal, 'Front side')).toHaveValue('Venus')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should change a flashcard with taps, but not when the window is swiped down', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await page.goto('/flashcards-gallery')
    await page.getByText('Mars', { exact: true }).tap()
    await button(page, 'Edit flashcard').first().tap()
    const modal = dialog(page, 'Edit Flashcard')
    await input(modal, 'Front side').fill('Venus')
    await swipeDown(page, modal)
    await expect(modal).toBeHidden()
    await expectShown(page, ['Mars', 'Mars, back'])

    await button(page, 'Edit flashcard').first().tap()
    await expect(input(modal, 'Front side')).toHaveValue('Mars')
    await input(modal, 'Front side').fill('Earth')
    await button(modal, 'Save').tap()
    await expect(modal).toBeHidden()
    await openFromGallery(page, 'Earth')
    await expectShown(page, ['Earth', 'Mars, back'])
  })
})

/** Checks what the open flashcard says about its reviews, on both sides */
async function expectProgress(page: Page, stage: string, viewedTimes: number) {
  await expect(page.getByRole('group', { name: 'Learning Stage' })).toHaveText([stage, stage])
  const times = `${viewedTimes}`
  await expect(page.getByRole('group', { name: 'Viewed Times' })).toHaveText([times, times])
}
