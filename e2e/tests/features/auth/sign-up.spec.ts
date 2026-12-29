import { randomUUID } from 'node:crypto'
import { PASSWORD } from '../../helpers/account.ts'
import { lastCodeFor } from '../../helpers/e2e-api.ts'
import { expect, visitorTest as test } from '../../helpers/test.ts'
import { button, input, pickLanguage } from '../../helpers/ui.ts'

test('should sign up with the emailed code', async ({ page }) => {
  const email = `${randomUUID()}@test.com`

  await page.goto('/signup')
  await input(page, 'Name').fill('Stacy')
  await input(page, 'Email').fill(email)
  await pickLanguage(page)
  await input(page, 'Password').fill(PASSWORD)
  await input(page, 'Confirm Password').fill(PASSWORD)
  await button(page, 'Sign Up').click()
  await expect(page.getByText('Complete your registration.')).toBeVisible()
  for (const digit of await lastCodeFor(page.request, email)) {
    await button(page, digit).click()
  }

  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
  await page.reload()
  await expect(page.getByText('Welcome aboard, Stacy!')).toBeVisible()
})
