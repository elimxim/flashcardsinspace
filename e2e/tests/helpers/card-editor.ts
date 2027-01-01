import type { Locator, Page } from '@playwright/test'
import { expect } from './test.ts'
import { button, input } from './ui.ts'

export type Side = 'Front side' | 'Back side'

export async function fillSides(modal: Locator, front: string, back: string) {
  await input(modal, 'Front side').fill(front)
  await input(modal, 'Back side').fill(back)
}

export function sideGroup(modal: Locator, side: Side) {
  return modal.getByRole('group', { name: side })
}

/** Takes a screenshot of the page as the picture */
export async function choosePicture(page: Page, modal: Locator, side: Side) {
  const group = sideGroup(modal, side)
  await button(group, 'Picture options').click()
  const chooser = page.waitForEvent('filechooser')
  await button(group, 'Choose a picture').click()
  await (await chooser).setFiles({
    name: 'picture.png',
    mimeType: 'image/png',
    buffer: await page.screenshot(),
  })
  await expect(button(group, 'View the picture')).toBeEnabled()
}
