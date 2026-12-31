import { describe, expect, it } from 'vitest'
import { asIsoDateStr, dateNextMonth, datePrevMonth, parseIsoDate } from '@/shared/dates.ts'

describe('datePrevMonth and dateNextMonth', () => {
  it.each([
    ['2026-12-31', '2026-11', '2027-01'],
    ['2027-01-31', '2026-12', '2027-02'],
    ['2027-03-30', '2027-02', '2027-04'],
    ['2027-06-15', '2027-05', '2027-07'],
  ])('should not skip or repeat a month from %s', (date, prev, next) => {
    expect(asIsoDateStr(datePrevMonth(parseIsoDate(date)))).toBe(`${prev}-01`)
    expect(asIsoDateStr(dateNextMonth(parseIsoDate(date)))).toBe(`${next}-01`)
  })
})
