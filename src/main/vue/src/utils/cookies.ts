import Cookies from 'js-cookie'
import { Log, LogTag } from '@/utils/logger.ts'

const COOKIE_SELECTED_SET_ID = 'selectedSetId'
const COOKIE_USER_SIGNED_UP = 'userSignedUp'
const COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED = 'controlPanelSidebarExpanded'
const COOKIE_GALLERY_SIDEBAR_EXPANDED = 'gallerySidebarExpanded'
const COOKIE_GALLERY_ZOOM = 'galleryZoom'
const COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED = 'waitingRoomSidebarExpanded'
const COOKIE_WAITING_ROOM_ZOOM = 'waitingRoomZoom'
const COOKIE_LAUNCH_SCHEDULE_MENU_OPEN = 'launchScheduleMenuOpen'
const COOKIE_LOGGING_ENABLED = 'loggingEnabled'
const COOKIE_REVERSED_REVIEWS = 'reversedReviews'

function saveCookie(name: string, value: string, expires: number) {
  Log.log(LogTag.COOKIES, `${value} => ${name}`)
  Cookies.set(name, value, {
    expires: expires,
    sameSite: 'Lax',
    secure: true,
    path: '/', // valid for the entire site
  })
}

function loadCookie(name: string): string | undefined {
  const value = Cookies.get(name)
  Log.log(LogTag.COOKIES, `${name} => ${value}`)
  return value
}

function removeCookie(name: string) {
  Log.log(LogTag.COOKIES, `${name} => x_x`)
  Cookies.remove(name)
}

function loadBooleanCookie(name: string): boolean {
  const value = loadCookie(name)
  if (value) {
    return value === 'true'
  }
  return false
}

function loadNumberCookie(name: string): number | undefined {
  const value = loadCookie(name)
  if (value) {
    return parseInt(value)
  }
}

function saveUserSignedUpToCookies(value: boolean) {
  saveCookie(COOKIE_USER_SIGNED_UP, value.toString(), 30)
}

function loadUserSignedUpFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_USER_SIGNED_UP)
}

function saveSelectedSetIdToCookies(value: number) {
  saveCookie(COOKIE_SELECTED_SET_ID, value.toString(), 30)
}

function loadSelectedSetIdFromCookies(): number | undefined {
  return loadNumberCookie(COOKIE_SELECTED_SET_ID)
}

function removeSelectedSetIdCookie() {
  removeCookie(COOKIE_SELECTED_SET_ID)
}

function setSidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadSidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_CONTROL_PANEL_SIDEBAR_EXPANDED)
}

function setGallerySidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_GALLERY_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadGallerySidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_GALLERY_SIDEBAR_EXPANDED)
}

function saveZoomCookie(name: string, value: number) {
  saveCookie(name, value.toFixed(3), 365)
}

function loadZoomCookie(name: string): number | undefined {
  const value = parseFloat(loadCookie(name) ?? '')
  return value >= 0 && value <= 1 ? value : undefined
}

function saveGalleryZoomToCookies(value: number) {
  saveZoomCookie(COOKIE_GALLERY_ZOOM, value)
}

function loadGalleryZoomFromCookies(): number | undefined {
  return loadZoomCookie(COOKIE_GALLERY_ZOOM)
}

function setWaitingRoomSidebarExpandedToCookies(value: boolean) {
  saveCookie(COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED, value.toString(), 30)
}

function loadWaitingRoomSidebarExpandedFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_WAITING_ROOM_SIDEBAR_EXPANDED)
}

function setLaunchScheduleMenuOpenToCookies(value: boolean) {
  saveCookie(COOKIE_LAUNCH_SCHEDULE_MENU_OPEN, value.toString(), 30)
}

function loadLaunchScheduleMenuOpenFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_LAUNCH_SCHEDULE_MENU_OPEN)
}

function saveWaitingRoomZoomToCookies(value: number) {
  saveZoomCookie(COOKIE_WAITING_ROOM_ZOOM, value)
}

function loadWaitingRoomZoomFromCookies(): number | undefined {
  return loadZoomCookie(COOKIE_WAITING_ROOM_ZOOM)
}

function reversedReviewsCookieName(setId: number): string {
  return `${COOKIE_REVERSED_REVIEWS}.${setId}`
}

function saveReversedReviewsToCookies(setId: number, value: string[]) {
  if (value.length > 0) {
    saveCookie(reversedReviewsCookieName(setId), value.join(','), 365)
  } else {
    removeCookie(reversedReviewsCookieName(setId))
  }
}

function loadReversedReviewsFromCookies(setId: number): string[] {
  const value = loadCookie(reversedReviewsCookieName(setId))
  return value ? value.split(',') : []
}

function removeReversedReviewsCookie(setId: number) {
  removeCookie(reversedReviewsCookieName(setId))
}

function loadLoggingEnabledFromCookies(): boolean {
  const value = Cookies.get(COOKIE_LOGGING_ENABLED)
  if (value) {
    return value === 'true'
  }
  return false
}

function saveLoggingEnabledToCookies(value: boolean) {
  Cookies.set(COOKIE_LOGGING_ENABLED, value.toString(), {
    expires: 30,
    sameSite: 'Lax',
    secure: true,
    path: '/', // valid for the entire site
  })
}

export {
  saveUserSignedUpToCookies,
  loadUserSignedUpFromCookies,
  saveSelectedSetIdToCookies,
  loadSelectedSetIdFromCookies,
  removeSelectedSetIdCookie,
  setSidebarExpandedToCookies,
  loadSidebarExpandedFromCookies,
  setGallerySidebarExpandedToCookies,
  loadGallerySidebarExpandedFromCookies,
  saveGalleryZoomToCookies,
  loadGalleryZoomFromCookies,
  setWaitingRoomSidebarExpandedToCookies,
  loadWaitingRoomSidebarExpandedFromCookies,
  setLaunchScheduleMenuOpenToCookies,
  loadLaunchScheduleMenuOpenFromCookies,
  saveWaitingRoomZoomToCookies,
  loadWaitingRoomZoomFromCookies,
  saveReversedReviewsToCookies,
  loadReversedReviewsFromCookies,
  removeReversedReviewsCookie,
  loadLoggingEnabledFromCookies,
  saveLoggingEnabledToCookies,
}
