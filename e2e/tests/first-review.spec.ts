import { randomUUID } from 'node:crypto'
import { expect, type Locator, type Page, test } from '@playwright/test'
import { daysPassed, lastCodeFor } from './test-endpoints.ts'

const PASSWORD = 'Password-1'

test('should lead a new user from the sign-up to the first reviewed flashcard', async ({ page }) => {
  await signUp(page)
  await page.getByText('Control Panel', { exact: true }).click()
  await createFlashcardSet(page, 'Planets')
  await addFlashcard(page, 'The red planet', 'Mars')
  await launchFlashcards(page)
  // the first review is on the day after the launch
  await expect(button(page, 'Start Review')).toBeDisabled()

  const [flashcardSet] = await getJson<{ id: number }[]>(page, '/api/flashcard-sets')
  await daysPassed(page.request, flashcardSet.id, 1)
  await page.reload()
  await reviewFlashcard(page, 'The red planet', 'Mars')

  await expect(button(page, 'Start Review')).toBeDisabled()
  const setUrl = `/api/flashcard-sets/${flashcardSet.id}`
  expect(await getJson(page, `${setUrl}/flashcards`)).toMatchObject({
    content: [{ stage: 'S2', timesReviewed: 1 }],
  })
  const chrono = await page.request.post(`${setUrl}/chrono/sync`)
  expect(await chrono.json()).toMatchObject({ currDay: { status: 'COMPLETED' } })
})

async function signUp(page: Page) {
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
}

async function createFlashcardSet(page: Page, name: string) {
  // the planet itself is a drawing, and this is its button for the keyboard
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = page.getByRole('dialog', { name: 'New Flashcard Set', exact: true })
  await input(modal, 'Name').fill(name)
  await pickLanguage(modal)
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
}

async function addFlashcard(page: Page, front: string, back: string) {
  await button(page, 'Add Flashcard').click()
  const modal = page.getByRole('dialog', { name: 'New Flashcard', exact: true })
  await input(modal, 'Front side').fill(front)
  await input(modal, 'Back side').fill(back)
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
}

async function launchFlashcards(page: Page) {
  await button(page, 'Waiting Room').click()
  await button(page, 'Filters').click()
  await page.getByRole('button', { name: 'Move to S1' }).click()
  await page.getByRole('slider', { name: 'Slide to launch' }).hover()
  await page.mouse.down()
  await page.mouse.move(page.viewportSize()!.width, 0)
  await page.mouse.up()
  await expect(page.getByText('No flashcards are waiting')).toBeVisible()
  await button(page, 'Leave the waiting room').click()
}

async function reviewFlashcard(page: Page, front: string, back: string) {
  await button(page, 'Start Review').click()
  await page.getByText(front).click()
  await expect(page.getByText(back)).toBeVisible()
  await button(page, 'Know').click()
  await button(page, 'Finish Review').click()
}

async function pickLanguage(parent: Page | Locator) {
  await input(parent, 'Language').click()
  await parent.getByText('English', { exact: true }).click()
}

async function getJson<T>(page: Page, url: string): Promise<T> {
  const response = await page.request.get(url)
  await expect(response).toBeOK()
  return response.json()
}

function input(parent: Page | Locator, name: string) {
  return parent.getByRole('textbox', { name, exact: true })
}

function button(parent: Page | Locator, name: string) {
  return parent.getByRole('button', { name, exact: true })
}
