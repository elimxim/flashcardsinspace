import type { Locator, Page } from '@playwright/test'
import {
  createFlashcardSet,
  expectStages,
  fillNewSet,
  newSetWindow,
  openControlPanel,
  openSidebar,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, expectToast, input, marked, pickLanguage, sentTo } from '../../../helpers/ui.ts'

test('should create the first set with a click on the planet', async ({ page }) => {
  await openPlanet(page)
  const { x, y } = await belowTheWords(page)
  await page.mouse.click(x, y)
  await create(page, 'Planets')

  await expectOpen(page, 'Planets')
  await expect(planet(page)).toBeHidden()
})

test('should create the first set with the keyboard only', async ({ page }) => {
  await openPlanet(page)
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await expect(input(modal, 'Name')).toBeFocused()
  await page.keyboard.type('Planets')
  await page.keyboard.press('Tab')
  await page.keyboard.press('ArrowDown')
  await expect(input(modal, 'Search...')).toBeFocused()
  await page.keyboard.type('germ')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(input(modal, 'Language')).toHaveValue('German')
  await page.keyboard.press('Enter')

  await expect(modal).toBeHidden()
  await expectOpen(page, 'Planets')
  await expect(page.getByText('German').filter({ visible: true })).toBeVisible()
})

test('should create a set with the plus button of the sidebar', async ({ page, api }) => {
  await createSet(api, 'Stars')
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await button(sidebar, 'Create New Flashcard Set').click()
  await create(page, 'Planets')

  await expectOpen(page, 'Planets')
  await expectSets(sidebar, ['Planets', 'Stars'])
})

test('should create a set with the card at the end of the list', async ({ page, api }) => {
  await createSet(api, 'Stars')
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await button(sidebar, 'New flashcard set').click()
  await create(page, 'Planets')

  await expectOpen(page, 'Planets')
  await expectSets(sidebar, ['Planets', 'Stars'])
})

test('should open the new set, which is empty, also after a reload', async ({ page, api }) => {
  await createSet(api, 'Stars', { WR: ['Rigel'], S1: ['Vega'], S3: ['Sirius'] })
  await openControlPanel(page)
  await expectStages(page, { 1: 1, 3: 1 })
  await button(await openSidebar(page), 'Create New Flashcard Set').click()
  await create(page, 'Planets', 'German')

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectOpen(page, 'Planets')
    await expectStages(page, {})
    await expect(button(page, 'Waiting Room')).toBeDisabled()
    await expect(setCard(page, 'Planets')).toHaveText(/^\s*Planets\s*German\s*0\s*$/)
    await expect(setCard(page, 'Planets')).toHaveAttribute('aria-current', 'true')
    await expect(setCard(page, 'Stars')).toHaveText(/^\s*Stars\s*English\s*3\s*$/)
  }
})

test('should put a new set at the top, and order the sets by name after a reload', async ({
  page,
  api,
}) => {
  await createSet(api, 'Moons')
  await createSet(api, 'Stars')
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await button(sidebar, 'Create New Flashcard Set').click()
  await create(page, 'Planets')
  await expectSets(sidebar, ['Planets', 'Moons', 'Stars'])

  await page.reload()
  await expectSets(sidebar, ['Moons', 'Planets', 'Stars'])
})

test('should allow two sets with the same name', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await button(sidebar, 'Create New Flashcard Set').click()
  await create(page, 'Planets')

  await expect(button(page, 'Waiting Room')).toBeDisabled()
  await expectSets(sidebar, ['Planets', 'Planets'])
})

test('should refuse a wrong name and a missing language until they are changed', async ({ page }) => {
  const cases = [
    ['   ', undefined],
    ['Planets!', 'Please use only letters, numbers, dashes, underscores, and spaces'],
    ['P'.repeat(65), 'Too long. Maximum 64 characters'],
  ] as const
  const sent = sentTo(page, '/api/flashcard-sets', 'POST')
  await openPlanet(page)
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)

  await button(modal, 'Create').click()
  await expect(marked(page, 'Name')).toBeVisible()
  await expect(marked(page, 'Language')).toBeVisible()
  await expect(button(modal, 'Create')).toBeDisabled()
  await pickLanguage(modal)
  await expect(marked(page, 'Language')).toBeHidden()

  for (const [name, message] of cases) {
    await input(modal, 'Name').fill(name)
    await button(modal, 'Create').click()
    await expect(marked(page, 'Name')).toBeVisible()
    if (message) await expect(modal.getByText(message, { exact: true })).toBeVisible()
    await expect(button(modal, 'Create')).toBeDisabled()

    await input(modal, 'Name').fill('Planets')
    await expect(marked(page, 'Name')).toBeHidden()
    if (message) await expect(modal.getByText(message, { exact: true })).toBeHidden()
    await expect(button(modal, 'Create')).toBeEnabled()
  }
  expect(sent).toEqual([])

  await button(modal, 'Create').click()
  await expectOpen(page, 'Planets')
})

