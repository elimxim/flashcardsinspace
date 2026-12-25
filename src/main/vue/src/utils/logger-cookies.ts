import { ref, watch } from 'vue'
import Cookies from 'js-cookie'

const COOKIE_LOGGING_ENABLED = 'loggingEnabled'

function loadLoggingEnabledFromCookies(): boolean {
  const value = Cookies.get(COOKIE_LOGGING_ENABLED)
  if (value) {
    return value === 'true'
  }
  return false
}

export function saveLoggingEnabledToCookies(value: boolean) {
  Cookies.set(COOKIE_LOGGING_ENABLED, value.toString(), {
    expires: 30,
    sameSite: 'Lax',
    secure: true,
    path: '/', // valid for the entire site
  })
}

export const loggingEnabledCookie = ref(loadLoggingEnabledFromCookies())

watch(loggingEnabledCookie, (newVal) => {
  saveLoggingEnabledToCookies(newVal)
})

if (typeof window !== 'undefined') {
  Object.defineProperty(window, 'loggingEnabled', {
    get() {
      return loggingEnabledCookie.value
    },
    set(value: boolean) {
      loggingEnabledCookie.value = value
    },
    configurable: true,
    enumerable: true,
  })
}
