import type { Locator, Page } from '@playwright/test'

export function input(parent: Page | Locator, name: string) {
  return parent.getByRole('textbox', { name, exact: true })
}

export function button(parent: Page | Locator, name: string) {
  return parent.getByRole('button', { name, exact: true })
}

export function dialog(page: Page, title: string) {
  return page.getByRole('dialog', { name: title, exact: true })
}

export async function pickLanguage(parent: Page | Locator, language = 'English') {
  await input(parent, 'Language').click()
  await parent.getByText(language, { exact: true }).click()
}
