import type { Page } from '@playwright/test'
import { choosePicture, fillSides, refuseOnce, type Side, sideGroup } from '../../../helpers/card-editor.ts'
import {
  addFlashcard,
  expectWaiting,
  openControlPanel,
  openNewFlashcard,
} from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import {
  editFromGallery,
  expectShown,
  openEditor,
  openFromGallery,
  shownSide,
} from '../../../helpers/space-card.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, expectToast, input, sentTo } from '../../../helpers/ui.ts'

test('should not take over a slow picture of another flashcard', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await addPicture(page, 'Mars', 'Back side')
  const uploads = sentTo(page, '/picture', 'POST')
  const loadPictures = await holdPictures(page)
  const modal = await editFromGallery(page, 'Mars')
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
  const modal = await editFromGallery(page, 'Mars')
  await choosePicture(page, modal, 'Back side')
  await loadPictures()

  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  expect(uploads).toHaveLength(1)
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['status of 400', 'status of 404', 'ERR_FAILED'] })

  test('should add the flashcard only when its picture is uploaded', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'FRONT')
    const modal = await openNewFlashcard(page)
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Back side').fill('The red one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await expect(button(modal, 'Create')).toBeEnabled()
    await expectWaiting(page, 0)

    await input(modal, 'Back side').fill('The dusty one')
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
    await page.reload()
    await expectWaiting(page, 1)
    await button(page, 'Gallery').click()
    await page.getByRole('img', { name: 'Picture' }).click()
    await expect(shownSide(page, 'The dusty one')).toHaveCount(1)
  })

  test('should add nothing when the window is closed after a picture failed to upload', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'FRONT')
    const modal = await openNewFlashcard(page)
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Back side').fill('The red one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 0)

    await addFlashcard(page, 'Venus', 'The bright one')
    await page.reload()
    await expectWaiting(page, 1)
    await button(page, 'Gallery').click()
    await expect(page.getByText('Venus', { exact: true })).toBeVisible()
    await expect(page.getByText('The red one')).toHaveCount(0)
  })

  test('should upload again only what is missing, and not keep a picture that was removed meanwhile', async ({
    page,
    api,
  }) => {
    const sent = sentTo(page, '/picture', 'POST')
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'BACK')
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await choosePicture(page, modal, 'Front side')
    await choosePicture(page, modal, 'Back side')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await expect(button(modal, 'Create')).toBeEnabled()
    expect(sent).toHaveLength(2)

    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    expect(sent).toHaveLength(3)

    // the tile shows a text only when its front side has no picture
    await openFromGallery(page, 'Mars')
    await expect(button(page, 'Open picture')).toHaveCount(1)
  })

  test('should keep the old text when the picture that replaces it could not be uploaded', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await refuseOnce(page, 'picture', 'FRONT')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the picture')
    await button(modal, 'Cancel').click()
    await editFromGallery(page, 'Mars')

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
    const modal = await editFromGallery(page, 'Mars')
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
      /\/flashcards\/\d+$/,
      (route) => route.fulfill({ status: 400, json: {} }),
      { times: 1 },
    )
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard')
    await page.goto('/flashcards-gallery')
    await expect(picture).toBeVisible()
  })

  test('should remove the picture although the answer of the server got lost', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await addPicture(page, 'Mars', 'Back side')
    const modal = await editFromGallery(page, 'Mars')
    const back = sideGroup(modal, 'Back side')
    await button(back, 'Picture options').click()
    await button(back, 'Remove the picture').click()
    let sent = 0
    await page.route(/\/picture\/\d+$/, async (route) => {
      sent++
      if (sent > 1) return route.fallback()
      await route.fetch()
      await route.abort()
    })
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await expect(page.getByText(/^Could not/)).toHaveCount(0)
    expect(sent).toBe(2)

    await openFromGallery(page, 'Mars')
    await expectShown(page, ['Mars', backSideOf('Mars')])
    await expect(button(page, 'Open picture')).toHaveCount(0)
  })

  test('should not keep a new picture that was removed before the next try', async ({
    page,
    api,
  }) => {
    const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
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

async function addPicture(page: Page, frontSide: string, side: Side) {
  const modal = await editFromGallery(page, frontSide)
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
