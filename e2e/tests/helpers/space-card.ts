import type { Page } from '@playwright/test'
import { expect } from './test.ts'
import { button, dialog } from './ui.ts'

export async function openFromGallery(page: Page, text: string) {
  await page.goto('/flashcards-gallery')
  await page.getByText(text).click()
  await expect(button(page, 'Edit flashcard').first()).toBeVisible()
}

/** A side of the open flashcard: both of them are on the page */
export function shownSide(page: Page, text: string) {
  return page.getByRole('paragraph').filter({ hasText: text })
}

/** Checks both sides of the open flashcard, the front one first */
export async function expectShown(page: Page, sides: [front: string, back: string]) {
  await expect(page.getByRole('paragraph')).toHaveText(sides)
}

export async function openEditor(page: Page) {
  await button(page, 'Edit flashcard').first().click()
  const modal = dialog(page, 'Edit Flashcard')
  await expect(modal).toBeVisible()
  return modal
}

export async function editFromGallery(page: Page, text: string) {
  await openFromGallery(page, text)
  return openEditor(page)
}
