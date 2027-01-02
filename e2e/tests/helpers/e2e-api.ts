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

export async function moveToStage(
  request: APIRequestContext,
  setId: number,
  flashcardIds: number[],
  stage: string,
) {
  const response = await request.post(`/e2e/flashcard-sets/${setId}/flashcards/stage`, {
    params: { ids: flashcardIds.join(','), stage },
  })
  await expect(response).toBeOK()
}

export async function makeCommander(request: APIRequestContext, email: string) {
  const response = await request.post('/e2e/users/commander', { params: { email } })
  await expect(response).toBeOK()
}
