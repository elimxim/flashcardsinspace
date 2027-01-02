import type { APIRequestContext, Page } from '@playwright/test'
import { logIn, newEmail, PASSWORD, signUp } from '../../helpers/account.ts'
import {
  codeExpires,
  enterRightCode,
  enterWrongCode,
  expectFarewell,
  expectLoginPage,
  expectLoginRefused,
  submitLogin,
} from '../../helpers/auth.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, expectToast, input, marked, openFromMenu, sentTo } from '../../helpers/ui.ts'

const NEW_PASSWORD = 'Password-2'

test('should log in with the new password and not with the old one', async ({ page, request }) => {
  const email = await newUser(request)

  await page.goto('/login')
  await page.getByRole('link', { name: 'Reset password' }).click()
  await requestCode(page, email)
  await enterRightCode(page, email)
  await submitPassword(page)
  await expectLoginPage(page)

  await submitLogin(page, email, PASSWORD)
  await expectLoginRefused(page)
  await submitLogin(page, email, NEW_PASSWORD)
  await expectControlPanel(page)
})

test('should refuse a wrong code and take a new one', async ({ page, request }) => {
  const email = await openCodePage(page, request)

  await enterWrongCode(page, email)
  await expect(page.getByText('Invalid verification code. Please try again.')).toBeVisible()
  await button(page, 'Send a new code').click()
  await expect(page.getByText('A new verification code has been sent to your email.')).toBeVisible()
  await enterRightCode(page, email)

  await submitPassword(page)
  await expectPassword(page, email, NEW_PASSWORD)
})

test.describe('unknown email', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 404'] })

  test('should refuse an unknown email and take the right one after it', async ({
    page,
    request,
  }) => {
    const email = await newUser(request)

    await page.goto('/email-confirmation')
    await input(page, 'Email').fill(newEmail())
    await button(page, 'Send Code').click()
    await expectToast(page, 'Could not request verification')

    await requestCode(page, email)
  })
})

test('should mark an empty email, explain a wrong one, and ignore capital letters and spaces', async ({
  page,
  request,
}) => {
  const email = await newUser(request)
  const wrongFormat = page.getByText(
    'This email seems to be lost in a cosmic dust cloud. Please check the format',
  )
  const sent = sentTo(page, '/auth/verification/request')
  await page.goto('/email-confirmation')

  await button(page, 'Send Code').click()
  await expect(marked(page, 'Email')).toBeVisible()
  await expect(button(page, 'Send Code')).toBeDisabled()

  await input(page, 'Email').fill('stacy@test')
  await expect(wrongFormat).toBeVisible()
  await expect(button(page, 'Send Code')).toBeDisabled()
  expect(sent).toEqual([])

  await input(page, 'Email').fill(`  ${email.toUpperCase()}  `)
  await expect(wrongFormat).toBeHidden()
  await requestCode(page)
  await enterRightCode(page, email)
  await expectPasswordForm(page)
})

test('should mark both empty passwords and explain every wrong one', async ({ page, request }) => {
  const cases = [
    [
      '  abcde  ',
      'Your password must be stronger than a piece of space junk. Please use 6 or more characters',
    ],
    [
      'P'.repeat(65),
      'This secret is expanding faster than the universe! Please keep it under 64 characters',
    ],
    [
      'Пароль-2',
      'Alien symbols detected! Please use only English letters, digits, spaces and keyboard symbols like !@#$%',
    ],
  ] as const
  await openPasswordForm(page, request)
  const sent = sentTo(page, '/auth/password-reset')

  await button(page, 'Submit').click()
  await expect(marked(page, 'Password')).toBeVisible()
  await expect(marked(page, 'Confirm Password')).toBeVisible()
  await expect(button(page, 'Submit')).toBeDisabled()

  for (const [wrong, message] of cases) {
    await fillPasswords(page, NEW_PASSWORD)
    await expect(button(page, 'Submit')).toBeEnabled()
    await fillPasswords(page, wrong)
    await expect(page.getByText(message, { exact: true })).toBeVisible()
    await expect(button(page, 'Submit')).toBeDisabled()
  }

  await fillPasswords(page, NEW_PASSWORD, 'Password-3')
  await expect(page.getByText('The passwords do not match. Please try again')).toBeVisible()
  await expect(button(page, 'Submit')).toBeDisabled()
  expect(sent).toEqual([])

  await input(page, 'Password').fill('Password-3')
  await expect(page.getByText('The passwords do not match. Please try again')).toBeHidden()
  await button(page, 'Submit').click()
  await expectLoginPage(page)
})

