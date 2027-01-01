import type { Locator } from '@playwright/test'
import {
  createFlashcardSet,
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
import { button, expectToast, input, pickLanguage, sentTo, toggle } from '../../../helpers/ui.ts'

const HOLD_TIME = 4_500
const NEXT_SET_FLASHCARDS = /\/flashcards\?page=0$/

test('should remove the set only when the button is held for 4 seconds', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  await createSet(api, 'Stars')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'DELETE')
  await page.clock.install()
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await button(modal, 'Remove').click()
  await expect(modal.getByText('Hold…')).toBeVisible()
  await page.clock.runFor(HOLD_TIME)
  await button(modal, 'Remove').click({ delay: 2_000 })
  await page.clock.runFor(HOLD_TIME)
  await expect(modal).toBeVisible()
  expect(sent).toEqual([])

  await hold(button(modal, 'Remove'))
  await expectToast(page, 'Success')
  await expect(modal).toBeHidden()
  await expectOpen(page, 'Stars')
  expect(sent).toHaveLength(1)
})

test('should not remove the set when the hold is interrupted', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'DELETE')
  await page.clock.install()
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await button(modal, 'Remove').hover()
  await page.mouse.down()
  await input(modal, 'Name').hover()
  await page.clock.runFor(HOLD_TIME)
  await page.mouse.up()
  await expect(modal).toBeVisible()

  await button(modal, 'Remove').hover()
  await page.mouse.down()
  await page.keyboard.press('Escape')
  await expect(modal).toBeHidden()
  await page.clock.runFor(HOLD_TIME)
  await page.mouse.up()
  await expectOpen(page, 'Planets')
  expect(sent).toEqual([])
})

test('should remove the set by holding Delete, but not while typing', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  await createSet(api, 'Stars')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'DELETE')
  await page.clock.install()
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await expect(input(modal, 'Name')).toBeFocused()
  await page.keyboard.down('Delete')
  await page.clock.runFor(HOLD_TIME)
  await page.keyboard.up('Delete')
  await modal.getByText('Flashcard Set Settings').click()
  await page.keyboard.press('Delete')
  await page.clock.runFor(HOLD_TIME)
  await expect(modal).toBeVisible()
  expect(sent).toEqual([])

  await page.keyboard.down('Delete')
  await expect(modal).toBeHidden({ timeout: 10_000 })
  await page.keyboard.up('Delete')
  await expectOpen(page, 'Stars')
  expect(sent).toHaveLength(1)
})

test('should open the first set of the list, and not bring the removed one back', async ({
  page,
  api,
}) => {
  await createSet(api, 'Asteroids', { S1: ['Ceres'], S3: ['Vesta', 'Pallas'] })
  await createSet(api, 'Moons', { S2: ['Titan'] })
  await createSet(api, 'Stars', { S4: ['Vega'] })
  await openControlPanel(page)
  const sidebar = await openSidebar(page)
  await setCard(page, 'Moons').click()
  await expectOpen(page, 'Moons')
  await hold(button(await openSetSettings(page), 'Remove'))

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectOpen(page, 'Asteroids')
    await expectStages(page, { 1: 1, 3: 2 })
    await expectSets(sidebar, ['Asteroids', 'Stars'])
    await expect(setCard(page, 'Asteroids')).toHaveAttribute('aria-current', 'true')
  }
  await button(page, 'Gallery').click()
  await expectOpen(page, 'Asteroids')
  await expect(page.getByText('Ceres', { exact: true })).toBeVisible()
})

test('should show the planet again after the last set, and let create a new one', async ({
  page,
  api,
}) => {
  await createSet(api, 'Moons')
  await createSet(api, 'Planets', { WR: ['Venus'], S1: ['Mars'] })
  await openControlPanel(page)
  await hold(button(await openSetSettings(page), 'Remove'))
  await expectOpen(page, 'Planets')
  await hold(button(await openSetSettings(page), 'Remove'))

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expect(button(page, 'Create a new flashcard set')).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Planets', exact: true })).toBeHidden()
    await expect(button(page, 'Edit Flashcard Set')).toBeDisabled()
  }
  await createFlashcardSet(page, 'Planets')
  await expectOpen(page, 'Planets')
  await expectStages(page, {})
  await openSidebar(page)
  await expect(setCard(page, 'Planets')).toHaveText(/^\s*Planets\s*English\s*0\s*$/)
})

