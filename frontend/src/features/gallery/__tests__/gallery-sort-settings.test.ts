import { describe, it, expect } from 'vitest'
import {
  GallerySortSettings,
  parseGallerySortSettings,
} from '@/features/gallery/sort/gallery-sort-settings.ts'

describe('gallerySortSettings', () => {
  it.each<GallerySortSettings>([
    { sort: { key: 'created', direction: 'desc' }, grouped: false, badges: true },
    { sort: undefined, grouped: true, badges: false },
  ])('should read back the saved settings %o', (settings) => {
    expect(parseGallerySortSettings(JSON.stringify(settings))).toEqual(settings)
  })

  it.each([
    undefined,
    '',
    'not json',
    'null',
    '{"grouped":true}',
    '{"grouped":"true","badges":true}',
    '{"sort":{"key":"removedKey","direction":"asc"},"grouped":true,"badges":true}',
    '{"sort":{"key":"created","direction":"up"},"grouped":true,"badges":true}',
  ])('should ignore %s', (value) => {
    expect(parseGallerySortSettings(value)).toBeUndefined()
  })
})
