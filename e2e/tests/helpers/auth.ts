import { type APIRequestContext, expect, type Page } from '@playwright/test'
import { logIn, newEmail, PASSWORD } from './account.ts'
import { lastCodeFor } from './e2e-api.ts'
import { createSet } from './flashcards.ts'
import { button, expectToast, input, openFromMenu } from './ui.ts'

export async function submitLogin(page: Page, email: string, password = PASSWORD) {
  await input(page, 'Email').fill(email)
  await input(page, 'Password').fill(password)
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
  // the last requests for the set: one that is still on its way would notice an expired login before the test
  const loaded = ['audios', 'pictures'].map((it) =>
    page.waitForResponse((response) => response.url().endsWith(`/${it}/metadata`)),
  )
  await submitLogin(page, email)
  await expectPlanets(page)
  await Promise.all(loaded)
  await openFromMenu(page, 'User')
  await expect(button(page, 'Log out')).toBeVisible()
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

/** The set of `openAsUser` is open; its name in the closed sidebar doesn't count */
export async function expectPlanets(page: Page) {
  await expect(page.getByText('Planets').filter({ visible: true })).toBeVisible()
}

export async function expectNoSets(page: Page) {
  await expect(page.getByText('No flashcard sets yet.')).toBeVisible()
  await expect(page.getByText('Planets')).toHaveCount(0)
}

export async function expectLoginPage(page: Page) {
  await expect(button(page, 'Log in')).toBeVisible()
  await expect(input(page, 'Email')).toHaveValue('')
}

/** The login expired while it was in use */
export async function expectLoginExpired(page: Page) {
  await expectToast(page, 'Your login has expired')
  await expectLoginPage(page)
}

export async function enterCode(page: Page, code: string) {
  for (const digit of code) await button(page, digit).click()
}

export async function enterRightCode(page: Page, email: string) {
  await enterCode(page, await lastCodeFor(page.request, email))
}

export async function enterWrongCode(page: Page, email: string) {
  const code = await lastCodeFor(page.request, email)
  await enterCode(page, `${(Number(code[0]) + 1) % 10}${code.slice(1)}`)
}

/** The browser drops the cookie of the code at the moment the code expires */
export async function codeExpires(page: Page) {
  await page.context().clearCookies({ name: 'verificationToken' })
}
