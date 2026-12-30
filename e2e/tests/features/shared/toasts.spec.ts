import type { Page } from '@playwright/test'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, input, openFromMenu, toast } from '../../helpers/ui.ts'

const REFUSED = 'Could not request verification'
const LIMITED = 'Too many requests'

test.use({ allowedErrors: ['status of 401', 'status of 400', 'status of 429'] })

test('should put the newest toast on top and keep the others after a page change', async ({ page }) => {
  await openForm(page)

  await fail(page, 400, REFUSED)
  await fail(page, 429, LIMITED)
  await expectBelow(page, LIMITED, REFUSED)

  await openFromMenu(page, 'Get Help')
  await expect(page).toHaveTitle(/Get Help/)
  await dismissUpper(page, LIMITED, REFUSED)
})

test('should close every toast when its own time is over', async ({ page }) => {
  await openForm(page)

  await fail(page, 400, REFUSED)
  await page.clock.fastForward(2_000)
  await fail(page, 429, LIMITED)

  await page.clock.fastForward(2_000)
  await expect(toast(page, REFUSED)).toBeHidden()
  await toast(page, LIMITED).hover()
  await page.mouse.move(0, 0)
  await page.clock.fastForward(2_000)
  await expect(toast(page, LIMITED)).toBeHidden()
})

test('should dismiss one toast and move the others up', async ({ page }) => {
  await openForm(page)
  await fail(page, 400, REFUSED)
  await fail(page, 429, LIMITED)

  await dismissUpper(page, LIMITED, REFUSED)
})

test('should not double the same toast', async ({ page }) => {
  await openForm(page)
  await fail(page, 400, REFUSED)
  await fail(page, 429, LIMITED)
  await fail(page, 400, REFUSED)

  await expect(page.getByRole('alert').first()).toContainText(REFUSED)
  // the old one must go at once, and not only when its time is over
  await expect(page.getByRole('alert')).toHaveCount(2, { timeout: 2_000 })
})

test('should keep all toasts while the mouse is over one of them', async ({ page }) => {
  await openForm(page)
  await fail(page, 400, REFUSED)
  await fail(page, 429, LIMITED)

  await toast(page, LIMITED).hover()
  await page.clock.fastForward(10_000)
  // by the time the first one is gone, the second one would be too
  await dismissUpper(page, LIMITED, REFUSED)

  await page.mouse.move(0, 0)
  await page.clock.fastForward(4_000)
  await expect(page.getByRole('alert')).toHaveCount(0)
})

/** Its button can cause two different toasts */
async function openForm(page: Page) {
  await page.clock.install()
  await page.goto('/email-confirmation')
  await input(page, 'Email').fill('stacy@test.com')
}

async function fail(page: Page, status: number, title: string) {
  await page.route('**/auth/verification/**', (route) => route.fulfill({ status }))
  await button(page, 'Send Code').click()
  await expect(toast(page, title)).toBeVisible()
}

/** Returns where the upper toast ends */
async function expectBelow(page: Page, upper: string, lower: string) {
  const { y, height } = (await toast(page, upper).boundingBox())!
  await expect.poll(() => topOf(page, lower)).toBeGreaterThan(y + height)
  return y + height
}

/** The lower toast must take the place of the upper one */
async function dismissUpper(page: Page, upper: string, lower: string) {
  const end = await expectBelow(page, upper, lower)
  await button(toast(page, upper), 'Dismiss').click()
  await expect(toast(page, upper)).toBeHidden()
  await expect.poll(() => topOf(page, lower)).toBeLessThan(end)
}

async function topOf(page: Page, title: string) {
  return (await toast(page, title).boundingBox())?.y
}