test('should remove a set with many flashcards', async ({ page, api }) => {
  const planets = Array.from({ length: 30 }, (_, i) => `Planet ${i + 1}`)
  await createSet(api, 'Planets', { S1: planets })
  await createSet(api, 'Stars')
  await openControlPanel(page)
  await expectStages(page, { 1: 30 })
  await hold(button(await openSetSettings(page), 'Remove'))
  await expectOpen(page, 'Stars')

  await page.reload()
  await expectOpen(page, 'Stars')
  await expectSets(await openSidebar(page), ['Stars'])
})

test('should remove a set on vacation, and open the next one without it', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await createSet(api, 'Stars', { S1: ['Vega'] })
  const vacation = { status: 'SUSPENDED' }
  await expect(await api.post(`/api/flashcard-sets/${setId}/suspend`, { data: vacation })).toBeOK()
  await openControlPanel(page)
  await expect(button(page, 'Day 🌴')).toBeVisible()
  const modal = await openSetSettings(page)
  await hold(button(modal, 'Remove'))

  await expectOpen(page, 'Stars')
  await expect(button(page, 'Day 🌴')).toBeHidden()
  await openSetSettings(page)
  await expect(toggle(modal, /^Suspended/)).not.toBeChecked()
})

test('should not carry what was typed over to the next set', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await createSet(api, 'Stars')
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Moons')
  await pickLanguage(modal, 'German')
  await hold(button(modal, 'Remove'))
  await expectOpen(page, 'Stars')

  await openSetSettings(page)
  await expect(input(modal, 'Name')).toHaveValue('Stars')
  await expect(input(modal, 'Language')).toHaveValue('English')
  await expect(button(modal, 'Save')).toBeDisabled()
})

test('should keep the window until a slow removal is done', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets')
  await createSet(api, 'Stars')
  const sent = sentTo(page, `/api/flashcard-sets/${setId}`)
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route(`**/api/flashcard-sets/${setId}`, async (route) => {
    await connected
    await route.continue()
  })
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Moons')
  await hold(button(modal, 'Remove'))
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await expect(button(modal, 'Save')).toBeDisabled()
  await input(modal, 'Name').press('Enter')
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(modal).toBeVisible()
  connect()

  await expectOpen(page, 'Stars')
  await expect(modal).toBeHidden()
  await openSidebar(page)
  await expect(modal).toBeHidden()
  expect(sent).toHaveLength(1)
})

test('should close the window and show the next set while it is loading', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await createSet(api, 'Stars', { S2: ['Vega'] })
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route(NEXT_SET_FLASHCARDS, async (route) => {
    await connected
    await route.continue()
  })
  await hold(button(modal, 'Remove'))
  await expect(modal).toBeHidden()
  await expectOpen(page, 'Stars')
  await expect(button(page, 'Create a new flashcard set')).toBeHidden()
  await expect(button(page, 'Edit Flashcard Set')).toBeDisabled()
  connect()

  await expectStages(page, { 2: 1 })
  await expect(button(page, 'Edit Flashcard Set')).toBeEnabled()
})

