import {
  expectOpen,
  expectSets,
  expectStages,
  openControlPanel,
  openSetSettings,
  openSidebar,
  setCard,
  setSettings,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, expectToast, input, marked, pickLanguage, sentTo, toggle } from '../../../helpers/ui.ts'

test('should show the new name in the title, the sidebar and the gallery', async ({ page, api }) => {
  await createSet(api, 'Asteroids', { WR: ['Ceres'], S1: ['Vesta'], S3: ['Pallas'] })
  await createSet(api, 'Moons')
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await expectOpen(page, 'Asteroids')
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Planets')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectSets(sidebar, ['Planets', 'Moons'])

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectOpen(page, 'Planets')
    await expect(setCard(page, 'Planets')).toHaveText(/^\s*Planets\s*English\s*3\s*$/)
    await expect(setCard(page, 'Planets')).toHaveAttribute('aria-current', 'true')
    await expectStages(page, { 1: 1, 3: 1 })
  }
  await expectSets(sidebar, ['Moons', 'Planets'])
  await button(page, 'Gallery').click()
  await expectOpen(page, 'Planets')
})

test('should change the language', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await openSidebar(page)
  const modal = await openSetSettings(page)
  await expect(input(modal, 'Language')).toHaveValue('English')
  await pickLanguage(modal, 'German')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expect(setCard(page, 'Planets')).toHaveText(/^\s*Planets\s*German\s*0\s*$/)
    await openSetSettings(page)
    await expect(input(modal, 'Language')).toHaveValue('German')
    await expect(input(modal, 'Name')).toHaveValue('Planets')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
  }
})

test('should offer to save only a real change', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  const save = button(modal, 'Save')
  await expect(input(modal, 'Name')).toHaveValue('Planets')
  await expect(save).toBeDisabled()

  await input(modal, 'Name').fill('Moons')
  await expect(save).toBeEnabled()
  await input(modal, 'Name').fill(' Planets  ')
  await expect(save).toBeDisabled()
  await pickLanguage(modal, 'German')
  await expect(save).toBeEnabled()
  await pickLanguage(modal, 'English')
  await expect(save).toBeDisabled()
})

test('should bring the old values back when the window is closed', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'PATCH')
  await openControlPanel(page)
  const modal = setSettings(page)
  const ways = [
    () => button(modal, 'Cancel').click(),
    () => button(modal, 'Close').click(),
    () => page.keyboard.press('Escape'),
    () => button(modal, 'Cancel').press('Enter'),
  ]

  for (const close of ways) {
    await openSetSettings(page)
    await input(modal, 'Name').fill('Moons!')
    await button(modal, 'Save').click()
    await expect(marked(page, 'Name')).toBeVisible()
    await input(modal, 'Name').fill('Moons')
    await pickLanguage(modal, 'German')
    await close()
    await expect(modal).toBeHidden()
    await expectOpen(page, 'Planets')

    await openSetSettings(page)
    await expect(input(modal, 'Name')).toHaveValue('Planets')
    await expect(input(modal, 'Language')).toHaveValue('English')
    await expect(marked(page, 'Name')).toBeHidden()
    await expect(button(modal, 'Save')).toBeDisabled()
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
  }
  expect(sent).toEqual([])
})

test('should refuse a wrong name until it is changed', async ({ page, api }) => {
  const cases = [
    ['', undefined],
    ['   ', undefined],
    ['Moons!', 'Please use only letters, numbers, dashes, underscores, and spaces'],
    ['M'.repeat(65), 'Too long. Maximum 64 characters'],
  ] as const
  const setId = await createSet(api, 'Planets')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'PATCH')
  await openControlPanel(page)
  const modal = await openSetSettings(page)

  for (const [name, message] of cases) {
    await input(modal, 'Name').fill(name)
    await button(modal, 'Save').click()
    await expect(marked(page, 'Name')).toBeVisible()
    if (message) await expect(modal.getByText(message, { exact: true })).toBeVisible()
    await expect(button(modal, 'Save')).toBeDisabled()

    await input(modal, 'Name').fill('Moons')
    await expect(marked(page, 'Name')).toBeHidden()
    if (message) await expect(modal.getByText(message, { exact: true })).toBeHidden()
    await expect(button(modal, 'Save')).toBeEnabled()
  }
  expect(sent).toEqual([])

  await button(modal, 'Save').click()
  await expectOpen(page, 'Moons')
})

test('should take a new name of 64 characters, without the spaces around it', async ({
  page,
  api,
}) => {
  const name = `Planets_42 - ${'x'.repeat(51)}`
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill(`  ${name} `)
  await button(modal, 'Save').click()

  await expect(modal).toBeHidden()
  await expectOpen(page, name)
})

test('should show the values of the other set after switching to it', async ({ page, api }) => {
  await createSet(api, 'Moons')
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await openSidebar(page)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Comets')
  await pickLanguage(modal, 'German')
  await button(modal, 'Save').click()
  await expectOpen(page, 'Comets')
  await openSetSettings(page)
  await input(modal, 'Name').fill('Stars')
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()

  await setCard(page, 'Planets').click()
  await expectOpen(page, 'Planets')
  await openSetSettings(page)
  await expect(input(modal, 'Name')).toHaveValue('Planets')
  await expect(input(modal, 'Language')).toHaveValue('English')
  await input(modal, 'Name').fill('Dwarfs')
  await button(modal, 'Save').click()
  await expectOpen(page, 'Dwarfs')

  await setCard(page, 'Comets').click()
  await expectOpen(page, 'Comets')
  await openSetSettings(page)
  await expect(input(modal, 'Name')).toHaveValue('Comets')
  await expect(input(modal, 'Language')).toHaveValue('German')
})

