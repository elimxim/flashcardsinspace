import type { Page } from '@playwright/test'
import { openControlPanel } from '../../helpers/control-panel.ts'
import { createSet } from '../../helpers/flashcards.ts'
import { expect, test } from '../../helpers/test.ts'
import { button, dialog, expectToast, middleOf, newFinger, slide } from '../../helpers/ui.ts'

test('should move flashcards back only with a full slide', async ({ page, api }) => {
  await createSet(api, 'Planets', { SP: ['Pluto', 'Ceres'] })
  await select(page, ['Pluto', 'Ceres'])
  const modal = await openLanding(page)
  await expect(modal).toContainText('2 flashcards will leave Outer Space for the Waiting Room')

  await slide(page, 'Slide to land', 0.5)
  await expect(landingSlider(page)).toHaveAttribute('aria-valuenow', '0')
  await button(modal, 'Not now').click()
  await expect(modal).toBeHidden()
  await expect(page.getByText('2 selected')).toBeVisible()
  await expectGroups(page, { 'Outer space': 2 })

  await openLanding(page)
  await slide(page, 'Slide to land')
  await expectToast(page, '2 flashcards moved back')
  await expect(modal).toBeHidden()
  await expect(page.getByText('0 selected')).toBeVisible()
  await expectGroups(page, { 'Waiting Room': 2 })
  await page.reload()
  await expectGroups(page, { 'Waiting Room': 2 })
})

test('should move flashcards back one after another with the keyboard', async ({ page, api }) => {
  await createSet(api, 'Planets', { SP: ['Pluto', 'Ceres'] })
  await select(page, ['Pluto'])
  for (const next of ['Ceres', undefined]) {
    const modal = await openLanding(page)
    await expect(modal).toContainText('1 flashcard will leave')
    for (let i = 0; i < 4; i++) await landingSlider(page).press('ArrowRight')
    await expect(modal).toBeHidden()
    if (next) {
      await expectGroups(page, { 'Waiting Room': 1, 'Outer space': 1 })
      await page.getByText(next, { exact: true }).click()
    }
  }
  await expectGroups(page, { 'Waiting Room': 2 })
})

test('should keep the landing window until a slow save is done', async ({ page, api }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await createSet(api, 'Planets', { SP: ['Pluto'] })
  await select(page, ['Pluto'])
  await page.route('**/move-back', async (route) => {
    await connected
    await route.continue()
  })
  const modal = await openLanding(page)
  await slide(page, 'Slide to land')
  await expect(button(modal, 'Not now')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(modal).toBeVisible()

  connect()
  await expect(modal).toBeHidden()
  await expectGroups(page, { 'Waiting Room': 1 })
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['status of 400'] })

  test('should keep the flashcards selected when they could not be moved back', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { SP: ['Pluto'] })
    await select(page, ['Pluto'])
    await page.route('**/move-back', (route) => route.fulfill({ status: 400, json: {} }), {
      times: 1,
    })
    const modal = await openLanding(page)
    await slide(page, 'Slide to land')
    await expectToast(page, 'Could not move')
    await expect(landingSlider(page)).toHaveAttribute('aria-valuenow', '0')
    await expect(page.getByText('1 selected')).toBeVisible()
    await expectGroups(page, { 'Outer space': 1 })

    await slide(page, 'Slide to land')
    await expect(modal).toBeHidden()
    await expectGroups(page, { 'Waiting Room': 1 })
  })
})

test.describe('phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should move flashcards back with a finger', async ({ page, api }) => {
    await createSet(api, 'Planets', { SP: ['Pluto'] })
    await select(page, ['Pluto'])
    const modal = await openLanding(page)
    const finger = await newFinger(page)
    const from = await middleOf(landingSlider(page))
    await finger.down(from)
    for (const x of [100, 200, 390]) await finger.move({ x, y: from.y })
    await finger.up()
    await expect(modal).toBeHidden()
    await expectGroups(page, { 'Waiting Room': 1 })
  })
})

async function select(page: Page, frontSides: string[]) {
  await openControlPanel(page)
  await button(page, 'Gallery').click()
  await button(page, 'Select').click()
  await expect(page.getByText('0 selected')).toBeVisible()
  for (const frontSide of frontSides) await page.getByText(frontSide, { exact: true }).click()
}

async function openLanding(page: Page) {
  await button(page, 'Move back').click()
  const modal = dialog(page, 'Ready for landing?')
  await expect(modal).toBeVisible()
  return modal
}

function landingSlider(page: Page) {
  return page.getByRole('slider', { name: 'Slide to land', exact: true })
}

/** Checks the groups of the gallery with their numbers: others must not be there */
async function expectGroups(page: Page, expected: Record<string, number>) {
  for (const name of ['Waiting Room', 'Outer space']) {
    const group = page.getByRole('region', { name, exact: true })
    if (expected[name] === undefined) await expect(group).toHaveCount(0)
    else await expect(group).toContainText(new RegExp(`${name}\\s*${expected[name]}`))
  }
}
