import type { Page } from '@playwright/test'
import { backSideOf } from './flashcards.ts'
import { expect } from './test.ts'
import { button } from './ui.ts'

export async function startReview(page: Page) {
  await button(page, 'Start Review').click()
  await expect(button(page, 'Know')).toBeVisible()
}

/** Answers the flashcards in the order they come: "Know" to all but the given ones. Returns the answered ones. */
export async function answer(page: Page, frontSides: string[], { count = frontSides.length, unknown = [] as string[] } = {}) {
  const left = [...frontSides]
  for (let i = 0; i < count; i++) {
    const frontSide = await shownFlashcard(page, left)
    left.splice(left.indexOf(frontSide), 1)
    await page.getByText(frontSide, { exact: true }).click()
    await expect(page.getByText(backSideOf(frontSide), { exact: true })).toBeVisible()
    await button(page, unknown.includes(frontSide) ? "Don't know" : 'Know').click()
    await expect(page.getByText(backSideOf(frontSide), { exact: true })).toBeHidden()
  }
  return frontSides.filter((it) => !left.includes(it))
}

async function shownFlashcard(page: Page, frontSides: string[]) {
  const shown = frontSides.map((it) => page.getByText(it, { exact: true }))
  await expect(shown.reduce((all, it) => all.or(it))).toBeVisible()
  for (const [i, locator] of shown.entries()) {
    if (await locator.isVisible()) return frontSides[i]
  }
  throw new Error('No flashcard is shown')
}

export async function finishReview(page: Page) {
  await button(page, 'Finish Review').click()
  await expect(page.getByText('Learning Stages')).toBeVisible()
}

/** Checks the numbers next to the chart, like { Correct: 2, Incorrect: 1 } */
export async function expectSummary(page: Page, expected: Record<string, number>) {
  for (const [legend, count] of Object.entries(expected)) {
    await expect(page.getByText(new RegExp(`^${legend}: ${count} \\(`))).toBeVisible()
  }
}

export async function leaveEarly(page: Page) {
  await button(page, 'Finish review and leave').click()
  await expect(button(page, 'Finish Review')).toBeVisible()
}
