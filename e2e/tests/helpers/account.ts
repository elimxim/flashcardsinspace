import { randomUUID } from 'node:crypto'
import { type APIRequestContext, expect } from '@playwright/test'
import { englishId } from './flashcards.ts'
import { lastCodeFor } from './e2e-api.ts'

export const PASSWORD = 'Password-1'

export function newEmail() {
  return `${randomUUID()}@test.com`
}

/** Signs up without the UI and leaves the email unverified */
export async function signUp(request: APIRequestContext, email: string) {
  const signup = await request.post('/auth/signup', {
    data: {
      email,
      secret: PASSWORD,
      timezone: 'UTC',
      name: 'Stacy',
      languageId: await englishId(request),
    },
  })
  await expect(signup).toBeOK()
}

/** Logs in without the UI. The first time, it signs the user up. */
export async function logIn(request: APIRequestContext, email: string) {
  const login = await request.post('/auth/login', {
    data: { email, secret: PASSWORD, timezone: 'UTC' },
  })
  if (login.ok()) return

  await signUp(request, email)
  const code = await lastCodeFor(request, email)
  await expect(await request.post('/auth/verification/code', { data: { code } })).toBeOK()
}
