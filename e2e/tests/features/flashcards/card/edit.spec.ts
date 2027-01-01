import type { Page } from '@playwright/test'
import { choosePicture, fillSides, refuseOnce, type Side, sideGroup } from '../../../helpers/card-editor.ts'
import { openControlPanel, openLater } from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import { answer, expectSummary, finishReview, startReview } from '../../../helpers/review.ts'
import { expectShown, openEditor, openFromGallery } from '../../../helpers/space-card.ts'
import { expect, test } from '../../../helpers/test.ts'
import {
  button,
  dialog,
  expectToast,
  input,
  marked,
  sentTo,
  swipeDown,
} from '../../../helpers/ui.ts'

const TEXT_UPDATE = /\/flashcards\/\d+$/

test('should change both sides in the gallery', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  const modal = await openFlashcard(page, 'Mars')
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

  const modal = await openFlashcard(page, 'Mars')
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
  const modal = await openFlashcard(page, 'Mars')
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
  const modal = await openFlashcard(page, 'Mars')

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
  const modal = await openFlashcard(page, 'Mars')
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

test('should not take over a slow picture of another flashcard', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await addPicture(page, 'Mars', 'Back side')
  const uploads = sentTo(page, '/picture', 'POST')
  const loadPictures = await holdPictures(page)
  const modal = await openFlashcard(page, 'Mars')
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await page.keyboard.press('Escape')
  await page.getByText('Venus', { exact: true }).click()
  await openEditor(page)
  await loadPictures()

  await input(modal, 'Front side').fill('Earth')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectShown(page, ['Earth', backSideOf('Venus')])
  expect(uploads).toEqual([])
})

test('should keep a new picture that was chosen before the old one is loaded', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await addPicture(page, 'Mars', 'Back side')
  const uploads = sentTo(page, '/picture', 'POST')
  const loadPictures = await holdPictures(page)
  const modal = await openFlashcard(page, 'Mars')
  await choosePicture(page, modal, 'Back side')
  await loadPictures()

  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  expect(uploads).toHaveLength(1)
})

test('should change only the edited side, and keep the change of another tab', async ({
  page,
  context,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await openFlashcard(page, 'Mars')
  const otherTab = await context.newPage()
  const otherModal = await openFlashcard(otherTab, 'Mars')
  await input(otherModal, 'Back side').fill('The red one')
  await button(otherModal, 'Save').click()
  await expect(otherModal).toBeHidden()

  await input(modal, 'Front side').fill('Venus')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()

  await page.reload()
  await openFlashcard(page, 'Venus')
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
    const modal = await openFlashcard(page, 'Mars')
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
    const modal = await openFlashcard(page, 'Mars')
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
    const modal = await openFlashcard(page, 'Mars')
    const otherTab = await context.newPage()
    const otherModal = await openFlashcard(otherTab, 'Mars')
    await button(otherModal, 'Remove').click({ delay: 1_500 })
    await expect(otherModal).toBeHidden()

    await input(modal, 'Front side').fill('Venus')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard')
    await expect(input(modal, 'Front side')).toHaveValue('Venus')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
  })

  test('should keep the old text when the picture that replaces it could not be uploaded', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await openFlashcard(page, 'Mars')
    await refuseOnce(page, 'picture', 'FRONT')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the picture')
    await button(modal, 'Cancel').click()
    await openFlashcard(page, 'Mars')

    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await page.goto('/flashcards-gallery')
    await expect(page.getByRole('img', { name: 'Picture' })).toBeVisible()
    await expect(page.getByText('Mars', { exact: true })).toHaveCount(0)
  })

  test('should keep the picture when the text that replaces it could not be saved', async ({
    page,
    api,
  }) => {
    const picture = page.getByRole('img', { name: 'Picture' })
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await openFlashcard(page, 'Mars')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()

    await page.goto('/flashcards-gallery')
    await picture.click()
    await button(page, 'Edit flashcard').first().click()
    await button(sideGroup(modal, 'Front side'), 'Picture options').click()
    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await input(modal, 'Front side').fill('Venus')
    await page.route(
      TEXT_UPDATE,
      (route) => route.fulfill({ status: 400, json: {} }),
      { times: 1 },
    )
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard')
    await page.goto('/flashcards-gallery')
    await expect(picture).toBeVisible()
  })

  test('should not keep a new picture that was removed before the next try', async ({
    page,
    api,
  }) => {
    const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await openFlashcard(page, 'Mars')
    await page.route('**/picture', async (route) => {
      await connected
      await route.continue()
    })
    await refuseOnce(page, 'picture', 'BACK')
    await choosePicture(page, modal, 'Front side')
    await choosePicture(page, modal, 'Back side')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the picture')
    // the other picture is still on its way
    await expect(button(modal, 'Cancel')).toBeDisabled()
    await page.keyboard.press('Escape')
    await expect(modal).toBeVisible()
    connect()

    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()

    await page.goto('/flashcards-gallery')
    await expect(page.getByText('Mars', { exact: true })).toBeVisible()
    await expect(page.getByRole('img', { name: 'Mars' })).toHaveCount(0)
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

async function openFlashcard(page: Page, frontSide: string) {
  await openFromGallery(page, frontSide)
  return openEditor(page)
}

/** Checks what the open flashcard says about its reviews, on both sides */
async function expectProgress(page: Page, stage: string, viewedTimes: number) {
  await expect(page.getByRole('group', { name: 'Learning Stage' })).toHaveText([stage, stage])
  const times = `${viewedTimes}`
  await expect(page.getByRole('group', { name: 'Viewed Times' })).toHaveText([times, times])
}

async function addPicture(page: Page, frontSide: string, side: Side) {
  const modal = await openFlashcard(page, frontSide)
  await choosePicture(page, modal, side)
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
}

/** Pictures are loaded only when the returned function is called */
async function holdPictures(page: Page) {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  const loading: Promise<void>[] = []
  await page.route('**/picture?side=*', (route) => {
    const load = async () => {
      const response = await route.fetch()
      await connected
      await route.fulfill({ response })
    }
    // a picture that isn't needed any more can't be delivered
    loading.push(load().catch(() => {}))
  })
  return async () => {
    connect()
    await Promise.all(loading)
  }
}
