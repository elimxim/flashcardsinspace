import type { Page } from '@playwright/test'
import {
  expectFarewell,
  expectLoginPage,
  expectNoSets,
  expectPlanets,
  farewell,
  logInAsNextUser,
  openAsUser,
  submitLogin,
} from '../../helpers/auth.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, menuItem, openFromMenu } from '../../helpers/ui.ts'

test('should say goodbye and lead to the login page after the countdown', async ({
  page,
  request,
}) => {
  await page.clock.install()
  await openAsUser(page, request)

  await logOut(page)
  await page.clock.fastForward(4_000)
  await expect(page.getByRole('timer')).toHaveText(/redirecting to Login in [1-6]s/)
  await page.clock.fastForward(6_000)

  await expectLoginPage(page)
})

test('should lead to the login page at once with the button', async ({ page, request }) => {
  await openAsUser(page, request)

  await logOut(page)
  await button(page, 'Log in now').click()

  // sooner than the countdown, which takes 10 seconds
  await expect(page).toHaveURL('/login', { timeout: 5_000 })
  await expectLoginPage(page)
})

test('should log out with the button of the sidebar, which only an open sidebar has', async ({
  page,
  request,
}) => {
  await openAsUser(page, request)
  const sidebar = page.getByRole('complementary', { name: 'Account' })

  await button(page, 'Account').click()
  await expect(button(sidebar, 'Log out')).toBeVisible()
  await button(sidebar, 'Close the sidebar').click()
  await expect(button(sidebar, 'Log out')).toBeHidden()
  await button(page, 'Account').click()
  await button(sidebar, 'Log out').click()

  await expectFarewell(page)
  await page.goto('/control-panel')
  await expectLoginPage(page)
})

test('should close the pages of the user, also for the Back button and a new tab', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  await logOut(page)

  await page.goBack()
  await expectLoginPage(page)
  for (const path of [
    '/control-panel',
    '/flashcards-gallery',
    '/waiting-room',
    '/review?sessionType=LIGHTSPEED',
    '/user',
    '/email-change',
  ]) {
    await page.goto(path)
    await expectLoginPage(page)
  }
  const newTab = await context.newPage()
  await newTab.goto('/control-panel')
  await expectLoginPage(newTab)
})

test('should keep the public pages open', async ({ page, request }) => {
  await page.clock.install()
  await openAsUser(page, request)

  await logOut(page)
  await openFromMenu(page, 'Home')
  await expect(page.getByText('Welcome to Flashcards In Space')).toBeVisible()
  await expect(menuItem(page, 'Control Panel')).toBeHidden()
  await openFromMenu(page, 'Get Help')
  await expect(page.getByText('Emotional Support')).toBeVisible()

  // the countdown of the farewell must not bring the visitor to the login page
  await page.clock.fastForward(15_000)
  await expect(page).toHaveURL('/get-help')
})

test('should show nothing of the previous user to the next one', async ({ page, request }) => {
  const email = await openAsUser(page, request)

  await logOut(page)
  await logInAsNextUser(page)
  await expectNoSets(page)

  await openFromMenu(page, 'User')
  await logOut(page)
  await openFromMenu(page, 'User')
  await submitLogin(page, email)
  await expectPlanets(page)
})

test('should not show the late data of the previous user to the next one', async ({
  page,
  request,
}) => {
  await openAsUser(page, request)
  const { promise: loggedOut, resolve: answerNow } = Promise.withResolvers<void>()
  const answered = new Promise<void>((resolve) => {
    void page.route(
      '**/api/flashcard-sets',
      async (route) => {
        const response = await route.fetch()
        await loggedOut
        // the page may not wait for the answer any more
        await route.fulfill({ response }).catch(() => {})
        resolve()
      },
      { times: 1 },
    )
  })

  await page.goto('/control-panel')
  await openFromMenu(page, 'User')
  await logOut(page)
  answerNow()
  await answered

  await logInAsNextUser(page)
  await expectNoSets(page)
})

test('should log out the other tab at once and show nothing of the previous user there', async ({
  page,
  context,
  request,
}) => {
  await openAsUser(page, request)

  const otherTab = await context.newPage()
  await otherTab.goto('/user')
  await logOut(otherTab)

  await expectLoginPage(page)
  await page.bringToFront()
  await logInAsNextUser(page)
  await expectNoSets(page)
})

test('should keep the login on another device', async ({ page, browser, request }) => {
  await openAsUser(page, request)

  await logOut(page)

  // `request` has cookies of its own, like another device
  const device = await browser.newContext({ storageState: await request.storageState() })
  const otherPage = await device.newPage()
  await otherPage.goto(new URL('/control-panel', page.url()).href)
  await expectPlanets(otherPage)
  await device.close()
})

test('should log out by the link, and say goodbye to a visitor too', async ({ page, request }) => {
  await openAsUser(page, request)

  await page.goto('/logout')
  await expectFarewell(page)
  await expect(menuItem(page, 'Home')).toBeVisible()

  await page.reload()
  await expectFarewell(page)
  await page.goto('/control-panel')
  await expectLoginPage(page)
})

test('should finish a slow logout on the page where the user went meanwhile', async ({
  page,
  request,
}) => {
  await page.clock.install()
  await openAsUser(page, request)
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route(
    '**/auth/logout',
    async (route) => {
      await connected
      await route.continue()
    },
    { times: 1 },
  )

  await button(page, 'Log out').click()
  await expect(page.getByRole('heading', { name: 'Returning to Earth…' })).toBeVisible()
  await expect(farewell(page)).toBeHidden()
  await openFromMenu(page, 'Get Help')
  await expect(menuItem(page, 'Control Panel')).toBeVisible()
  connect()

  await expect(menuItem(page, 'Home')).toBeVisible()
  await page.clock.fastForward(15_000)
  await expect(page).toHaveURL('/get-help')
  await openFromMenu(page, 'User')
  await expectLoginPage(page)
})

test.describe('without connection', () => {
  test.use({ allowedErrors: ['status of 401', 'net::ERR_INTERNET_DISCONNECTED'] })

  test('should say that the user is still logged in, and log out when it is back', async ({
    page,
    context,
    request,
  }) => {
    await openAsUser(page, request)

    await context.setOffline(true)
    await button(page, 'Log out').click()
    await expectStillLoggedIn(page)
    await button(page, 'Try again').click()
    await expect(page.getByRole('heading', { name: 'Returning to Earth…' })).toBeVisible()
    await expectStillLoggedIn(page)

    await context.setOffline(false)
    await button(page, 'Try again').click()
    await expectFarewell(page)
    await page.goto('/control-panel')
    await expectLoginPage(page)
  })

  test('should let the user go on after a failed logout', async ({ page, context, request }) => {
    await openAsUser(page, request)

    await context.setOffline(true)
    await button(page, 'Log out').click()
    await expectStillLoggedIn(page)
    await context.setOffline(false)

    await openFromMenu(page, 'Control Panel')
    await expectPlanets(page)
  })
})

async function logOut(page: Page) {
  await button(page, 'Log out').click()
  await expectFarewell(page)
  await expect(menuItem(page, 'Home')).toBeVisible()
}

async function expectStillLoggedIn(page: Page) {
  const heading = page.getByRole('heading', { name: 'Houston, we have a problem — you’re still logged in' })
  // the app tries again for some seconds before it gives up
  await expect(heading).toBeVisible({ timeout: 15_000 })
  await expect(farewell(page)).toBeHidden()
}