test.describe('with an error', () => {
  test.use({
    allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'ERR_FAILED', 'status of 400', 'status of 404'],
  })

  test('should keep the set without connection, and remove it when it is back', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await createSet(api, 'Stars')
    await openControlPanel(page)
    const modal = await openSetSettings(page)
    await context.setOffline(true)
    await hold(button(modal, 'Remove'))
    await expectToast(page, 'Could not remove the flashcard set', { timeout: 15_000 })
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
    await expectOpen(page, 'Planets')
    await expectStages(page, { 1: 1 })

    await context.setOffline(false)
    await hold(button(await openSetSettings(page), 'Remove'))
    await expectOpen(page, 'Stars')
  })

  test('should remove the set although the answer of the server got lost', async ({ page, api }) => {
    const setId = await createSet(api, 'Planets')
    await createSet(api, 'Stars')
    const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'DELETE')
    await openControlPanel(page)
    await page.route(
      `**/api/flashcard-sets/${setId}`,
      async (route) => {
        await route.fetch()
        await route.abort()
      },
      { times: 1 },
    )
    await hold(button(await openSetSettings(page), 'Remove'))

    await expectToast(page, 'Success')
    await expectOpen(page, 'Stars')
    expect(sent).toHaveLength(2)
  })

  test('should remove a set that is already removed in another tab', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets')
    await createSet(api, 'Stars')
    await openControlPanel(page)
    const sidebar = await openSidebar(page)
    const otherTab = await context.newPage()
    await openControlPanel(otherTab)
    await hold(button(await openSetSettings(otherTab), 'Remove'))
    await expectOpen(otherTab, 'Stars')

    await expectOpen(page, 'Planets')
    await hold(button(await openSetSettings(page), 'Remove'))
    await expectToast(page, 'Success')
    await expectOpen(page, 'Stars')
    await expectSets(sidebar, ['Stars'])
  })

  test('should remove the set although the next one fails to load', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await createSet(api, 'Stars')
    await openControlPanel(page)
    const sidebar = await openSidebar(page)
    const modal = await openSetSettings(page)
    await page.route(NEXT_SET_FLASHCARDS, (route) => route.fulfill({ status: 400, json: {} }))
    await hold(button(modal, 'Remove'))
    await expectToast(page, 'Could not load data from server')
    await expect(modal).toBeHidden()
    await expect(page.getByRole('heading', { name: 'Planets', exact: true })).toBeHidden()
    await expectSets(sidebar, ['Stars'])

    await page.unroute(NEXT_SET_FLASHCARDS)
    await setCard(page, 'Stars').click()
    await expectOpen(page, 'Stars')
    await expectStages(page, {})
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should remove the set with a finger, but not when it slides off', async ({ page, api }) => {
    const setId = await createSet(api, 'Planets')
    await createSet(api, 'Stars')
    const sent = sentTo(page, `/api/flashcard-sets/${setId}`, 'DELETE')
    await page.clock.install()
    await openControlPanel(page)
    await button(page, 'Edit Flashcard Set').tap()
    const modal = setSettings(page)
    const remove = button(modal, 'Remove')
    await expect(remove).toBeInViewport({ ratio: 1 })
    const box = (await remove.boundingBox())!
    const x = box.x + box.width / 2
    const y = box.y + box.height / 2
    const finger = await page.context().newCDPSession(page)
    const touch = (type: 'touchStart' | 'touchMove' | 'touchEnd', points: object[]) =>
      finger.send('Input.dispatchTouchEvent', { type, touchPoints: points as { x: number; y: number }[] })

    await touch('touchStart', [{ x, y }])
    await expect(modal.getByText('Hold…')).toBeVisible()
    await touch('touchMove', [{ x, y: box.y - 40 }])
    await page.clock.runFor(HOLD_TIME)
    await touch('touchEnd', [])
    await button(modal, 'Cancel').tap()
    await expect(modal).toBeHidden()
    await expectOpen(page, 'Planets')
    expect(sent).toEqual([])

    await button(page, 'Edit Flashcard Set').tap()
    await expect(remove).toBeInViewport({ ratio: 1 })
    await touch('touchStart', [{ x, y }])
    await expect(modal).toBeHidden({ timeout: 10_000 })
    await touch('touchEnd', [])
    await expectOpen(page, 'Stars')
  })
})

async function hold(remove: Locator) {
  await remove.click({ delay: HOLD_TIME })
}
