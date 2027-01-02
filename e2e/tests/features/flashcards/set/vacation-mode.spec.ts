import type { Page } from '@playwright/test'
import { daysFromToday, openCalendar } from '../../../helpers/calendar.ts'
import {
  addFlashcard,
  expectNothingToReview,
  expectOpen,
  expectStages,
  expectStreak,
  openControlPanel,
  openLater,
  openSetSettings,
  openSidebar,
  setCard,
  setSettings,
} from '../../../helpers/control-panel.ts'
import { daysPassed } from '../../../helpers/e2e-api.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { answer, finishReview, startReview } from '../../../helpers/review.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, expectToast, input, pickLanguage, sentTo, slide, toggle } from '../../../helpers/ui.ts'
import { launchAll } from '../../../helpers/waiting-room.ts'

const TODAY = daysFromToday(0)
const MOVE_BACK_HOLD_TIME = 1500

test('should offer the vacation mode only after the first launch', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await expect(vacationMode(page)).toBeDisabled()
  await vacationMode(page).locator('..').click({ force: true })
  await expect(vacationMode(page)).not.toBeChecked()
  await button(modal, 'Cancel').click()

  await launchAll(page)
  await switchVacationMode(page)
  await expectVacation(page)
})

test('should pause the review and the launches', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'], WR: ['Io'] })
  await openLater(page, setId)
  await expect(button(page, 'Start Review')).toBeEnabled()
  await switchVacationMode(page)

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectVacation(page)
    await expectNothingToReview(page)
    await expectDays(page, [`${TODAY}: vacation, today`])
    await openSetSettings(page)
    await expect(vacationMode(page)).toBeChecked()
    await button(setSettings(page), 'Cancel').click()
    await expect(setSettings(page)).toBeHidden()
  }

  await button(page, 'Waiting Room').click()
  await button(page, 'Filters').click()
  const sidebar = page.getByRole('complementary')
  await expect(sidebar.getByRole('button', { name: 'Move to S1' })).toBeDisabled()
  await expect(sidebar.getByText('The flashcard set is suspended')).toBeVisible()
})

test('should keep the streak during the days off', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S7: ['Mars'] })
  await openLater(page, setId)
  await openLater(page, setId)
  await expectStreak(page, 2)
  await switchVacationMode(page)
  await expectVacation(page)
  await expectStreak(page, 2)

  await openLater(page, setId, 3)
  await expectVacation(page)
  await expectStreak(page, 2)
  await expectDays(page, [
    new RegExp(`^${daysFromToday(-4)}: completed, streak, day 1,`),
    new RegExp(`^${daysFromToday(-3)}: completed, streak, day 2,`),
    `${daysFromToday(-2)}: vacation`,
    `${daysFromToday(-1)}: vacation`,
    `${TODAY}: vacation, today`,
  ])
})

test('should continue the next day where the vacation began', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await review(page, 'Mars')
  await openLater(page, setId)
  await switchVacationMode(page)
  await openLater(page, setId, 2)

  await switchVacationMode(page)
  await expectVacation(page)
  await expectNothingToReview(page)
  await openLater(page, setId)
  await expect(button(page, 'Day 2')).toBeVisible()
  await expectStreak(page, 1)
  await review(page, 'Mars')

  await expectStreak(page, 2)
  await expectDays(page, [
    new RegExp(`^${daysFromToday(-4)}: completed, streak, day 1,`),
    `${daysFromToday(-3)}: vacation`,
    `${daysFromToday(-2)}: vacation`,
    `${daysFromToday(-1)}: vacation`,
    new RegExp(`^${TODAY}: completed, today, streak, day 2,`),
  ])
})

test('should count the days off although the page stayed open during them', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S7: ['Mars'] })
  await openLater(page, setId)
  await expectStreak(page, 1)
  await switchVacationMode(page)
  await daysPassed(api, setId, 3)
  await switchVacationMode(page)

  await openLater(page, setId)
  await expectStreak(page, 2)
  await expectDays(page, [
    `${daysFromToday(-3)}: vacation`,
    `${daysFromToday(-2)}: vacation`,
    `${daysFromToday(-1)}: vacation`,
    new RegExp(`^${TODAY}: completed, today, streak, day 2,`),
  ])
})

