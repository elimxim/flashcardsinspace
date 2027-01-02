import type { Page } from '@playwright/test'
import { expect } from './test.ts'
import { button, slide } from './ui.ts'

/** Opens the Waiting Room, moves all its flashcards to S1 and leaves it */
export async function launchAll(page: Page) {
  await button(page, 'Waiting Room').click()
  await button(page, 'Filters').click()
  await page.getByRole('button', { name: 'Move to S1' }).click()
  await slide(page, 'Slide to launch')
  await expect(page.getByText('No flashcards are waiting')).toBeVisible()
  await button(page, 'Leave the waiting room').click()
}
