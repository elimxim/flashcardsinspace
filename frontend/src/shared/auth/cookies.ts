import { loadBooleanCookie, saveCookie } from '@/shared/cookies.ts'

const COOKIE_USER_SIGNED_UP = 'userSignedUp'

function saveUserSignedUpToCookies(value: boolean) {
  saveCookie(COOKIE_USER_SIGNED_UP, value.toString(), 30)
}

function loadUserSignedUpFromCookies(): boolean {
  return loadBooleanCookie(COOKIE_USER_SIGNED_UP)
}

export { loadUserSignedUpFromCookies, saveUserSignedUpToCookies }
