import type { Page } from '@playwright/test'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, input } from '../../../helpers/ui.ts'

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

async function openFlashcard(page: Page, frontSide: string) {
  await page.goto('/flashcards-gallery')
  await page.getByText(frontSide, { exact: true }).click()
  await button(page, 'Edit flashcard').first().click()
  const modal = dialog(page, 'Edit Flashcard')
  await expect(modal).toBeVisible()
  return modal
}
