import type { Page } from '@playwright/test'
import { logIn, newEmail } from '../../helpers/account.ts'
import { makeCommander } from '../../helpers/e2e-api.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button } from '../../helpers/ui.ts'

const TYPES = ['Success', 'Error', 'Info', 'Warning']

test('should bake a toast of every type for a commander', async ({ page }) => {
  await openAsCommander(page)
  await expect(page.getByRole('heading', { name: 'What would you like to bake today?' })).toBeVisible()

  for (const type of TYPES) {
    await button(page, type).click()
    const newest = page.getByRole('alert').first()
    const icon = newest.getByRole('img', { name: type.toLowerCase(), exact: true })
    await expect(icon.getByRole('img', { includeHidden: true })).toBeVisible()
  }
  await expect(page.getByRole('alert')).toHaveCount(TYPES.length)
})

test('should bake another toast on every tap', async ({ page }) => {
  await openAsCommander(page)

  for (let count = 1; count <= 4; count++) {
    await button(page, 'Success').click()
    await expect(page.getByRole('alert')).toHaveCount(count)
  }
  const texts = await page.getByRole('alert').allInnerTexts()
  expect(new Set(texts).size).toBe(4)
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, hasTouch: true })

  test('should leave the buttons free of toasts', async ({ page }) => {
    await openAsCommander(page)

    for (const type of TYPES) await button(page, type).tap()
    await expect(page.getByRole('alert')).toHaveCount(TYPES.length)
    const lowestToast = (await page.getByRole('alert').last().boundingBox())!
    const highestButton = (await button(page, 'Success').boundingBox())!
    expect(lowestToast.y + lowestToast.height).toBeLessThan(highestButton.y)
  })
})

test('should keep everyone but a commander out of the bakery', async ({ page }) => {
  await page.goto('/bakery')
  await expect(button(page, 'Sign Up')).toBeVisible()

  await logIn(page.request, newEmail())
  await page.goto('/bakery')
  await expect(page).toHaveTitle(/Control Panel/)
  await expect(button(page, 'Success')).toHaveCount(0)
})

async function openAsCommander(page: Page) {
  const email = newEmail()
  await logIn(page.request, email)
  await makeCommander(page.request, email)
  await page.goto('/bakery')
}