test('should take a name of 64 characters, without the spaces around it', async ({ page }) => {
  const name = `Planets_42 - ${'x'.repeat(51)}`

  await openPlanet(page)
  await createFlashcardSet(page, `  ${name} `)

  await expectOpen(page, name)
})

test('should create nothing when the window is closed, and forget what was typed', async ({ page }) => {
  const sent = sentTo(page, '/api/flashcard-sets', 'POST')
  await openPlanet(page)
  const modal = newSetWindow(page)
  const ways = [
    () => button(modal, 'Cancel').click(),
    () => button(modal, 'Close').click(),
    () => page.keyboard.press('Escape'),
    () => button(modal, 'Cancel').press('Enter'),
  ]

  for (const close of ways) {
    await button(page, 'Create a new flashcard set').press('Enter')
    await expect(input(modal, 'Name')).toHaveValue('')
    await expect(input(modal, 'Language')).toHaveValue('')
    await expect(page.getByText(/^(Name|Language)!$/)).toHaveCount(0)
    await fillNewSet(modal, 'Planets!')
    await button(modal, 'Create').click()
    await expect(marked(page, 'Name')).toBeVisible()
    await input(modal, 'Name').fill('Planets')
    await close()
    await expect(modal).toBeHidden()
  }
  expect(sent).toEqual([])
  await page.reload()
  await expect(button(page, 'Create a new flashcard set')).toBeVisible()
})

test('should create the set with Enter, but not while the language is chosen', async ({ page }) => {
  const sent = sentTo(page, '/api/flashcard-sets', 'POST')
  await openPlanet(page)
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await input(modal, 'Name').fill('Planets')
  await input(modal, 'Language').click()
  await input(modal, 'Search...').fill('german')
  await page.keyboard.press('Enter')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(input(modal, 'Language')).toHaveValue('German')
  await expect(marked(page, 'Language')).toBeHidden()
  expect(sent).toEqual([])

  await input(modal, 'Name').press('Enter')
  await expect(modal).toBeHidden()
  await expectOpen(page, 'Planets')
})

test('should close only the language list with Escape', async ({ page }) => {
  await openPlanet(page)
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await fillNewSet(modal, 'Planets')
  await input(modal, 'Language').click()
  await input(modal, 'Search...').fill('german')
  await page.keyboard.press('Escape')
  await expect(input(modal, 'Language')).toHaveValue('English')

  await button(modal, 'Create').click()
  await expectOpen(page, 'Planets')
})

test('should create one set on a double click', async ({ page }) => {
  await openPlanet(page)
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await fillNewSet(modal, 'Planets')
  await button(modal, 'Create').dblclick()

  await expectOpen(page, 'Planets')
  await page.reload()
  await expectSets(await openSidebar(page), ['Planets'])
})

test('should keep the window until a slow save is done', async ({ page }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await openPlanet(page)
  await page.route('**/api/flashcard-sets', async (route) => {
    await connected
    await route.continue()
  })
  await button(page, 'Create a new flashcard set').press('Enter')
  const modal = newSetWindow(page)
  await fillNewSet(modal, 'Planets')
  await button(modal, 'Create').click()
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(input(modal, 'Name')).toHaveValue('Planets')
  connect()

  await expectOpen(page, 'Planets')
  await expect(modal).toBeHidden()
  await openSidebar(page)
  await expect(modal).toBeHidden()
})

test('should not go back to the old set when its data arrives late', async ({ page, api }) => {
  await createSet(api, 'Stars', { S1: ['Vega'] })
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route(/\/flashcards\?page=0$/, async (route) => {
    await connected
    await route.continue()
  })
  await page.goto('/control-panel')
  await button(await openSidebar(page), 'Create New Flashcard Set').click()
  await create(page, 'Planets')
  await expectOpen(page, 'Planets')
  const arrived = page.waitForResponse(/\/flashcards\?page=0$/)
  connect()
  await arrived

  await expectStages(page, {})
  await expectOpen(page, 'Planets')
})

