import { randomUUID } from 'node:crypto'
import { type APIRequestContext, expect } from '@playwright/test'
import { englishId } from './flashcards.ts'
import { lastCodeFor } from './e2e-api.ts'

export const PASSWORD = 'Password-1'

export function newEmail() {
  return `${randomUUID()}@test.com`
}

/** Logs in without the UI. The first time, it signs the user up. */
export async function logIn(request: APIRequestContext, email: string) {
  const credentials = { email, secret: PASSWORD, timezone: 'UTC' }
  const login = await request.post('/auth/login', { data: credentials })
  if (login.ok()) return

  const signup = await request.post('/auth/signup', {
    data: { ...credentials, name: 'Stacy', languageId: await englishId(request) },
  })
  await expect(signup).toBeOK()
  const code = await lastCodeFor(request, email)
  await expect(await request.post('/auth/verification/code', { data: { code } })).toBeOK()
}
