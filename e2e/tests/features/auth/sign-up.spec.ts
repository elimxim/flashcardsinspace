import type { Page } from '@playwright/test'
import { logIn, newEmail, PASSWORD } from '../../helpers/account.ts'
import { lastCodeFor } from '../../helpers/e2e-api.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, expectToast, input, pickLanguage } from '../../helpers/ui.ts'

test('should sign up with the emailed code', async ({ page }) => {
  const email = newEmail()

  await openForm(page, { Email: email })
  await button(page, 'Sign Up').click()
  await expectCodePage(page)
  await enterCode(page, email)

  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
  await page.reload()
  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
  await expect(input(page, 'Name')).toHaveValue('Stacy')
  await expect(input(page, 'Email')).toHaveValue(email)
  await expect(input(page, 'Language')).toHaveValue('English')
})

test('should save the name and the email without spaces and capital letters', async ({ page }) => {
  const email = newEmail()

  await openForm(page, { Name: '  Stacy  ', Email: `  ${email.toUpperCase()}  ` })
  await button(page, 'Sign Up').click()
  await expectCodePage(page)
  await enterCode(page, email)

  await expect(input(page, 'Name')).toHaveValue('Stacy')
  await expect(input(page, 'Email')).toHaveValue(email)
})

test('should mark every empty field and send nothing', async ({ page }) => {
  const sent = signupRequests(page)

  await page.goto('/signup')
  await input(page, 'Name').fill('   ')
  await button(page, 'Sign Up').click()

  for (const field of ['Name', 'Email', 'Language', 'Password', 'Confirm Password']) {
    await expect(marked(page, field)).toBeVisible()
  }
  await expect(button(page, 'Sign Up')).toBeDisabled()

  await pickLanguage(page)
  await expect(marked(page, 'Language')).toBeHidden()
  // a new password clears the mark of its confirmation too, so it comes last
  for (const field of ['Name', 'Email', 'Confirm Password', 'Password'] as const) {
    await expect(marked(page, field)).toBeVisible()
    await expect(button(page, 'Sign Up')).toBeDisabled()
    await input(page, field).fill(validForm()[field])
    await expect(marked(page, field)).toBeHidden()
  }
  await expect(button(page, 'Sign Up')).toBeEnabled()
  expect(sent).toEqual([])
})

test('should explain every wrong value until it is changed', async ({ page }) => {
  const wrongEmail =
    'This email seems to be lost in a cosmic dust cloud. Please check the format'
  const shortPassword =
    'Your password must be stronger than a piece of space junk. Please use 6 or more characters'
  const longPassword =
    'This secret is expanding faster than the universe! Please keep it under 64 characters'
  const cases = [
    ['Name', 'Stacy!', 'Please use only letters, numbers, dashes, underscores, and spaces'],
    [
      'Name',
      'S'.repeat(65),
      'This username is expanding faster than the universe! Please keep it under 64 characters',
    ],
    ['Email', 'stacy', wrongEmail],
    ['Email', 'stacy@test', wrongEmail],
    ['Password', 'Pass1', shortPassword],
    ['Password', 'P'.repeat(65), longPassword],
    [
      'Password',
      'Пароль-1',
      'Alien symbols detected! Please use only English letters, digits, spaces and keyboard symbols like !@#$%',
    ],
    ['Confirm Password', 'Password-2', 'The passwords do not match. Please try again'],
  ] as const
  const valid = validForm()
  const sent = signupRequests(page)

  await openForm(page, valid)
  for (const [field, value, message] of cases) {
    await input(page, field).fill(value)
    await button(page, 'Sign Up').click()
    await expect(page.getByText(message, { exact: true })).toBeVisible()
    await expect(button(page, 'Sign Up')).toBeDisabled()

    await input(page, field).fill(valid[field])
    await expect(page.getByText(message, { exact: true })).toBeHidden()
    await expect(button(page, 'Sign Up')).toBeEnabled()
  }
  expect(sent).toEqual([])

  await button(page, 'Sign Up').click()
  await expectCodePage(page)
})

test('should notice that the password was changed after its confirmation', async ({ page }) => {
  await openForm(page)
  await input(page, 'Password').fill('Password-2')
  await button(page, 'Sign Up').click()

  await expect(page.getByText('The passwords do not match. Please try again')).toBeVisible()
})

test('should show and hide the password', async ({ page }) => {
  await openForm(page)
  for (const field of ['Password', 'Confirm Password']) {
    const secret = input(page, field)
    await expect(secret).toHaveAttribute('type', 'password')
    // the one that is shown gets another name, so the next hidden one comes first
    await button(page, 'Show the password').first().click()
    await expect(secret).toHaveAttribute('type', 'text')
  }

  await button(page, 'Hide the password').first().click()
  await expect(input(page, 'Password')).toHaveAttribute('type', 'password')
  await expect(input(page, 'Confirm Password')).toHaveAttribute('type', 'text')
  await expect(input(page, 'Password')).toHaveValue(PASSWORD)
})

