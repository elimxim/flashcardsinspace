import { type APIRequestContext, expect, type Page } from '@playwright/test'
import { logIn, newEmail, PASSWORD } from './account.ts'
import { createSet } from './flashcards.ts'
import { button, expectToast, input, openFromMenu } from './ui.ts'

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

export async function expectFarewell(page: Page) {
  await expect(farewell(page)).toBeVisible()
}

export function farewell(page: Page) {
  return page.getByRole('heading', { name: 'Mission complete — you’re safely logged out' })
}

/** Logs in a new user, who has the set "Planets", and opens the page with the logout */
export async function openAsUser(page: Page, request: APIRequestContext) {
  const email = newEmail()
  await logIn(request, email)
  await createSet(request, 'Planets')
  await page.goto('/login')
  await submitLogin(page, email)
  await expect(page.getByText('Planets').first()).toBeVisible()
  await openFromMenu(page, 'User')
  await expect(button(page, 'Logout')).toBeVisible()
  return email
}

/** Without a reload, so the page still has everything it remembers */
export async function logInAsNextUser(page: Page) {
  const email = newEmail()
  const device = await page.context().browser()!.newContext({ baseURL: new URL(page.url()).origin })
  await logIn(device.request, email)
  await device.close()
  await openFromMenu(page, 'User')
  await submitLogin(page, email)
}

export async function expectNoSets(page: Page) {
  await expect(page.getByText('No flashcard sets yet.')).toBeVisible()
  await expect(page.getByText('Planets')).toHaveCount(0)
}

export async function expectLoginPage(page: Page) {
  await expect(button(page, 'Log in')).toBeVisible()
  await expect(input(page, 'Email')).toHaveValue('')
}

export async function enterCode(page: Page, code: string) {
  for (const digit of code) await button(page, digit).click()
}
