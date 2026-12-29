import type { Page } from '@playwright/test'
import { logIn, newEmail, signUp } from '../../helpers/account.ts'
import { enterCode, submitLogin } from '../../helpers/auth.ts'
import { lastCodeFor } from '../../helpers/e2e-api.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, expectToast, input, sentTo } from '../../helpers/ui.ts'

test('should count a wrong code, also after a reload, and still take the right one', async ({
  page,
}) => {
  const email = await openCodePage(page)
  await expectAttemptsLeft(page, 3)

  await enterWrongCode(page, email)
  await expect(page.getByText('Invalid verification code. Please try again.')).toBeVisible()
  await expectAttemptsLeft(page, 2)
  await expect(enteredCode(page)).toHaveText('****')

  await page.reload()
  await expectAttemptsLeft(page, 2)
  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should lock the keypad after three wrong codes and unlock it with a new one', async ({
  page,
}) => {
  const email = await openCodePage(page)

  for (const left of [2, 1, 0]) {
    await enterWrongCode(page, email)
    await expectAttemptsLeft(page, left)
  }
  await expect(page.getByText('You have reached the maximum number of attempts.')).toBeVisible()
  await expectKeypadLocked(page)

  await page.reload()
  await expect(page.getByText('You have reached the maximum number of attempts.')).toBeVisible()
  await expectKeypadLocked(page)

  await resendCode(page)
  await expectAttemptsLeft(page, 3)
  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should refuse an expired code and take a new one', async ({ page }) => {
  const email = await openCodePage(page)

  await codeExpires(page)
  await enterRightCode(page, email)
  await expect(page.getByText('Your session has expired.')).toBeVisible()
  await expectKeypadLocked(page)

  await resendCode(page)
  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should refuse the old code after a resend', async ({ page }) => {
  const email = await openCodePage(page)
  const oldCode = await lastCodeFor(page.request, email)

  await resendCode(page)
  await enterCode(page, oldCode)
  await expect(page.getByText('Invalid verification code. Please try again.')).toBeVisible()

  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should send one new code on a double click', async ({ page }) => {
  const email = await openCodePage(page)
  const sent = sentTo(page, '/auth/verification/request')

  await button(page, 'Send a new code').dblclick()
  await expect(page.getByText('A new verification code has been sent to your email.')).toBeVisible()
  await enterRightCode(page, email)

  await expectVerified(page)
  expect(sent).toHaveLength(1)
})

test('should offer a new code whenever no digits are typed', async ({ page }) => {
  const email = await openCodePage(page)
  const resend = button(page, 'Send a new code')

  await enterCode(page, '1')
  await expect(resend).toBeDisabled()
  await button(page, 'Clear').click()
  await expect(resend).toBeEnabled()

  await enterWrongCode(page, email)
  await expectAttemptsLeft(page, 2)
  await resendCode(page)
  await expectAttemptsLeft(page, 3)

  await enterWrongCode(page, email)
  await expectAttemptsLeft(page, 2)
  await resendCode(page)
  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should clear the typed digits', async ({ page }) => {
  const email = await openCodePage(page)

  await enterCode(page, '12')
  await expect(enteredCode(page)).toHaveText('12**')
  await button(page, 'Clear').click()
  await expect(enteredCode(page)).toHaveText('****')

  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should verify on another device with a new code', async ({ page, request }) => {
  const email = newEmail()
  await signUp(request, email)

  await page.goto('/login')
  await submitLogin(page, email)
  await expect(page.getByText('Your session has expired.')).toBeVisible()
  await resendCode(page)
  await enterRightCode(page, email)

  await expectVerified(page)
})

test('should log out, log in again and finish the verification', async ({ page }) => {
  const email = await openCodePage(page)

  await logOut(page)
  await page.goto('/login')
  await submitLogin(page, email)
  await enterRightCode(page, email)

  await expectVerified(page)
})

test('should not mix up two unverified users of one browser', async ({ page, request }) => {
  await openCodePage(page)
  const email = newEmail()
  await signUp(request, email)

  await logOut(page)
  await page.goto('/login')
  await submitLogin(page, email)
  await expect(page.getByText(email)).toBeVisible()
  await resendCode(page)
  await enterRightCode(page, email)

  await expectVerified(page)
  await page.reload()
  await expectVerified(page)
})

test('should send an unverified user from every page to the code', async ({ page }) => {
  const email = await openCodePage(page)

  for (const path of [
    '/control-panel',
    '/waiting-room',
    '/flashcards-gallery',
    '/user',
    '/review',
    '/login',
    '/signup',
  ]) {
    await page.goto(path)
    await expect(page.getByText('Enter the verification code sent to your email.')).toBeVisible()
    await expect(page.getByText(email)).toBeVisible()
  }
})

