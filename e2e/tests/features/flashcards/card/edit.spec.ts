import type { Page } from '@playwright/test'
import { choosePicture, refuseOnce, sideGroup } from '../../../helpers/card-editor.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, expectToast, input } from '../../../helpers/ui.ts'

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
  test.use({ allowedErrors: ['status of 400'] })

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
      /\/flashcards\/\d+$/,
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

async function openFlashcard(page: Page, frontSide: string) {
  await page.goto('/flashcards-gallery')
  await page.getByText(frontSide, { exact: true }).click()
  await button(page, 'Edit flashcard').first().click()
  const modal = dialog(page, 'Edit Flashcard')
  await expect(modal).toBeVisible()
  return modal
}
