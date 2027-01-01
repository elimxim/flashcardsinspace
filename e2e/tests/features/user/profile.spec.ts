import type { Page } from '@playwright/test'
import { englishId } from '../../helpers/flashcards.ts'
import { expect, test } from '../../helpers/test.ts'
import { button, expectToast, input, marked, openFromMenu, pickLanguage, sentTo } from '../../helpers/ui.ts'

// the well-known user is shared, and these tests change the profile
test.beforeEach(async ({ api }) => {
  const profile = { name: 'Stacy', languageId: await englishId(api) }
  await expect(await api.patch('/api/users', { data: profile })).toBeOK()
})

test('should show who is logged in', async ({ page }) => {
  await openProfile(page)

  await expect(input(page, 'Name')).toHaveValue('Stacy')
  await expect(input(page, 'Email')).toHaveValue(/^stacy-\d+@test\.com$/)
  await expect(input(page, 'Language')).toHaveValue('English')
  await expect(page.getByText(`Registered at: ${new Date().toDateString()}`)).toBeVisible()
  await expect(page.getByText('Timezone: UTC')).toBeVisible()
})

test('should count the days since the registration', async ({ page }) => {
  const day = 24 * 60 * 60 * 1000

  await page.clock.install({ time: Date.now() + 1.5 * day })
  await openProfile(page)
  await expect(page.getByText(/\b1 day\b/)).toBeVisible()

  await page.clock.setSystemTime(Date.now() + 12.5 * day)
  await page.reload()
  await expect(page.getByText(/\b12 days\b/)).toBeVisible()
})

test('should save a new name and language', async ({ page }) => {
  await openProfile(page)
  await input(page, 'Name').fill('Captain Nova_42-x')
  await pickLanguage(page, 'German')
  await button(page, 'Save').click()

  await expectGreeting(page, 'Captain Nova_42-x')
  await expect(button(page, 'Save')).toBeDisabled()
  await expect(page.getByText(`Registered at: ${new Date().toDateString()}`)).toBeVisible()

  await page.reload()
  await expectGreeting(page, 'Captain Nova_42-x')
  await expect(input(page, 'Name')).toHaveValue('Captain Nova_42-x')
  await expect(input(page, 'Language')).toHaveValue('German')
})

test('should save a name of 64 characters', async ({ page }) => {
  const name = 'S'.repeat(64)

  await openProfile(page)
  await input(page, 'Name').fill(` ${name} `)
  await button(page, 'Save').click()

  await expectGreeting(page, name)
})

test('should not count the spaces around the name', async ({ page }) => {
  await openProfile(page)
  await input(page, 'Name').fill('  Stacy ')
  await expect(button(page, 'Save')).toBeDisabled()

  await input(page, 'Name').fill('  Nova ')
  await button(page, 'Save').click()

  await expectGreeting(page, 'Nova')
  await expect(input(page, 'Name')).toHaveValue('Nova')
  await expect(button(page, 'Save')).toBeDisabled()
})

test('should not let the user edit the email', async ({ page }) => {
  await openProfile(page)

  await expect(input(page, 'Email')).not.toBeEditable()
})

test('should refuse a wrong name until it is changed', async ({ page }) => {
  const cases = [
    ['', undefined],
    ['   ', undefined],
    ['Stacy!', 'Please use only letters, numbers, dashes, underscores, and spaces'],
    [
      'S'.repeat(65),
      'This username is expanding faster than the universe! Please keep it under 64 characters',
    ],
  ] as const
  const sent = sentTo(page, '/api/users')

  await openProfile(page)
  for (const [name, message] of cases) {
    await input(page, 'Name').fill(name)
    await button(page, 'Save').click()
    if (message) await expect(page.getByText(message, { exact: true })).toBeVisible()
    else await expect(marked(page, 'Name')).toBeVisible()
    await expect(button(page, 'Save')).toBeDisabled()

    await input(page, 'Name').fill('Nova')
    await expect(marked(page, 'Name')).toBeHidden()
    if (message) await expect(page.getByText(message, { exact: true })).toBeHidden()
    await expect(button(page, 'Save')).toBeEnabled()
  }
  await expectGreeting(page, 'Stacy')
  expect(sent).toEqual([])
})

test('should offer to save only when something is changed', async ({ page }) => {
  await openProfile(page)
  await expect(button(page, 'Save')).toBeDisabled()

  await input(page, 'Name').fill('Nova')
  await expect(button(page, 'Save')).toBeEnabled()
  await input(page, 'Name').fill('Stacy')
  await expect(button(page, 'Save')).toBeDisabled()

  await pickLanguage(page, 'German')
  await expect(button(page, 'Save')).toBeEnabled()
  await pickLanguage(page, 'English')
  await expect(button(page, 'Save')).toBeDisabled()
})

test('should save with Enter in the name field, but not in the language list', async ({ page }) => {
  const sent = sentTo(page, '/api/users')

  await openProfile(page)
  await input(page, 'Name').press('Enter')
  await input(page, 'Name').fill('Nova')
  await input(page, 'Language').click()
  await input(page, 'Search...').fill('german')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(input(page, 'Language')).toHaveValue('German')
  await expectGreeting(page, 'Stacy')
  expect(sent).toEqual([])

  await input(page, 'Name').press('Enter')
  await expectGreeting(page, 'Nova')
  expect(sent).toHaveLength(1)
})

