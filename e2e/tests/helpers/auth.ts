import type { Page } from '@playwright/test'
import { PASSWORD } from './account.ts'
import { button, input } from './ui.ts'

export async function submitLogin(page: Page, email: string) {
  await input(page, 'Email').fill(email)
  await input(page, 'Password').fill(PASSWORD)
  await button(page, 'Log in').click()
}

export async function enterCode(page: Page, code: string) {
  for (const digit of code) await button(page, digit).click()
}
