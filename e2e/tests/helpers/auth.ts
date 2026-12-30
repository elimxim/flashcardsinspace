import type { Page } from '@playwright/test'
import { PASSWORD } from './account.ts'
import { button, expectToast, input } from './ui.ts'

export async function submitLogin(page: Page, email: string) {
  await input(page, 'Email').fill(email)
  await input(page, 'Password').fill(PASSWORD)
  await button(page, 'Log in').click()
}

/** The same for a wrong password and an unknown email */
export async function expectLoginRefused(page: Page) {
  await expectToast(
    page,
    "Just kidding, we just don't recognize you. Please check your credentials or sign up to join the fleet.",
  )
}

export async function enterCode(page: Page, code: string) {
  for (const digit of code) await button(page, digit).click()
}
