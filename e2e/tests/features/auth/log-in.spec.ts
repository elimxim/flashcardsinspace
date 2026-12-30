import type { Page } from '@playwright/test'
import { logIn, newEmail, PASSWORD } from '../../helpers/account.ts'
import { expectLoginRefused, submitLogin } from '../../helpers/auth.ts'
import { createSet } from '../../helpers/flashcards.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, expectToast, input, marked, sentTo } from '../../helpers/ui.ts'

test('should log in and show the flashcard sets of the user', async ({ page, request }) => {
  const email = newEmail()
  await logIn(request, email)
  await createSet(request, 'Planets')

  await page.goto('/login')
  await submitLogin(page, email)

  await expectControlPanel(page)
  await expect(page.getByText('Planets').first()).toBeVisible()
})

test('should give the same answer to a wrong password and an unknown email', async ({
  page,
  request,
}) => {
  const email = newEmail()
  await logIn(request, email)

  await openForm(page, { Email: email, Password: 'Password-2' })
  await button(page, 'Log in').click()
  await expectLoginRefused(page)
  await expect(input(page, 'Email')).toHaveValue(email)
  await expect(input(page, 'Password')).toHaveValue('Password-2')

  await openForm(page, { Email: newEmail() })
  await button(page, 'Log in').click()
  await expectLoginRefused(page)

  await submitLogin(page, email)
  await expectControlPanel(page)
})

test('should ignore capital letters in the email and spaces around both fields', async ({
  page,
  request,
}) => {
  const email = newEmail()
  await logIn(request, email)

  await openForm(page, { Email: `  ${email.toUpperCase()}  `, Password: `  ${PASSWORD}  ` })
  await button(page, 'Log in').click()

  await expectControlPanel(page)
})

test('should mark every empty field and send nothing', async ({ page }) => {
  const sent = sentTo(page, '/auth/login')

  await openForm(page, { Email: '', Password: '   ' })
  await button(page, 'Log in').click()

  for (const [field, value] of [
    ['Email', newEmail()],
    ['Password', PASSWORD],
  ] as const) {
    await expect(marked(page, field)).toBeVisible()
    await expect(button(page, 'Log in')).toBeDisabled()
    await input(page, field).fill(value)
    await expect(marked(page, field)).toBeHidden()
  }
  await expect(button(page, 'Log in')).toBeEnabled()
  expect(sent).toEqual([])
})

test('should explain every wrong value until it is changed', async ({ page }) => {
  const longPassword =
    'This secret is expanding faster than the universe! Please keep it under 64 characters'
  const cases = [
    [
      'Email',
      'stacy@test',
      newEmail(),
      'This email seems to be lost in a cosmic dust cloud. Please check the format',
    ],
    ['Password', 'P'.repeat(65), PASSWORD, longPassword],
  ] as const
  const sent = sentTo(page, '/auth/login')

  await openForm(page)
  for (const [field, wrong, right, message] of cases) {
    await input(page, field).fill(wrong)
    await button(page, 'Log in').click()
    await expect(page.getByText(message, { exact: true })).toBeVisible()
    await expect(button(page, 'Log in')).toBeDisabled()

    await input(page, field).fill(right)
    await expect(page.getByText(message, { exact: true })).toBeHidden()
    await expect(button(page, 'Log in')).toBeEnabled()
  }
  expect(sent).toEqual([])

  // the spaces around a password don't count
  await input(page, 'Password').fill(` ${'P'.repeat(64)} `)
  await button(page, 'Log in').click()
  await expectLoginRefused(page)
})

test('should show and hide the password', async ({ page }) => {
  await openForm(page)
  await expect(input(page, 'Password')).toHaveAttribute('type', 'password')

  await button(page, 'Show the password').click()
  await expect(input(page, 'Password')).toHaveAttribute('type', 'text')

  await button(page, 'Hide the password').click()
  await expect(input(page, 'Password')).toHaveAttribute('type', 'password')
  await expect(input(page, 'Password')).toHaveValue(PASSWORD)
})

test('should log in once on a double click', async ({ page, request }) => {
  const email = newEmail()
  await logIn(request, email)
  const sent = sentTo(page, '/auth/login')

  await openForm(page, { Email: email })
  await button(page, 'Log in').dblclick()

  await expectControlPanel(page)
  expect(sent).toHaveLength(1)
})

