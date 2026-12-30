import { expect, type Locator, type Page } from '@playwright/test'

export function input(parent: Page | Locator, name: string) {
  return parent.getByRole('textbox', { name, exact: true })
}

export function button(parent: Page | Locator, name: string) {
  return parent.getByRole('button', { name, exact: true })
}

export function dialog(page: Page, title: string) {
  return page.getByRole('dialog', { name: title, exact: true })
}

export function menuItem(page: Page, name: string) {
  return page.getByRole('navigation').getByRole('button', { name, exact: true })
}

export async function openFromMenu(page: Page, name: string) {
  await menuItem(page, name).click()
}

/** An invalid field gets an exclamation mark */
export function marked(page: Page, field: string) {
  return page.getByText(`${field}!`, { exact: true })
}

export async function pickLanguage(parent: Page | Locator, language = 'English') {
  await input(parent, 'Language').click()
  await parent.getByText(language, { exact: true }).click()
}

/** Without connection the app tries for some seconds before it shows the error, so it needs a longer timeout */
export async function expectToast(page: Page, title: string, { timeout = 5_000 } = {}) {
  // the page and the app show the same toast, one on top of the other
  await expect(page.getByText(title, { exact: true }).last()).toBeVisible({ timeout })
}

/** Collects the requests that the page sends to `path` from now on */
export function sentTo(page: Page, path: string) {
  const urls: string[] = []
  page.on('request', (request) => {
    if (request.url().endsWith(path)) urls.push(request.url())
  })
  return urls
}
