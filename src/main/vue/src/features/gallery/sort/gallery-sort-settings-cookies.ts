import { loadCookie, saveCookie } from '@/shared/cookies.ts'
import {
  GallerySortSettings,
  parseGallerySortSettings,
} from '@/features/gallery/sort/gallery-sort-settings.ts'

export function saveSortSettingsCookie(name: string, value: GallerySortSettings) {
  saveCookie(name, JSON.stringify(value), 365)
}

export function loadSortSettingsCookie(name: string): GallerySortSettings | undefined {
  return parseGallerySortSettings(loadCookie(name))
}