test('should log in with Enter, and once when it is pressed twice', async ({ page, request }) => {
  const email = newEmail()
  await logIn(request, email)
  const sent = sentTo(page, '/auth/login')

  await openForm(page, { Email: email })
  await input(page, 'Password').press('Enter')
  await page.keyboard.press('Enter')

  await expectControlPanel(page)
  expect(sent).toHaveLength(1)
})

test('should lead to the sign-up and the password reset', async ({ page }) => {
  await page.goto('/login')
  await page.getByRole('link', { name: 'Signup' }).click()
  await expect(button(page, 'Sign Up')).toBeVisible()

  await page.goBack()
  await page.getByRole('link', { name: 'Reset password' }).click()
  await expect(page).toHaveURL('/email-confirmation')
  await expect(input(page, 'Email')).toBeVisible()
})

test('should not return to the form with the Back button', async ({ page, request }) => {
  const email = newEmail()
  await logIn(request, email)
  await page.goto('/login')
  await submitLogin(page, email)
  await expectControlPanel(page)

  await page.goBack()

  await expectUserPage(page, email)
})

test('should stay logged in after a reload and in a new tab', async ({
  page,
  context,
  request,
}) => {
  const email = newEmail()
  await logIn(request, email)
  await page.goto('/login')
  await submitLogin(page, email)
  await expectControlPanel(page)

  await page.reload()
  await expectControlPanel(page)

  const tab = await context.newPage()
  await tab.goto('/user')
  await expectUserPage(tab, email)
})

test('should stay logged in after the browser is closed', async ({ page, browser, request }) => {
  const email = newEmail()
  await logIn(request, email)
  await page.goto('/login')
  await submitLogin(page, email)
  await expectControlPanel(page)

  // a closed browser forgets the cookies without an expiry date
  const cookies = (await page.context().cookies()).filter(({ expires }) => expires > 0)
  const reopened = await browser.newContext()
  await reopened.addCookies(cookies)
  const newPage = await reopened.newPage()
  await newPage.goto('/user')

  await expectUserPage(newPage, email)
  await reopened.close()
})

test('should send a logged-in user from the login and the sign-up page to the user page', async ({
  page,
}) => {
  const email = newEmail()
  await logIn(page.request, email)

  for (const path of ['/login', '/signup']) {
    await page.goto(path)
    await expect(page).toHaveURL('/user')
    await expectUserPage(page, email)
  }
})

test('should launch the rocket on a click and bring the next one', async ({ page }) => {
  // the first rocket is random, and some of them look the same
  await page.addInitScript(() => (Math.random = () => 0))
  await page.goto('/login')
  const rocket = page.getByRole('img', { name: 'Lilrocket' })
  await expect(rocket).toHaveAttribute('src', /original/)

  // it never stops shaking, so there is no still moment to wait for
  await rocket.click({ force: true })

  await expect(rocket).not.toBeInViewport()
  await expect(rocket).toHaveAttribute('src', /cow/, { timeout: 10_000 })
  await expect(rocket).toBeInViewport()
})

test.describe('another time zone', () => {
  test.use({ timezoneId: 'Asia/Tokyo' })

  test('should take over the time zone of the browser', async ({ page, request }) => {
    const email = newEmail()
    await logIn(request, email)

    await page.goto('/login')
    await submitLogin(page, email)
    await expectControlPanel(page)
    await button(page, 'User').click()

    await expect(page.getByText('Timezone: Asia/Tokyo')).toBeVisible()
  })
})

test.describe('no connection', () => {
  test.use({ allowedErrors: ['status of 401', 'ERR_INTERNET_DISCONNECTED'] })

  test('should keep the form without connection and log in when it is back', async ({
    page,
    context,
    request,
  }) => {
    const email = newEmail()
    await logIn(request, email)
    await openForm(page, { Email: email })

    await context.setOffline(true)
    await button(page, 'Log in').click()
    await expectToast(page, 'Authentication is not successful', { timeout: 15_000 })

    await context.setOffline(false)
    await button(page, 'Log in').click()
    await expectControlPanel(page)
  })
})

async function openForm(page: Page, values: Partial<Record<'Email' | 'Password', string>> = {}) {
  await page.goto('/login')
  await input(page, 'Email').fill(values.Email ?? newEmail())
  await input(page, 'Password').fill(values.Password ?? PASSWORD)
}

async function expectControlPanel(page: Page) {
  await expect(page).toHaveURL('/control-panel')
  await expect(button(page, 'Log in')).toBeHidden()
}

async function expectUserPage(page: Page, email: string) {
  await expect(input(page, 'Email')).toHaveValue(email)
  await expect(button(page, 'Logout')).toBeVisible()
}