test('should find the language by a part of its name', async ({ page }) => {
  await page.goto('/signup')
  await input(page, 'Language').click()
  await input(page, 'Search...').fill('xyz')
  await expect(page.getByText('No signal from this language')).toBeVisible()

  await input(page, 'Search...').fill('ERMA')
  await expect(page.getByRole('listitem')).toHaveText(['German', 'Low German', 'Swiss German'])
  await page.getByText('German', { exact: true }).click()

  await expect(input(page, 'Language')).toHaveValue('German')
})

test('should pick the language with the keyboard', async ({ page }) => {
  const sent = signupRequests(page)

  await openForm(page)
  await input(page, 'Language').click()
  await input(page, 'Search...').fill('german')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(input(page, 'Language')).toHaveValue('German')
  expect(sent).toEqual([])
})

test('should keep the chosen language when the list is closed', async ({ page }) => {
  await openForm(page)
  await input(page, 'Language').click()
  await input(page, 'Search...').fill('german')
  await page.keyboard.press('Escape')
  await expect(input(page, 'Language')).toHaveValue('English')

  await input(page, 'Language').click()
  await expect(page.getByRole('listitem').first()).toBeVisible()
  await input(page, 'Name').click()
  await expect(page.getByRole('listitem')).toHaveCount(0)
  await expect(input(page, 'Language')).toHaveValue('English')
})

test('should lead to the login page', async ({ page }) => {
  await page.goto('/signup')
  await page.getByRole('link', { name: 'Login' }).click()

  await expect(button(page, 'Log in')).toBeVisible()
})

test('should not return to the form with the Back button', async ({ page }) => {
  await openForm(page)
  await button(page, 'Sign Up').click()
  await expectCodePage(page)

  await page.goBack()

  await expectCodePage(page)
  await expect(button(page, 'Sign Up')).toBeHidden()
})

test('should sign up once on a double click', async ({ page }) => {
  const sent = signupRequests(page)

  await openForm(page)
  await button(page, 'Sign Up').dblclick()

  await expectCodePage(page)
  expect(sent).toHaveLength(1)
})

test('should sign up with Enter, and once when it is pressed twice', async ({ page }) => {
  const sent = signupRequests(page)

  await openForm(page)
  await input(page, 'Confirm Password').press('Enter')
  await page.keyboard.press('Enter')

  await expectCodePage(page)
  expect(sent).toHaveLength(1)
})

test.describe('taken email', () => {
  test.use({ allowedErrors: ['status of 401', 'status of 409'] })

  test('should refuse a taken email and keep the form', async ({ page, request }) => {
    const email = newEmail()
    await logIn(request, email)

    await openForm(page, { Email: email.toUpperCase() })
    await button(page, 'Sign Up').click()

    await expectToast(page, 'This email is already taken')
    await expect(input(page, 'Name')).toHaveValue('Stacy')
    await expect(input(page, 'Email')).toHaveValue(email.toUpperCase())
    await expect(input(page, 'Language')).toHaveValue('English')
    await expect(input(page, 'Password')).toHaveValue(PASSWORD)
    await expect(input(page, 'Confirm Password')).toHaveValue(PASSWORD)

    await input(page, 'Email').fill(newEmail())
    await button(page, 'Sign Up').click()
    await expectCodePage(page)
  })
})

test.describe('no connection', () => {
  test.use({ allowedErrors: ['status of 401', 'ERR_INTERNET_DISCONNECTED', 'ERR_FAILED'] })

  test('should keep the form without connection and sign up when it is back', async ({
    page,
    context,
  }) => {
    await openForm(page)
    await context.setOffline(true)
    await button(page, 'Sign Up').click()
    await expectToast(page, 'Authentication is not successful', { timeout: 15_000 })

    await context.setOffline(false)
    await button(page, 'Sign Up').click()
    await expectCodePage(page)
  })

  test('should tell that the languages could not be loaded', async ({ page }) => {
    await page.route('**/api-public/languages', (route) => route.abort())
    await page.goto('/signup')

    await expectToast(page, 'Could not load data from server', { timeout: 15_000 })
  })
})

function validForm() {
  return { Name: 'Stacy', Email: newEmail(), Password: PASSWORD, 'Confirm Password': PASSWORD }
}

async function openForm(page: Page, values: Record<string, string> = {}) {
  await page.goto('/signup')
  for (const [field, value] of Object.entries({ ...validForm(), ...values })) {
    await input(page, field).fill(value)
  }
  await pickLanguage(page)
}

/** An invalid field gets an exclamation mark */
function marked(page: Page, field: string) {
  return page.getByText(`${field}!`, { exact: true })
}

async function expectCodePage(page: Page) {
  await expect(page.getByText('Complete your registration.')).toBeVisible()
}

async function enterCode(page: Page, email: string) {
  for (const digit of await lastCodeFor(page.request, email)) await button(page, digit).click()
}

function signupRequests(page: Page) {
  const urls: string[] = []
  page.on('request', (request) => {
    if (request.url().endsWith('/auth/signup')) urls.push(request.url())
  })
  return urls
}