test('should save with Enter, but not while the language is chosen', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'PATCH')
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await expect(input(modal, 'Name')).toBeFocused()
  await page.keyboard.press('Enter')
  await input(modal, 'Name').fill('Moons')
  await input(modal, 'Language').click()
  await input(modal, 'Search...').fill('german')
  await page.keyboard.press('Enter')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(input(modal, 'Language')).toHaveValue('German')
  expect(sent).toEqual([])

  await input(modal, 'Name').press('Enter')
  await expect(modal).toBeHidden()
  await expectOpen(page, 'Moons')
})

test('should keep the window until a slow change is saved', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route(`**/api/flashcard-sets/${setId}`, async (route) => {
    await connected
    await route.continue()
  })
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Moons')
  await button(modal, 'Save').click()
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await expect(button(modal, 'Remove')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(input(modal, 'Name')).toHaveValue('Moons')
  connect()

  await expectOpen(page, 'Moons')
  await expect(modal).toBeHidden()
  await openSidebar(page)
  await expect(modal).toBeHidden()
})

test('should open the window and save once on a double click', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'PATCH')
  await openControlPanel(page)
  await button(page, 'Edit Flashcard Set').dblclick()
  const modal = setSettings(page)
  await input(modal, 'Name').fill('Moons')
  await button(modal, 'Save').dblclick()

  await expect(modal).toBeHidden()
  await expectOpen(page, 'Moons')
  expect(sent).toHaveLength(1)
})

test('should change only what was edited, and keep the changes of another tab', async ({
  page,
  context,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await openControlPanel(page)
  const otherTab = await context.newPage()
  await openControlPanel(otherTab)
  const otherModal = await openSetSettings(otherTab)
  await pickLanguage(otherModal, 'German')
  await toggle(otherModal, /^Suspended/).locator('..').click()
  await button(otherModal, 'Save').click()
  await expect(otherModal).toBeHidden()

  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Moons')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()

  await page.reload()
  await expectOpen(page, 'Moons')
  await openSetSettings(page)
  await expect(input(modal, 'Language')).toHaveValue('German')
  await expect(toggle(modal, /^Suspended/)).toBeChecked()
})

test('should have no settings without a set', async ({ page }) => {
  await page.goto('/control-panel')
  await expect(button(page, 'Create a new flashcard set')).toBeVisible()
  await expect(button(page, 'Edit Flashcard Set')).toBeDisabled()
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'status of 400', 'status of 404'] })

  test('should keep the change without connection, and save it when it is back', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    const modal = await openSetSettings(page)
    await input(modal, 'Name').fill('Moons')
    await pickLanguage(modal, 'German')
    await context.setOffline(true)
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard set', { timeout: 15_000 })
    await expect(input(modal, 'Name')).toHaveValue('Moons')
    await expect(input(modal, 'Language')).toHaveValue('German')
    await expect(page.getByRole('heading', { name: 'Planets', exact: true })).toBeAttached()

    await context.setOffline(false)
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await page.reload()
    await expectOpen(page, 'Moons')
  })

  test('should not save a set that was removed on another device', async ({ page, api }) => {
    const setId = await createSet(api, 'Planets')
    await createSet(api, 'Stars')
    await openControlPanel(page)
    await expectOpen(page, 'Planets')
    await expect(await api.delete(`/api/flashcard-sets/${setId}`)).toBeOK()
    const modal = await openSetSettings(page)
    await input(modal, 'Name').fill('Moons')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard set')
    await button(modal, 'Cancel').click()
    await expectOpen(page, 'Planets')

    await page.reload()
    await expectOpen(page, 'Stars')
  })

  test('should rename the set although the languages could not be loaded', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await page.route('**/languages', (route) => route.fulfill({ status: 400, json: {} }))
    await openControlPanel(page)
    const modal = await openSetSettings(page)
    await input(modal, 'Name').fill('Moons')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await expectOpen(page, 'Moons')

    await page.unroute('**/languages')
    await page.reload()
    await openSidebar(page)
    await expect(setCard(page, 'Moons')).toHaveText(/^\s*Moons\s*English/)
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should change the name and the language with taps', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await button(page, 'Edit Flashcard Set').tap()
    const modal = setSettings(page)
    await input(modal, 'Name').tap()
    await input(modal, 'Name').fill('Moons')
    await input(modal, 'Language').tap()
    await modal.getByText('German', { exact: true }).tap()
    await button(modal, 'Save').tap()

    await expect(modal).toBeHidden()
    await expectOpen(page, 'Moons')
    const sidebar = await openSidebar(page)
    await expectSets(sidebar, ['Moons'])
    await expect(setCard(page, 'Moons')).toHaveText(/^\s*Moons\s*German/)
  })
})
