import type { Locator, Page } from '@playwright/test'
import { fillSides } from './card-editor.ts'
import { daysPassed } from './e2e-api.ts'
import { button, dialog, input, pickLanguage } from './ui.ts'
import { expect } from './test.ts'

export async function openControlPanel(page: Page) {
  await page.goto('/control-panel')
  await expect(page.getByText('Learning Stages')).toBeVisible()
}

/** Opens the set `days` later */
export async function openLater(page: Page, setId: number, days = 1) {
  await daysPassed(page.request, setId, days)
  await openControlPanel(page)
}

export async function addFlashcard(page: Page, front: string, back: string) {
  const modal = await openNewFlashcard(page)
  await fillSides(modal, front, back)
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
}

export async function openNewFlashcard(page: Page) {
  await button(page, 'Add Flashcard').click()
  const modal = dialog(page, 'New Flashcard')
  await expect(modal).toBeVisible()
  return modal
}

/** Checks the number on the Waiting Room widget */
export async function expectWaiting(page: Page, count: number) {
  const widget = page.getByRole('group', { name: 'Waiting Room' })
  await expect(widget).toHaveText(new RegExp(`Waiting\\s*Room\\s*${count}$`))
}

export async function createFlashcardSet(page: Page, name: string) {
  // the planet itself is a drawing, and this is its button for the keyboard
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await fillNewSet(modal, name)
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
}

export function newSetWindow(page: Page) {
  return dialog(page, 'New Flashcard Set')
}

export async function fillNewSet(modal: Locator, name: string, language?: string) {
  await input(modal, 'Name').fill(name)
  await pickLanguage(modal, language)
}

/** Opens the sidebar and returns it */
export async function openSidebar(page: Page) {
  await button(page, 'Flashcard sets').click()
  const sidebar = page.getByRole('complementary', { name: 'Flashcard sets' })
  await expect(button(sidebar, 'New flashcard set')).toBeVisible()
  return sidebar
}

export function setCard(page: Page, name: string) {
  return page.getByRole('complementary').getByRole('button', { name: new RegExp(`^${name}\\b`) })
}

/** Checks the cards of the sidebar, in this order */
export async function expectSets(sidebar: Locator, names: string[]) {
  const cards = sidebar.getByRole('button').filter({ hasText: /English|German/ })
  await expect(cards).toHaveText(names.map((name) => new RegExp(`^\\s*${name}\\s*(English|German)`)))
}

/** Checks which set is open, by the title */
export async function expectOpen(page: Page, name: string) {
  await expect(page.getByRole('heading', { name, exact: true })).toBeVisible()
}

export async function openSetSettings(page: Page) {
  await button(page, 'Edit Flashcard Set').click()
  const modal = setSettings(page)
  await expect(modal).toBeVisible()
  return modal
}

export function setSettings(page: Page) {
  return dialog(page, 'Flashcard Set Settings')
}

/** Checks the learning stages widget: a stage that is not given has no flashcards */
export async function expectStages(page: Page, expected: Record<number, number>) {
  const widget = page.getByText('Learning Stages').locator('..')
  for (let stage = 1; stage <= 7; stage++) {
    const column = widget.getByText(`Stage ${stage}`, { exact: true }).locator('..')
    await expect(column).toHaveText(new RegExp(`Stage ${stage}\\s*${expected[stage] ?? 0}$`))
  }
}

export async function expectStreak(page: Page, days: number) {
  const widget = page.getByText('Day Streak', { exact: true }).locator('..')
  await expect(widget).toHaveText(new RegExp(`^\\s*${days}\\s*Day Streak`))
}

export async function expectNothingToReview(page: Page) {
  await expect(button(page, 'Start Review')).toBeDisabled()
}
