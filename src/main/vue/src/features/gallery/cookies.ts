import { loadBooleanCookie, loadZoomCookie, saveCookie, saveZoomCookie } from '@/utils/cookies.ts'
import {
  GallerySortSettings,

} from '@/features/gallery/gallery-sort-settings.ts'
import {
  loadSortSettingsCookie,
  saveSortSettingsCookie,
} from '@/features/gallery/gallery-sort-settings-cookies.ts'

const COOKIE_GALLERY_SORT_SETTINGS = 'gallerySortSettings'
const COOKIE_GALLERY_SIDEBAR_EXPANDED = 'gallerySidebarExpanded'
const COOKIE_GALLERY_ZOOM = 'galleryZoom'

function saveGallerySortSettingsToCookies(value: GallerySortSettings) {
  saveSortSettingsCookie(COOKIE_GALLERY_SORT_SETTINGS, value)
}

function loadGallerySortSettingsFromCookies(): GallerySortSettings | undefined {
  return loadSortSettingsCookie(COOKIE_GALLERY_SORT_SETTINGS)
}

function setGallerySidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_GALLERY_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadGallerySidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_GALLERY_SIDEBAR_EXPANDED)
}

function saveGalleryZoomToCookies(value: number) {
  saveZoomCookie(COOKIE_GALLERY_ZOOM, value)
}

function loadGalleryZoomFromCookies(): number | undefined {
  return loadZoomCookie(COOKIE_GALLERY_ZOOM)
}

export {
  loadGallerySortSettingsFromCookies,
  saveGallerySortSettingsToCookies,
  loadGalleryZoomFromCookies,
  saveGalleryZoomToCookies,
  loadGallerySidebarExpandedFromCookies,
  setGallerySidebarExpandedToCookies,
}
