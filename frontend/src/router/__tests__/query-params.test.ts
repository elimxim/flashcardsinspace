import { describe, it, expect } from 'vitest'
import { parseNumberList } from '@/router/query-params.ts'

describe('parseNumberList', () => {
  it('should read comma-separated ids', () => {
    expect(parseNumberList('12,5,40')).toEqual([12, 5, 40])
  })

  it('should drop anything that is not a positive integer', () => {
    expect(parseNumberList('7,,abc,-3,0,1.5,9')).toEqual([7, 9])
  })

  it('should read nothing from a missing or repeated query value', () => {
    expect(parseNumberList(undefined)).toEqual([])
    expect(parseNumberList(['1', '2'])).toEqual([])
  })
})
