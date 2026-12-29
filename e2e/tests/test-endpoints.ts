import { type APIRequestContext, expect } from '@playwright/test'

// The endpoints of E2eController

export async function lastCodeFor(request: APIRequestContext, email: string): Promise<string> {
  const response = await request.get('/e2e/verification-code', { params: { email } })
  await expect(response).toBeOK()
  return response.text()
}

export async function daysPassed(request: APIRequestContext, setId: number, days: number) {
  const response = await request.post(`/e2e/flashcard-sets/${setId}/days-passed`, {
    params: { days },
  })
  await expect(response).toBeOK()
}
