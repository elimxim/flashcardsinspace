import { loadBooleanCookie, saveCookie } from '@/shared/cookies.ts'
import {
  GallerySortSettings,

} from '@/features/gallery/sort/gallery-sort-settings.ts'
import {
  loadSortSettingsCookie,
  saveSortSettingsCookie,
} from '@/features/gallery/sort/gallery-sort-settings-cookies.ts'
import { loadZoomCookie, saveZoomCookie } from '@/features/gallery/zoom-cookie.ts'

const COOKIE_WAITING_ROOM_SORT_SETTINGS = 'waitingRoomSortSettings'
const COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED = 'waitingRoomSidebarExpanded'
const COOKIE_WAITING_ROOM_ZOOM = 'waitingRoomZoom'

function saveWaitingRoomSortSettingsToCookies(value: GallerySortSettings) {
  saveSortSettingsCookie(COOKIE_WAITING_ROOM_SORT_SETTINGS, value)
}

function loadWaitingRoomSortSettingsFromCookies(): GallerySortSettings | undefined {
  return loadSortSettingsCookie(COOKIE_WAITING_ROOM_SORT_SETTINGS)
}

function setWaitingRoomSidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadWaitingRoomSidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED)
}

function saveWaitingRoomZoomToCookies(value: number) {
  saveZoomCookie(COOKIE_WAITING_ROOM_ZOOM, value)
}

function loadWaitingRoomZoomFromCookies(): number | undefined {
  return loadZoomCookie(COOKIE_WAITING_ROOM_ZOOM)
}

export {
  loadWaitingRoomZoomFromCookies,
  saveWaitingRoomZoomToCookies,
  loadWaitingRoomSidebarExpandedFromCookies,
  setWaitingRoomSidebarExpandedToCookies,
  loadWaitingRoomSortSettingsFromCookies,
  saveWaitingRoomSortSettingsToCookies,
}
