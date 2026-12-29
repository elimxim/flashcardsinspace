import type { Page } from '@playwright/test'
import { expect } from './test.ts'
import { button } from './ui.ts'

/** Opens the Waiting Room, moves all its flashcards to S1 and leaves it */
export async function launchAll(page: Page) {
  await button(page, 'Waiting Room').click()
  await button(page, 'Filters').click()
  await page.getByRole('button', { name: 'Move to S1' }).click()
  await page.getByRole('slider', { name: 'Slide to launch' }).hover()
  await page.mouse.down()
  await page.mouse.move(page.viewportSize()!.width, 0)
  await page.mouse.up()
  await expect(page.getByText('No flashcards are waiting')).toBeVisible()
  await button(page, 'Leave the waiting room').click()
}