test('should keep a completed day and the launch day as they were', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openControlPanel(page)
  await switchVacationMode(page)
  await expectVacation(page)
  await expectDays(page, [`${TODAY}: created, launched, today`])
  await switchVacationMode(page)
  await expect(button(page, 'Day 0')).toBeVisible()

  await openLater(page, setId)
  await review(page, 'Mars')
  await switchVacationMode(page)
  await expectVacation(page)
  await expectStreak(page, 1)
  await expectDays(page, [new RegExp(`^${TODAY}: completed, today, streak, day 1,`)])
  await switchVacationMode(page)
  await expect(button(page, 'Day 1')).toBeVisible()
})

test('should continue a started review when coming back on the same day', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await openLater(page, setId)
  await startReview(page)
  const saved = page.waitForResponse((response) => response.url().endsWith('/chrono/bulk'))
  const [answered] = await answer(page, ['Mars', 'Venus'], { count: 1 })
  await saved
  await openControlPanel(page)
  await switchVacationMode(page)
  await expectVacation(page)
  await expectNothingToReview(page)

  await switchVacationMode(page)
  await startReview(page)
  await answer(page, [answered === 'Mars' ? 'Venus' : 'Mars'])
  await finishReview(page)
  await expectStages(page, { 2: 2 })
  await expectStreak(page, 1)
})

test('should save a new name and language together with the vacation mode', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  const modal = await openSetSettings(page)
  await input(modal, 'Name').fill('Moons')
  await pickLanguage(modal, 'German')
  await vacationMode(page).locator('..').click()
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectOpen(page, 'Moons')

  await page.reload()
  await expectVacation(page)
  await openSidebar(page)
  await expect(setCard(page, 'Moons')).toHaveText(/^\s*Moons\s*German/)
})

test('should not go on vacation until it is saved', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  const modal = await openSetSettings(page)
  await expect(button(modal, 'Save')).toBeDisabled()
  await vacationMode(page).locator('..').click()
  await expect(button(modal, 'Save')).toBeEnabled()
  await vacationMode(page).locator('..').click()
  await expect(button(modal, 'Save')).toBeDisabled()
  await vacationMode(page).locator('..').click()
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()

  await expect(button(page, 'Day 1')).toBeVisible()
  await expect(button(page, 'Start Review')).toBeEnabled()
  await openSetSettings(page)
  await expect(vacationMode(page)).not.toBeChecked()
})

test('should send only one set on vacation', async ({ page, api }) => {
  await createSet(api, 'Moons', { S1: ['Io'] })
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openControlPanel(page)
  await openSidebar(page)
  await expectOpen(page, 'Moons')
  await switchVacationMode(page)
  await expectVacation(page)

  await daysPassed(api, setId, 1)
  await setCard(page, 'Planets').click()
  await expectOpen(page, 'Planets')
  await expect(button(page, 'Day 1')).toBeVisible()
  await openSetSettings(page)
  await expect(vacationMode(page)).not.toBeChecked()
  await button(setSettings(page), 'Cancel').click()
  await expect(setSettings(page)).toBeHidden()
  await review(page, 'Mars')

  await setCard(page, 'Moons').click()
  await expectOpen(page, 'Moons')
  await expectVacation(page)
})

test('should let add flashcards and play a quiz', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  await switchVacationMode(page)
  await addFlashcard(page, 'Venus', 'Venus, back')
  await button(page, 'Waiting Room').click()
  await expect(page.getByText('Venus', { exact: true })).toBeVisible()
  await button(page, 'Leave the waiting room').click()

  await button(page, 'Start Quiz').click()
  const quiz = dialog(page, 'Quiz Settings')
  await toggle(quiz, 'Waiting Room').locator('..').click()
  await quiz.getByRole('button', { name: /^Start/ }).click()
  await expect(button(page, 'Know')).toBeVisible()
})

test('should let move flashcards back from Outer Space', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'], SP: ['Pluto'] })
  await openLater(page, setId)
  await switchVacationMode(page)
  await button(page, 'Enter Outer Space').click()
  await expect(page.getByText('Pluto', { exact: true })).toBeVisible()
  await button(page, 'Move back').click({ delay: MOVE_BACK_HOLD_TIME })
  await button(page, 'Finish Review').click()

  await button(page, 'Waiting Room').click()
  await expect(page.getByText('Pluto', { exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByText('Pluto', { exact: true })).toBeVisible()
})

test('should let move selected flashcards back in the gallery', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { SP: ['Pluto', 'Ceres'] })
  await openLater(page, setId)
  await switchVacationMode(page)
  await button(page, 'Gallery').click()
  await button(page, 'Select').click()
  await page.getByText('Pluto', { exact: true }).click()
  await page.getByText('Ceres', { exact: true }).click()
  await button(page, 'Move back').click()
  await slide(page, 'Slide to land')
  await expectToast(page, 'Success')
  await expect(dialog(page, 'Ready for landing?')).toBeHidden()
  await button(page, 'Leave the gallery').click()

  await button(page, 'Waiting Room').click()
  await expect(page.getByText('Pluto', { exact: true })).toBeVisible()
  await expect(page.getByText('Ceres', { exact: true })).toBeVisible()
})