test('should send a verified user from the code and the email page to the user page', async ({
  page,
}) => {
  await logIn(page.request, newEmail())

  for (const path of ['/code-verification', '/email-change']) {
    await page.goto(path)
    await expectVerified(page)
  }
})

test('should tell a visitor that there is no code to enter', async ({ page }) => {
  await page.goto('/code-verification')

  await expect(page.getByText('Your session has expired.')).toBeVisible()
  await expectKeypadLocked(page)
})

test('should send the code to a changed email and log in with it', async ({ page }) => {
  const oldEmail = await openCodePage(page)
  const oldCode = await lastCodeFor(page.request, oldEmail)
  const email = newEmail()

  await button(page, 'Change email').click()
  await input(page, 'New Email').fill(` ${email.toUpperCase()} `)
  await button(page, 'Send Code').click()
  await expect(page.getByText(email)).toBeVisible()
  await expect(page.getByText(oldEmail)).toBeHidden()
  await enterCode(page, oldCode)
  await expectAttemptsLeft(page, 2)
  await enterRightCode(page, email)
  await expectVerified(page)
  await expect(input(page, 'Email')).toHaveValue(email)

  await page.context().clearCookies()
  await page.goto('/login')
  await submitLogin(page, oldEmail)
  await expectToast(page, "We couldn't recognize you")
  await submitLogin(page, email)
  await expect(button(page, 'Create a new flashcard set')).toBeVisible()
})

test('should explain a wrong new email, and return to the code with Cancel', async ({ page }) => {
  const email = await openCodePage(page)
  const cases = [
    ['stacy@', 'This email seems to be lost in a cosmic dust cloud. Please check the format'],
    [email.toUpperCase(), 'This is the email you already have. Please enter a different one'],
  ]

  await button(page, 'Change email').click()
  await button(page, 'Send Code').click()
  await expect(page.getByText('New Email!')).toBeVisible()
  await expect(button(page, 'Send Code')).toBeDisabled()
  for (const [value, message] of cases) {
    await input(page, 'New Email').fill(value)
    await expect(page.getByText(message, { exact: true })).toBeVisible()
    await expect(button(page, 'Send Code')).toBeDisabled()
  }

  await button(page, 'Cancel').click()
  await expect(page.getByText(email)).toBeVisible()
  await enterRightCode(page, email)
  await expectVerified(page)
})

test('should send the new email once on a double click', async ({ page }) => {
  await openCodePage(page)
  const email = newEmail()
  const sent = sentTo(page, '/auth/verification/email')

  await button(page, 'Change email').click()
  await input(page, 'New Email').fill(email)
  await button(page, 'Send Code').dblclick()

  await expect(page.getByText(email)).toBeVisible()
  expect(sent).toHaveLength(1)
})

test.describe('taken email', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 409'] })

  test('should refuse to change the email to a taken one', async ({ page, request }) => {
    const taken = newEmail()
    await logIn(request, taken)
    const email = await openCodePage(page)

    await button(page, 'Change email').click()
    await input(page, 'New Email').fill(taken)
    await button(page, 'Send Code').click()
    await expectToast(page, 'This email is already taken')

    await button(page, 'Cancel').click()
    await enterRightCode(page, email)
    await expectVerified(page)
  })
})

test.describe('verified in another tab', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 409'] })

  test('should lead from the email page to the user page, verified in another tab', async ({ page, context }) => {
    const email = await openCodePage(page)
    await button(page, 'Change email').click()
    await input(page, 'New Email').fill(newEmail())

    const otherTab = await context.newPage()
    await otherTab.goto('/control-panel')
    await enterRightCode(otherTab, email)
    await expectVerified(otherTab)
    await button(page, 'Send Code').click()

    await expectVerified(page)
    await expect(input(page, 'Email')).toHaveValue(email)
  })

  test('should lead from the code page to the user page, verified in another tab', async ({ page, context }) => {
    const email = await openCodePage(page)
    const code = await lastCodeFor(page.request, email)

    const otherTab = await context.newPage()
    await otherTab.goto('/control-panel')
    await enterCode(otherTab, code)
    await expectVerified(otherTab)
    await enterCode(page, code)
    await expect(page.getByText('Your session has expired.')).toBeVisible()
    await button(page, 'Send a new code').click()

    await expectVerified(page)
  })
})

