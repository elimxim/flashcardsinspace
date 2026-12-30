import type { APIRequestContext, BrowserContext, Page } from '@playwright/test'
import { logIn, newEmail } from '../../helpers/account.ts'
import {
  expectLoginExpired,
  expectLoginPage,
  expectNoSets,
  logInAsNextUser,
  openAsUser,
  submitLogin,
} from '../../helpers/auth.ts'
import { expectStages, openControlPanel } from '../../helpers/control-panel.ts'
import { daysPassed } from '../../helpers/e2e-api.ts'
import { createSet } from '../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../helpers/review.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, dialog, expectToast, input, openFromMenu } from '../../helpers/ui.ts'

const PLANETS = ['Mars', 'Venus', 'Earth']

const PROTECTED_PAGES = [
  '/control-panel',
  '/flashcards-gallery',
  '/waiting-room',
  '/user',
  '/review',
  '/email-change',
]

test('should go on without a new login when the access token expires', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  await accessTokenExpires(context)
  await rename(page, 'Buzz')

  await accessTokenExpires(context)
  await page.reload()
  await expect(input(page, 'Name')).toHaveValue('Buzz')

  await accessTokenExpires(context)
  const newTab = await context.newPage()
  await newTab.goto('/')
  await expect(newTab.getByText('Planets').first()).toBeVisible()
})

test('should save the answers when the access token expires during a review', async ({
  page,
  context,
  request,
}) => {
  const email = await userWithReview(page, request)
  await submitLogin(page, email)
  await startReview(page)

  const answered = await answer(page, PLANETS, { count: 1 })
  await accessTokenExpires(context)
  await answer(page, PLANETS.filter((it) => !answered.includes(it)))
  await finishReview(page)

  await openControlPanel(page)
  await expectStages(page, { 2: 3 })
})

test('should keep a login that is in use for longer than a month', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  // the browser remembers for 30 days that the visitor has an account
  await context.clearCookies({ name: 'userSignedUp' })
  await page.reload()
  await accessTokenExpires(context)
  await rename(page, 'Buzz')

  await loginExpires(context)
  await page.reload()
  await expectLoginPage(page)
})

test('should lead to the login page when the login has expired, and show everything after it', async ({
  page,
  context,
  request,
}) => {
  const email = await openAsUser(page, request)

  await loginExpires(context)
  await page.reload()
  await expectLoginPage(page)

  await submitLogin(page, email)
  await expect(page.getByText('Planets').first()).toBeVisible()
})

test('should keep the saved answers when the login expires during a review', async ({
  page,
  context,
  request,
}) => {
  const email = await userWithReview(page, request)
  await submitLogin(page, email)
  await startReview(page)
  const saved = page.waitForResponse((it) => it.url().endsWith('/flashcards/bulk') && it.ok())
  const answered = await answer(page, PLANETS, { count: 1 })
  await saved

  await loginExpires(context)
  const left = PLANETS.filter((it) => !answered.includes(it))
  await answer(page, left, { count: 1 })
  await expectLoginExpired(page)

  await submitLogin(page, email)
  await expectStages(page, { 1: 2, 2: 1 })
  await startReview(page)
  await answer(page, left)
  await finishReview(page)
  await openControlPanel(page)
  await expectStages(page, { 2: 3 })
})

test('should close an open window when the login has expired', async ({ page, context, request }) => {
  const email = await openAsUser(page, request)
  await openFromMenu(page, 'Control Panel')
  await button(page, 'Add Flashcard').click()
  const modal = dialog(page, 'New Flashcard')
  await input(modal, 'Front side').fill('Mars')
  await input(modal, 'Back side').fill('Mars, back')

  await loginExpires(context)
  await button(modal, 'Create').click()
  await expectLoginExpired(page)
  await expect(modal).toBeHidden()

  await submitLogin(page, email)
  await expect(page.getByText('Planets').first()).toBeVisible()
  await expect(modal).toBeHidden()
})

test('should keep the public pages open when the login has expired', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  await loginExpires(context)
  await page.goto('/get-help')
  await expect(page).toHaveTitle(/Get Help/)
  await openFromMenu(page, 'User')
  await expectLoginPage(page)
})

