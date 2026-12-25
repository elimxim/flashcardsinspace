import { loadCookie, saveCookie } from '@/utils/cookies.ts'
import {
  GallerySortSettings,
  parseGallerySortSettings,
} from '@/features/gallery/gallery-sort-settings.ts'

export function saveSortSettingsCookie(name: string, value: GallerySortSettings) {
  saveCookie(name, JSON.stringify(value), 365)
}

export function loadSortSettingsCookie(name: string): GallerySortSettings | undefined {
  return parseGallerySortSettings(loadCookie(name))
}