test.describe('too many codes', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 429'] })

  test('should refuse a sixth code, but still take the fifth', async ({ page }) => {
    const email = await openCodePage(page)

    for (let i = 2; i <= 5; i++) await resendCode(page)
    await button(page, 'Send a new code').click()
    await expectToast(page, 'Too many requests')

    await enterRightCode(page, email)
    await expectVerified(page)
  })

  test('should keep the email when too many codes were sent', async ({ page }) => {
    const email = await openCodePage(page)
    for (let i = 2; i <= 5; i++) {
      await expect(await page.request.post('/auth/verification/request')).toBeOK()
    }

    await button(page, 'Change email').click()
    await input(page, 'New Email').fill(newEmail())
    await button(page, 'Send Code').click()
    await expectToast(page, 'Too many requests')

    await button(page, 'Cancel').click()
    await enterRightCode(page, email)
    await expectVerified(page)
    await page.reload()
    await expect(input(page, 'Email')).toHaveValue(email)
  })

  test('should lock the keypad when no code and no attempts are left', async ({ page }) => {
    const email = await openCodePage(page)
    for (let i = 2; i <= 5; i++) {
      await expect(await page.request.post('/auth/verification/request')).toBeOK()
    }

    for (const left of [2, 1, 0]) {
      await enterWrongCode(page, email)
      await expectAttemptsLeft(page, left)
    }
    await button(page, 'Send a new code').click()
    await expectToast(page, 'Too many requests')
    await expectKeypadLocked(page)
    await expect(button(page, 'Send a new code')).toBeDisabled()

    await page.reload()
    await expect(page.getByText('You have requested too many verification codes.')).toBeVisible()
    await expectKeypadLocked(page)
    await expect(button(page, 'Send a new code')).toBeDisabled()
  })
})

test.describe('no connection', () => {
  test.use({ allowedErrors: ['status of 401', 'ERR_INTERNET_DISCONNECTED', 'ERR_FAILED'] })

  test('should take the code once the connection is back', async ({ page, context }) => {
    const email = await openCodePage(page)
    const code = await lastCodeFor(page.request, email)

    await context.setOffline(true)
    await enterCode(page, code)
    await expectToast(page, 'Could not test the verification code', { timeout: 15_000 })
    await expectAttemptsLeft(page, 3)

    await context.setOffline(false)
    await enterCode(page, code)
    await expectVerified(page)
  })

  test('should send a new code once the connection is back', async ({ page, context }) => {
    const email = await openCodePage(page)

    await context.setOffline(true)
    await button(page, 'Send a new code').click()
    await expectToast(page, 'Could not request verification', { timeout: 15_000 })

    await context.setOffline(false)
    await resendCode(page)
    await enterRightCode(page, email)
    await expectVerified(page)
  })

  test('should change the email once the connection is back', async ({ page, context }) => {
    await openCodePage(page)
    const email = newEmail()

    await button(page, 'Change email').click()
    await input(page, 'New Email').fill(email)
    await context.setOffline(true)
    await button(page, 'Send Code').click()
    await expectToast(page, 'Could not change the email', { timeout: 15_000 })

    await context.setOffline(false)
    await button(page, 'Send Code').click()
    await expect(page.getByText(email)).toBeVisible()
    await enterRightCode(page, email)
    await expectVerified(page)
  })

  test('should take the code even if its state could not be loaded', async ({ page }) => {
    await page.route('**/auth/verification/context', (route) => route.abort())
    const email = await openCodePage(page)
    await expectToast(page, 'Could not load the verification context', { timeout: 15_000 })

    await enterRightCode(page, email)
    await expectVerified(page)
  })
})

/** Opens the page as a new user who has just signed up, and returns the email */
async function openCodePage(page: Page) {
  const email = newEmail()
  await signUp(page.request, email)
  await page.goto('/control-panel')
  await expect(page.getByText(email)).toBeVisible()
  return email
}

async function enterRightCode(page: Page, email: string) {
  await enterCode(page, await lastCodeFor(page.request, email))
}

async function enterWrongCode(page: Page, email: string) {
  const code = await lastCodeFor(page.request, email)
  await enterCode(page, `${(Number(code[0]) + 1) % 10}${code.slice(1)}`)
}

async function resendCode(page: Page) {
  const response = page.waitForResponse('**/auth/verification/request')
  await button(page, 'Send a new code').click()
  expect((await response).status()).toBe(200)
  await expect(page.getByText('A new verification code has been sent to your email.')).toBeVisible()
}

async function logOut(page: Page) {
  const response = page.waitForResponse('**/auth/logout')
  await button(page, 'Log out').click()
  await response
}

/** The browser drops the cookie of the code at the moment the code expires */
async function codeExpires(page: Page) {
  await page.context().clearCookies({ name: 'verificationToken' })
}

function enteredCode(page: Page) {
  return page.getByRole('group', { name: 'Entered code' })
}

async function expectAttemptsLeft(page: Page, count: number) {
  await expect(page.getByRole('img', { name: `Attempts left: ${count}`, exact: true })).toBeVisible()
}

async function expectKeypadLocked(page: Page) {
  await expect(button(page, '1')).toBeDisabled()
  await expect(button(page, 'Clear')).toBeDisabled()
}

async function expectVerified(page: Page) {
  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
}
