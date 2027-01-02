import authClient from '@/shared/api/clients/auth-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { VerificationType } from '@/shared/auth/auth-logic.ts'
import type { User } from '@/shared/auth/user.ts'

export interface VerificationIntentResponse {
  result: string
  type: string | null
  attempts: number | null
}

export async function sendSignupRequest(
  name: string,
  email: string,
  password: string,
  languageId: number | undefined,
) {
  Log.log(LogTag.POST, '/signup')
  const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone
  return await authClient.post<User>('/signup', {
    email: email,
    secret: password,
    name: name,
    languageId: languageId,
    timezone: timezone,
  })
}

export async function sendLoginRequest(email: string, password: string) {
  Log.log(LogTag.POST, '/login')
  const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone
  return authClient.post<User>('/login', {
    email: email,
    secret: password,
    timezone: timezone,
  })
}

export async function sendLogoutRequest() {
  Log.log(LogTag.POST, '/logout')
  return await authClient.post('/logout')
}

export async function sendPasswordResetRequest(secret: string) {
  Log.log(LogTag.POST, '/password-reset')
  return await authClient.post<void>('/password-reset', {
    secret: secret,
  })
}

export async function sendPasswordResetCancelRequest() {
  Log.log(LogTag.DELETE, '/password-reset')
  return await authClient.delete<void>('/password-reset')
}

export async function sendVerificationRequestWithBody(email: string, intent: VerificationType) {
  Log.log(LogTag.POST, '/verification/request')
  return await authClient.post<VerificationIntentResponse>('/verification/request', {
    email: email,
    type: intent,
  })
}

export async function sendVerificationRequest() {
  Log.log(LogTag.POST, '/verification/request')
  return await authClient.post<VerificationIntentResponse>('/verification/request')
}

export async function sendEmailChangeRequest(email: string) {
  Log.log(LogTag.POST, '/verification/email')
  return await authClient.post<VerificationIntentResponse>('/verification/email', {
    email: email,
  })
}

export async function sendVerificationCodeRequest(code: string) {
  Log.log(LogTag.POST, '/verification/code')
  return await authClient.post<VerificationIntentResponse>('/verification/code', {
    code: code,
  })
}

export async function sendVerificationContextRequest() {
  Log.log(LogTag.GET, '/verification/context')
  return await authClient.get<VerificationIntentResponse>('/verification/context')
}
