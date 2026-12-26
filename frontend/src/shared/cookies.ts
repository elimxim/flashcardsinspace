import Cookies from 'js-cookie'
import { Log, LogTag } from '@/shared/logger/logger.ts'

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

export { saveCookie, loadCookie, loadBooleanCookie, loadNumberCookie, removeCookie }