test('should not remind of the review in the evening', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await page.clock.setFixedTime(new Date(`${new Date().toISOString().slice(0, 10)}T20:00:00Z`))
  await openLater(page, setId)
  await startReview(page)
  const saved = page.waitForResponse((response) => response.url().includes('/chrono/bulk'))
  await answer(page, ['Mars', 'Venus'], { count: 1 })
  await saved
  await openControlPanel(page)
  await expect(button(page, 'Review reminder')).toBeVisible()

  await switchVacationMode(page)
  await expectVacation(page)
  await expect(button(page, 'Review reminder')).toBeHidden()
})

test('should switch on with the keyboard', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await openControlPanel(page)
  const modal = await openSetSettings(page)
  await vacationMode(page).focus()
  await page.keyboard.press('Space')
  await expect(vacationMode(page)).toBeChecked()
  await page.keyboard.press('Enter')

  await expect(modal).toBeHidden()
  await expectVacation(page)
})

test('should accept the same change from an old tab', async ({ page, context, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await openLater(page, setId)
  const oldTab = await context.newPage()
  await openControlPanel(oldTab)

  for (let times = 0; times < 2; times++) {
    await switchVacationMode(page)
    await switchVacationMode(oldTab)
    await expectVacation(oldTab)
  }
  await openLater(oldTab, setId)
  await expect(button(oldTab, 'Day 1')).toBeVisible()
  await expect(button(oldTab, 'Start Review')).toBeEnabled()
})

test.describe('with an error', () => {
  test.use({
    allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'ERR_FAILED', 'status of 400'],
  })

  test('should not start the review in an old tab', async ({ page, context, api }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await openLater(page, setId)
    const oldTab = await context.newPage()
    await openControlPanel(oldTab)
    await switchVacationMode(page)

    await button(oldTab, 'Start Review').click()
    await expect(oldTab.getByText("We couldn't take off")).toBeVisible()
    await openControlPanel(oldTab)
    await expectVacation(oldTab)
    await expectStages(oldTab, { 1: 1 })
  })

  test('should go on vacation although the answer of the server got lost', async ({ page, api }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await openLater(page, setId)
    const sent = sentTo(page, '/suspend')
    await page.route(
      '**/suspend',
      async (route) => {
        await route.fetch()
        await route.abort()
      },
      { times: 1 },
    )
    await switchVacationMode(page)

    await expectVacation(page)
    await expect(page.getByRole('alert')).toBeHidden()
    expect(sent).toHaveLength(2)
  })

  test('should keep the choice without connection, and save it when it is back', async ({
    page,
    context,
    api,
  }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await openLater(page, setId)
    const modal = await openSetSettings(page)
    await vacationMode(page).locator('..').click()
    await context.setOffline(true)
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not suspend the flashcard set', { timeout: 15_000 })
    await expect(vacationMode(page)).toBeChecked()

    await context.setOffline(false)
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await page.reload()
    await expectVacation(page)
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should go on vacation and come back with taps', async ({ page, api }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await openControlPanel(page)
    for (const day of ['Day 🌴', 'Day 0']) {
      await button(page, 'Edit Flashcard Set').tap()
      await vacationMode(page).locator('..').tap()
      await button(setSettings(page), 'Save').tap()
      await expect(setSettings(page)).toBeHidden()
      await expect(button(page, day)).toBeVisible()
    }
  })
})

function vacationMode(page: Page) {
  return toggle(setSettings(page), /^Suspended/)
}

/** Turns it on or off */
async function switchVacationMode(page: Page) {
  const modal = await openSetSettings(page)
  await vacationMode(page).locator('..').click()
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
}

async function expectVacation(page: Page) {
  await expect(button(page, 'Day 🌴')).toBeVisible()
}

async function expectDays(page: Page, names: (string | RegExp)[]) {
  const calendar = await openCalendar(page)
  for (const name of names) {
    await expect(calendar.getByRole('img', { name, exact: true })).toBeVisible()
  }
  await button(calendar, 'Close').click()
  await expect(calendar).toBeHidden()
}

async function review(page: Page, frontSide: string) {
  await startReview(page)
  await answer(page, [frontSide], { unknown: [frontSide] })
  await finishReview(page)
}
