import type { Locator, Page } from '@playwright/test'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, toggle } from '../../../helpers/ui.ts'

test('should change only what was edited, and take over the changes of another tab', async ({
  page,
  context,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { WR: ['Mars'] })
  const response = await api.post(`/api/flashcard-sets/${setId}/tasks`, {
    data: {
      type: 'FLASHCARDS_LAUNCH',
      schedule: { days: [{ day: 'MONDAY', times: ['09:00'] }] },
      settings: { count: 5, order: { field: 'RANDOM' } },
    },
  })
  await expect(response).toBeOK()
  await page.goto('/waiting-room')
  await button(page, 'Filters').click()
  const otherTab = await context.newPage()
  await otherTab.goto('/waiting-room')
  const schedule = await openSchedule(page)
  const otherSchedule = await openSchedule(otherTab)

  await count(otherSchedule).fill('7')
  await button(otherSchedule, 'Save').click()
  await expect(otherSchedule).toBeHidden()

  await button(schedule, 'Every Monday: switch to Every day').click()
  await button(schedule, 'Save').click()
  await expect(schedule).toBeHidden()
  await openSchedule(page)
  await expect(count(schedule)).toHaveValue('7')

  await openSchedule(otherTab)
  await expect(button(otherSchedule, 'Every Monday: switch to Every day')).toBeVisible()
  await toggle(otherSchedule, 'Frozen').locator('..').click()
  await button(otherSchedule, 'Save').click()
  await expect(otherSchedule).toBeHidden()

  await openSchedule(otherTab)
  await expect(toggle(otherSchedule, 'Frozen')).toBeChecked()
  await expect(button(otherSchedule, 'Every day: switch to Every other day')).toBeVisible()
  await expect(count(otherSchedule)).toHaveValue('7')
})

async function openSchedule(page: Page) {
  await button(page, 'Configure Schedule').click()
  const schedule = dialog(page, 'Launch Schedule')
  await expect(schedule).toBeVisible()
  return schedule
}

function count(schedule: Locator) {
  return schedule.getByRole('spinbutton', { name: 'Move' })
}