test('should notice a password that was changed after its confirmation', async ({
  page,
  request,
}) => {
  const email = await openPasswordForm(page, request)

  await fillPasswords(page, NEW_PASSWORD)
  await input(page, 'Password').fill('Password-3')
  await button(page, 'Submit').click()
  await expect(page.getByText('The passwords do not match. Please try again')).toBeVisible()

  await submitPassword(page)
  await expectPassword(page, email, NEW_PASSWORD)
})

test('should not count the spaces around the new password', async ({ page, request }) => {
  const email = await openPasswordForm(page, request)

  await submitPassword(page, ` ${'P'.repeat(64)} `)

  await expectPassword(page, email, 'P'.repeat(64))
})

test('should send one code on a double click', async ({ page, request }) => {
  const email = await newUser(request)
  const sent = sentTo(page, '/auth/verification/request')
  await page.goto('/email-confirmation')

  await input(page, 'Email').fill(email)
  await button(page, 'Send Code').dblclick()

  await expectCodePage(page)
  await enterRightCode(page, email)
  await expectPasswordForm(page)
  expect(sent).toHaveLength(1)
})

test('should save the password once on a double click', async ({ page, request }) => {
  const email = await openPasswordForm(page, request)
  const sent = sentTo(page, '/auth/password-reset')

  await fillPasswords(page, NEW_PASSWORD)
  await button(page, 'Submit').dblclick()

  await expectPassword(page, email, NEW_PASSWORD)
  expect(sent).toHaveLength(1)
})

test('should send both forms with Enter, and once when it is pressed twice', async ({
  page,
  request,
}) => {
  const email = await newUser(request)
  const codes = sentTo(page, '/auth/verification/request')
  const passwords = sentTo(page, '/auth/password-reset')

  await page.goto('/email-confirmation')
  await input(page, 'Email').fill(email)
  await input(page, 'Email').press('Enter')
  await page.keyboard.press('Enter')
  await expectCodePage(page)
  await enterRightCode(page, email)

  await fillPasswords(page, NEW_PASSWORD)
  await input(page, 'Confirm Password').press('Enter')
  await page.keyboard.press('Enter')
  await expectPassword(page, email, NEW_PASSWORD)
  expect(codes).toHaveLength(1)
  expect(passwords).toHaveLength(1)
})

test('should continue after a reload', async ({ page, request }) => {
  const email = await openCodePage(page, request)

  await page.reload()
  await expectCodePage(page)
  await enterRightCode(page, email)
  await expectPasswordForm(page)

  await page.reload()
  await submitPassword(page)
  await expectPassword(page, email, NEW_PASSWORD)
})

test('should start over when the code has expired', async ({ page, request }) => {
  const email = await openCodePage(page, request)

  await codeExpires(page)
  await enterRightCode(page, email)
  await expect(page.getByText('Your session has expired. Please try again.')).toBeVisible()
  await button(page, 'Start over').click()

  await requestCode(page, email)
  await enterRightCode(page, email)
  await expectPasswordForm(page)
})

test('should start over when a new code is requested too late', async ({ page, request }) => {
  await openCodePage(page, request)

  await codeExpires(page)
  await button(page, 'Send a new code').click()

  await expect(page.getByText('Your session has expired. Please try again.')).toBeVisible()
  await expect(button(page, 'Start over')).toBeVisible()
})