test('should save once on a double click', async ({ page }) => {
  const sent = sentTo(page, '/api/users')

  await openProfile(page)
  await input(page, 'Name').fill('Nova')
  await button(page, 'Save').dblclick()

  await expectGreeting(page, 'Nova')
  expect(sent).toHaveLength(1)
})

test('should keep what is typed during a slow save', async ({ page }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await openProfile(page)
  await page.route(
    '**/api/users',
    async (route) => {
      await connected
      await route.continue()
    },
    { times: 1 },
  )

  await input(page, 'Name').fill('Nova')
  await button(page, 'Save').click()
  await input(page, 'Name').fill('Nova Prime')
  connect()
  await expectGreeting(page, 'Nova')
  await expect(input(page, 'Name')).toHaveValue('Nova Prime')

  await button(page, 'Save').click()
  await expectGreeting(page, 'Nova Prime')
})

test('should show the form when the languages arrive late', async ({ page }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.clock.install()
  await page.route('**/api-public/languages', async (route) => {
    await connected
    await route.continue()
  })

  await page.goto('/user')
  await expectGreeting(page, 'Stacy')
  await page.clock.fastForward(15_000)
  await expect(button(page, 'Save')).toBeHidden()
  connect()

  await expect(input(page, 'Language')).toHaveValue('English')
})

test('should forget the changes that were not saved', async ({ page }) => {
  await openProfile(page)
  await input(page, 'Name').fill('Nova')
  await pickLanguage(page, 'German')
  await openFromMenu(page, 'Control Panel')
  await openFromMenu(page, 'User')

  await expectGreeting(page, 'Stacy')
  await expect(input(page, 'Name')).toHaveValue('Stacy')
  await expect(input(page, 'Language')).toHaveValue('English')
})

test('should change only what was edited, and take over the changes of another tab', async ({
  page,
  context,
}) => {
  await openProfile(page)
  const otherTab = await context.newPage()
  await openProfile(otherTab)
  await pickLanguage(otherTab, 'German')
  await button(otherTab, 'Save').click()
  await expect(button(otherTab, 'Save')).toBeDisabled()

  await input(page, 'Name').fill('Nova')
  await button(page, 'Save').click()
  await expectGreeting(page, 'Nova')
  await expect(input(page, 'Language')).toHaveValue('German')
  await expect(button(page, 'Save')).toBeDisabled()

  await pickLanguage(otherTab, 'French')
  await button(otherTab, 'Save').click()
  await expectGreeting(otherTab, 'Nova')
  await expect(input(otherTab, 'Name')).toHaveValue('Nova')
})

test.describe('in another timezone', () => {
  test.use({ timezoneId: 'Asia/Tokyo' })

  test('should take over the timezone of the browser', async ({ page, browser, session }) => {
    await openProfile(page)
    await expect(page.getByText('Timezone: Asia/Tokyo')).toBeVisible()
    await input(page, 'Name').fill('Nova')
    await button(page, 'Save').click()
    await expectGreeting(page, 'Nova')
    await expect(page.getByText('Timezone: Asia/Tokyo')).toBeVisible()

    const device = await browser.newContext({ storageState: session, timezoneId: 'Europe/Berlin' })
    const devicePage = await device.newPage()
    await devicePage.goto(new URL('/user', page.url()).href)
    await expect(devicePage.getByText('Timezone: Europe/Berlin')).toBeVisible()
    await device.close()
  })
})

test.describe('without connection', () => {
  test.use({ allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'ERR_FAILED'] })

  test('should keep the changes and save them when it is back', async ({ page, context }) => {
    await openProfile(page)
    await input(page, 'Name').fill('Nova')
    await pickLanguage(page, 'German')
    await context.setOffline(true)
    await button(page, 'Save').click()
    await expectToast(page, 'Could not update the user', { timeout: 15_000 })
    await expectGreeting(page, 'Stacy')
    await expect(input(page, 'Name')).toHaveValue('Nova')
    await expect(input(page, 'Language')).toHaveValue('German')

    await context.setOffline(false)
    await button(page, 'Save').click()
    await expectGreeting(page, 'Nova')
  })

  test('should tell that the languages could not be loaded, and show the form after a reload', async ({
    page,
  }) => {
    await page.route('**/api-public/languages', (route) => route.abort())
    await page.goto('/user')
    await expectToast(page, 'Could not load data from server', { timeout: 15_000 })
    await expectGreeting(page, 'Stacy')
    await expect(button(page, 'Save')).toBeHidden()

    await page.unroute('**/api-public/languages')
    await page.reload()
    await expect(input(page, 'Language')).toHaveValue('English')
  })
})

async function openProfile(page: Page) {
  await page.goto('/user')
  await expect(button(page, 'Save')).toBeVisible()
}

async function expectGreeting(page: Page, name: string) {
  await expect(page.getByRole('heading', { name: `Welcome aboard, ${name}!`, exact: true })).toBeVisible()
}