test('should show a picture that is added right after creating the first set', async ({ page }) => {
  await openPlanet(page)
  await createFlashcardSet(page, 'Planets')
  await button(page, 'Add Flashcard').click()
  const modal = dialog(page, 'New Flashcard')
  const frontSide = modal.getByRole('group', { name: 'Front side' })
  await input(modal, 'Front side').fill('Mars')
  await input(modal, 'Back side').fill('The red one')
  await button(frontSide, 'Picture options').click()
  const chooser = page.waitForEvent('filechooser')
  await button(frontSide, 'Choose a picture').click()
  await (await chooser).setFiles({
    name: 'mars.png',
    mimeType: 'image/png',
    buffer: await page.screenshot(),
  })
  await expect(button(frontSide, 'View the picture')).toBeEnabled()
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()

  await button(page, 'Gallery').click()
  await expect(page.getByRole('img', { name: 'Mars' })).toBeVisible()
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'status of 400'] })

  test('should keep the window without connection, and create one set when it is back', async ({
    page,
    context,
  }) => {
    await openPlanet(page)
    await button(page, 'Create a new flashcard set').press('Enter')
    const modal = newSetWindow(page)
    await fillNewSet(modal, 'Planets', 'German')
    await context.setOffline(true)
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not create the flashcard set', { timeout: 15_000 })
    await expect(input(modal, 'Name')).toHaveValue('Planets')
    await expect(input(modal, 'Language')).toHaveValue('German')

    await context.setOffline(false)
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await page.reload()
    await expectOpen(page, 'Planets')
    await expectSets(await openSidebar(page), ['Planets'])
  })

  test('should not offer to create the set again when only its day could not be loaded', async ({
    page,
  }) => {
    await openPlanet(page)
    await page.route('**/chrono/sync', (route) => route.fulfill({ status: 400, json: {} }))
    await button(page, 'Create a new flashcard set').press('Enter')
    const modal = newSetWindow(page)
    await fillNewSet(modal, 'Planets')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not load data from server')
    await expect(modal).toBeHidden()
    await expectOpen(page, 'Planets')

    await page.unroute('**/chrono/sync')
    await page.reload()
    await expectOpen(page, 'Planets')
    await expectSets(await openSidebar(page), ['Planets'])
  })

  test('should create a set and show all of them when they could not be loaded before', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Stars')
    await page.route(
      '**/api/flashcard-sets',
      (route) => route.fulfill({ status: 400, json: {} }),
      { times: 1 },
    )
    await page.goto('/control-panel')
    await expectToast(page, 'Could not load data from server')
    await createFlashcardSet(page, 'Planets')

    await expectOpen(page, 'Planets')
    await expectSets(await openSidebar(page), ['Planets', 'Stars'])
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should create sets with a tap on the planet and on the plus button', async ({ page }) => {
    await openPlanet(page)
    const { x, y } = await belowTheWords(page)
    await page.touchscreen.tap(x, y)
    await create(page, 'Planets')
    await expectOpen(page, 'Planets')

    const sidebar = await openSidebar(page)
    await button(sidebar, 'Create New Flashcard Set').tap()
    await create(page, 'Stars')
    await expectSets(sidebar, ['Stars', 'Planets'])
    await button(page, 'Close the sidebar').tap()
    await expectOpen(page, 'Stars')
  })
})

async function openPlanet(page: Page) {
  await page.goto('/control-panel')
  await expect(planet(page)).toBeVisible()
}

/** The words above the planet's edge */
function planet(page: Page) {
  return page.getByText('CREATE A NEW FLASHCARD SET', { exact: true })
}

/** The planet is a drawing, so it has no name to find it by */
async function belowTheWords(page: Page) {
  const words = (await planet(page).boundingBox())!
  return { x: words.x + words.width / 2, y: words.y + words.height + 20 }
}

async function create(page: Page, name: string, language?: string) {
  const modal = newSetWindow(page)
  await fillNewSet(modal, name, language)
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
}

async function expectOpen(page: Page, name: string) {
  await expect(page.getByRole('heading', { name, exact: true })).toBeVisible()
}

function setCard(page: Page, name: string) {
  return page.getByRole('complementary').getByRole('button', { name: new RegExp(`^${name}\\b`) })
}

async function expectSets(sidebar: Locator, names: string[]) {
  const cards = sidebar.getByRole('button').filter({ hasText: /English|German/ })
  await expect(cards).toHaveText(names.map((name) => new RegExp(`^\\s*${name}\\s*(English|German)`)))
}
