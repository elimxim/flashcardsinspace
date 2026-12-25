import Cookies from 'js-cookie'
import { Log, LogTag } from '@/utils/logger.ts'

const COOKIE_USER_SIGNED_UP = 'userSignedUp'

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

function saveZoomCookie(name: string, value: number) {
  saveCookie(name, value.toFixed(3), 365)
}

function loadZoomCookie(name: string): number | undefined {
  const value = parseFloat(loadCookie(name) ?? '')
  return value >= 0 && value <= 1 ? value : undefined
}


export {
  saveCookie,
  loadCookie,
  loadBooleanCookie,
  loadNumberCookie,
  saveZoomCookie,
  loadZoomCookie,
  removeCookie,
  saveUserSignedUpToCookies,
  loadUserSignedUpFromCookies,
}
