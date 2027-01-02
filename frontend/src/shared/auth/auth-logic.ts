import { sendUserGetRequest, sendUserTimezoneUpdateRequest } from '@/shared/auth/user-api.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { attemptTokenRefresh } from '@/shared/api/token-refresh.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { saveUserSignedUpToCookies } from '@/shared/auth/cookies.ts'
import { announceLogin } from '@/shared/auth/session-broadcast.ts'
import type { User } from '@/shared/auth/user.ts'

export enum VerificationResult {
  SUCCESS = 'SUCCESS',
  SENT = 'SENT',
  SKIPPED = 'SKIPPED',
  FOUND = 'FOUND',
  NOT_FOUND = 'NOT_FOUND',
  SESSION_EXPIRED = 'SESSION_EXPIRED',
  EXPIRED = 'EXPIRED',
  INVALID = 'INVALID',
  USED = 'USED',
  LOCKED = 'LOCKED',
  LIMITED = 'LIMITED',
}

export enum VerificationType {
  REGISTRATION_REQUEST = 'REGISTRATION_REQUEST',
  PASSWORD_RESET_REQUEST = 'PASSWORD_RESET_REQUEST',
  PASSWORD_RESET_ACCESS = 'PASSWORD_RESET_ACCESS',
}

export function toVerificationCodeResult(result: string): VerificationResult | undefined {
  return Object.values(VerificationResult).find((v) => v === result)
}

export function parseVerificationType(value?: unknown): VerificationType | undefined {
  if (value === undefined || value === null || typeof value !== 'string') return undefined
  return Object.values(VerificationType).find((v) => v === value)
}

export function startSession(user: User) {
  useAuthStore().setUser(user)
  saveUserSignedUpToCookies(true)
  announceLogin(user.id)
}

/** Throws if the server can't tell at the moment */
export async function whoAmI() {
  const known = await sendUserGetRequest().then(async (response) => {
    if (response.status === 200) {
      Log.log(LogTag.API, `Who Am I: ${response.data}`)
      useAuthStore().setUser(response.data)
      saveUserSignedUpToCookies(true)
      return true
    } else {
      Log.log(LogTag.API, `Who Am I: ${response.status}`)
      return attemptTokenRefresh()
    }
  })
  if (known) await keepTimezoneCurrent()
  return known
}

export async function isLoggedIn() {
  return whoAmI().catch(() => false)
}

async function keepTimezoneCurrent() {
  const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone
  const user = useAuthStore().user
  if (!user || user.timezone === timezone) return
  try {
    Log.log(LogTag.SYSTEM, `Timezone ${user.timezone} => ${timezone}`)
    const response = await sendUserTimezoneUpdateRequest(timezone)
    useAuthStore().setUser(response.data)
  } catch (error) {
    Log.error(LogTag.API, `Failed to update timezone to ${timezone}`, error)
  }
}
