import type { Page } from '@playwright/test'
import { dialog } from './ui.ts'

export async function openCalendar(page: Page) {
  await page.getByRole('button', { name: /^Day (\d+|–|🌴)$/ }).click()
  return dialog(page, 'Calendar')
}

/** The date as the calendar names it, like "August 10" */
export function daysFromToday(days: number) {
  const date = new Date()
  date.setUTCDate(date.getUTCDate() + days)
  return date.toLocaleDateString('en', { month: 'long', day: 'numeric', timeZone: 'UTC' })
}