test('should start over when the password is submitted without a code or too late', async ({
  page,
  request,
}) => {
  await page.goto('/password-reset')
  await submitPassword(page)
  await expectStartOver(page)

  const email = await newUser(request)
  await requestCode(page, email)
  await enterRightCode(page, email)
  await expectPasswordForm(page)
  // the browser drops the cookie at the moment the access expires
  await page.context().clearCookies({ name: 'passwordResetToken' })
  await submitPassword(page)
  await expectStartOver(page)

  await expectPasswordOnNewDevice(page, email, PASSWORD)
})

test('should not change the password again with the Back button', async ({ page, request }) => {
  const email = await openPasswordForm(page, request)
  await submitPassword(page)
  await expectLoginPage(page)

  await page.goBack()
  await submitPassword(page, 'Password-3')
  await expectStartOver(page)

  await expectPasswordOnNewDevice(page, email, NEW_PASSWORD)
})

test('should change only the account of the corrected email', async ({ page, request }) => {
  const wrongEmail = await openCodePage(page, request)
  const email = await newUser(request)

  await page.goBack()
  await requestCode(page, email)
  await enterRightCode(page, email)
  await submitPassword(page)

  await expectPassword(page, email, NEW_PASSWORD)
  await expectPasswordOnNewDevice(page, wrongEmail, PASSWORD)
})

test('should change the account of the email, even if someone else is logged in', async ({
  page,
  request,
}) => {
  const email = await newUser(request)
  const loggedIn = newEmail()
  await page.goto('/email-confirmation')
  await expect(input(page, 'Email')).toBeVisible()

  // as if in another tab of the same browser
  await logIn(page.request, loggedIn)
  await requestCode(page, email)
  await enterRightCode(page, email)
  await submitPassword(page)
  await expectLoginPage(page)

  await expectPasswordOnNewDevice(page, email, NEW_PASSWORD)
  await expectPasswordOnNewDevice(page, loggedIn, PASSWORD)
})

test('should send a logged-in user to the user page', async ({ page }) => {
  await logIn(page.request, newEmail())

  for (const path of ['/email-confirmation', '/password-reset']) {
    await page.goto(path)
    await expect(page).toHaveURL('/user')
    await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
  }
})

test('should let an unverified user reset the password and finish the sign-up', async ({
  page,
  request,
}) => {
  const email = newEmail()
  await signUp(request, email)

  await page.goto('/email-confirmation')
  await requestCode(page, email)
  await enterRightCode(page, email)
  await submitPassword(page)
  await expectLoginPage(page)
  await submitLogin(page, email, NEW_PASSWORD)

  await expect(page.getByText(email)).toBeVisible()
  await button(page, 'Send a new code').click()
  await expect(page.getByText('A new verification code has been sent to your email.')).toBeVisible()
  await enterRightCode(page, email)
  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
})

test.describe('too many codes', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 429'] })

  test('should refuse a sixth code', async ({ page, request }) => {
    const email = await newUser(request)
    for (let i = 1; i <= 5; i++) {
      const response = await request.post('/auth/verification/request', {
        data: { email, type: 'PASSWORD_RESET_REQUEST' },
      })
      await expect(response).toBeOK()
    }

    await page.goto('/email-confirmation')
    await input(page, 'Email').fill(email)
    await button(page, 'Send Code').click()

    await expectToast(page, 'Too many requests')
    await expect(input(page, 'Email')).toHaveValue(email)
  })
})

test.describe('no connection', () => {
  test.use({ allowedErrors: ['status of 401', 'net::ERR_INTERNET_DISCONNECTED'] })

  test('should send both forms once the connection is back', async ({ page, context, request }) => {
    const email = await newUser(request)
    await page.goto('/email-confirmation')
    await input(page, 'Email').fill(email)

    await context.setOffline(true)
    await button(page, 'Send Code').click()
    await expectToast(page, 'Could not request verification', { timeout: 15_000 })
    await context.setOffline(false)
    await button(page, 'Send Code').click()
    await expectCodePage(page)
    await enterRightCode(page, email)

    await fillPasswords(page, NEW_PASSWORD)
    await context.setOffline(true)
    await button(page, 'Submit').click()
    await expectToast(page, "Couldn't reset the password", { timeout: 15_000 })
    await context.setOffline(false)
    await button(page, 'Submit').click()
    await expectPassword(page, email, NEW_PASSWORD)
  })
})

