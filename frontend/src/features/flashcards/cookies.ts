import { loadNumberCookie, removeCookie, saveCookie } from '@/shared/cookies.ts'

const COOKIE_SELECTED_SET_ID = 'selectedSetId'

function saveSelectedSetIdToCookies(value: number) {
  saveCookie(COOKIE_SELECTED_SET_ID, value.toString(), 30)
}

function loadSelectedSetIdFromCookies(): number | undefined {
  return loadNumberCookie(COOKIE_SELECTED_SET_ID)
}

function removeSelectedSetIdCookie() {
  removeCookie(COOKIE_SELECTED_SET_ID)
}

export { removeSelectedSetIdCookie }
export { loadSelectedSetIdFromCookies }
export { saveSelectedSetIdToCookies }