test('should show nothing of the previous user after the login has expired', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  await loginExpires(context)
  await input(page, 'Name').fill('Buzz')
  await button(page, 'Save').click()
  await expectLoginExpired(page)

  await logInAsNextUser(page)
  await expectNoSets(page)
})

test('should show the new user in the other tab too when the login has expired', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)
  await page.reload()
  await expect(input(page, 'Name')).toHaveValue('Stacy')

  await loginExpires(context)
  const otherTab = await context.newPage()
  await otherTab.goto('/login')
  await logInAsNextUser(otherTab)
  await expectNoSets(otherTab)

  await page.bringToFront()
  await expectNoSets(page)
})

test('should go on in the first tab when the same user logs in again in another one', async ({
  page,
  context,
  request,
}) => {
  const email = await openAsUser(page, request)
  await page.reload()
  await input(page, 'Name').fill('Buzz')

  await loginExpires(context)
  const otherTab = await context.newPage()
  await otherTab.goto('/login')
  await submitLogin(otherTab, email)
  await expect(otherTab.getByText('Planets').first()).toBeVisible()

  await page.bringToFront()
  await expect(input(page, 'Name')).toHaveValue('Buzz')
  await saveName(page)
  await page.reload()
  await expect(input(page, 'Name')).toHaveValue('Buzz')
})

test('should show the user who logged in last in both tabs', async ({
  page,
  context,
  request,
}) => {
  const otherTab = await context.newPage()
  await otherTab.goto('/login')
  await openAsUser(page, request)

  await otherTab.bringToFront()
  await logInAsNextUser(otherTab)
  await expectNoSets(otherTab)

  await page.bringToFront()
  await expectNoSets(page)
})

test('should send a visitor from a protected page to the sign-up, and to the login after the first login', async ({
  page,
  context,
  request,
}) => {
  for (const path of PROTECTED_PAGES) {
    await page.goto(path)
    await expect(button(page, 'Sign Up'), path).toBeVisible()
  }

  await openAsUser(page, request)
  await loginExpires(context)
  for (const path of PROTECTED_PAGES) {
    await page.goto(path)
    await expect(button(page, 'Log in'), path).toBeVisible()
  }
})

test.describe('on a bad connection', () => {
  test.use({ allowedErrors: ['status of 401', 'net::ERR_FAILED'] })

  test('should keep the login when the token can not be renewed at the moment', async ({
    page,
    context,
    request,
  }) => {
    await openAsUser(page, request)

    await accessTokenExpires(context)
    await page.route('**/auth/refresh', (route) => route.abort())
    await input(page, 'Name').fill('Buzz')
    await button(page, 'Save').click()
    await expectToast(page, 'Could not update the user', { timeout: 15_000 })
    await expect(input(page, 'Name')).toHaveValue('Buzz')

    await page.unroute('**/auth/refresh')
    await rename(page, 'Buzz')
    await page.reload()
    await expect(input(page, 'Name')).toHaveValue('Buzz')
  })

  test('should say that the server is not reachable when the app starts', async ({
    page,
    request,
  }) => {
    await openAsUser(page, request)

    await page.route('**/api/users/me', (route) => route.abort())
    await page.reload()
    await expectToast(page, 'Could not load data from server', { timeout: 15_000 })

    await page.unroute('**/api/users/me')
    await page.reload()
    await expect(input(page, 'Name')).toHaveValue('Stacy')
  })
})

/** Creates a user who has flashcards to review today, and opens the login page */
async function userWithReview(page: Page, request: APIRequestContext) {
  const email = newEmail()
  await logIn(request, email)
  const setId = await createSet(request, 'Planets', { S1: PLANETS })
  await daysPassed(request, setId, 1)
  await page.goto('/login')
  return email
}

async function rename(page: Page, name: string) {
  await input(page, 'Name').fill(name)
  await saveName(page)
}

async function saveName(page: Page) {
  const saved = page.waitForResponse((it) => it.url().endsWith('/api/users') && it.ok())
  await button(page, 'Save').click()
  await saved
}

/** The browser drops a cookie at the moment it expires */
async function accessTokenExpires(context: BrowserContext) {
  await context.clearCookies({ name: 'accessToken' })
}

async function loginExpires(context: BrowserContext) {
  await context.clearCookies({ name: /^(access|refresh)Token$/ })
}