test('should lead back to the login page and keep the old password', async ({ page, request }) => {
  await page.goto('/email-confirmation')
  await page.getByRole('link', { name: 'Login' }).click()
  await expectLoginPage(page)

  const email = await openPasswordForm(page, request)
  await fillPasswords(page, NEW_PASSWORD)
  await page.getByRole('link', { name: 'Login' }).click()
  await expectPassword(page, email, PASSWORD)
})

test('should need a new code after leaving for the login page', async ({ page, request }) => {
  const email = await openPasswordForm(page, request)

  const cancelled = page.waitForResponse((it) => it.request().method() === 'DELETE' && it.ok())
  await page.getByRole('link', { name: 'Login' }).click()
  await expectLoginPage(page)
  await cancelled

  await page.goBack()
  await submitPassword(page)
  await expectStartOver(page)
  await expectPasswordOnNewDevice(page, email, PASSWORD)
})

test('should need a new code after a login with the old password', async ({ page, request }) => {
  const email = await openPasswordForm(page, request)

  await page.goto('/login')
  await expectPassword(page, email, PASSWORD)
  await openFromMenu(page, 'User')
  await button(page, 'Log out').click()
  await expectFarewell(page)

  await page.goto('/password-reset')
  await submitPassword(page)
  await expectStartOver(page)
  await expectPasswordOnNewDevice(page, email, PASSWORD)
})

async function newUser(request: APIRequestContext) {
  const email = newEmail()
  await logIn(request, email)
  return email
}

async function requestCode(page: Page, email?: string) {
  if (email) await input(page, 'Email').fill(email)
  await button(page, 'Send Code').click()
  await expectCodePage(page)
}

/** Opens the page as a new user who has forgotten the password, and returns the email */
async function openCodePage(page: Page, request: APIRequestContext) {
  const email = await newUser(request)
  await page.goto('/email-confirmation')
  await requestCode(page, email)
  return email
}

async function openPasswordForm(page: Page, request: APIRequestContext) {
  const email = await openCodePage(page, request)
  await enterRightCode(page, email)
  await expectPasswordForm(page)
  return email
}

async function fillPasswords(page: Page, password: string, confirmation = password) {
  await input(page, 'Password').fill(password)
  await input(page, 'Confirm Password').fill(confirmation)
}

async function submitPassword(page: Page, password = NEW_PASSWORD) {
  await fillPasswords(page, password)
  await button(page, 'Submit').click()
}

async function expectCodePage(page: Page) {
  await expect(page.getByText('Complete your password reset.')).toBeVisible()
  await expect(page.getByText('Enter the verification code sent to your email.')).toBeVisible()
}

async function expectPasswordForm(page: Page) {
  await expect(input(page, 'Confirm Password')).toBeVisible()
}

async function expectStartOver(page: Page) {
  await expectToast(page, 'Your password reset has expired')
  await expect(button(page, 'Send Code')).toBeVisible()
}

async function expectPassword(page: Page, email: string, password: string) {
  await expectLoginPage(page)
  await submitLogin(page, email, password)
  await expectControlPanel(page)
}

async function expectPasswordOnNewDevice(page: Page, email: string, password: string) {
  const device = await page.context().browser()!.newContext({ baseURL: new URL(page.url()).origin })
  const newPage = await device.newPage()
  await newPage.goto('/login')
  await expectPassword(newPage, email, password)
  await device.close()
}

async function expectControlPanel(page: Page) {
  await expect(page).toHaveURL('/control-panel')
}
