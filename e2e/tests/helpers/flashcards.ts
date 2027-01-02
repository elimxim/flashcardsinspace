import { type APIRequestContext, expect } from '@playwright/test'
import { moveToStage } from './e2e-api.ts'

/** Flashcards to create without the UI: their front sides by stage */
type FlashcardsByStage = Partial<Record<'WR' | 'S1' | 'S2' | 'S3' | 'S4' | 'S5' | 'S6' | 'S7' | 'SP', string[]>>

/**
 * Creates a flashcard set without the UI. "Mars" gets the back side "Mars, back".
 * The set is launched today if a flashcard is not in the Waiting Room, so its first review is tomorrow.
 */
export async function createSet(
  request: APIRequestContext,
  name: string,
  flashcards: FlashcardsByStage = {},
): Promise<number> {
  const set = await post<{ id: number }>(request, '/api/flashcard-sets', {
    name,
    languageId: await englishId(request),
  })
  for (const [stage, frontSides] of Object.entries(flashcards)) {
    const ids = await addFlashcards(request, set.id, frontSides)
    if (stage === 'WR') continue
    await post(request, `/api/flashcard-sets/${set.id}/flashcards/launch`, {
      ids: ids.map((id) => ({ id })),
    })
    if (stage !== 'S1') await moveToStage(request, set.id, ids, stage)
  }
  return set.id
}

async function addFlashcards(request: APIRequestContext, setId: number, frontSides: string[]) {
  const creationDate = new Date().toISOString().slice(0, 10)
  const { flashcards } = await post<{ flashcards: { id: number }[] }>(
    request,
    `/api/flashcard-sets/${setId}/flashcards/bulk`,
    {
      requests: frontSides.map((frontSide) => ({
        frontSide,
        backSide: backSideOf(frontSide),
        stage: 'WR',
        creationDate,
      })),
    },
  )
  return flashcards.map(({ id }) => id)
}

export function backSideOf(frontSide: string) {
  return `${frontSide}, back`
}

export async function englishId(request: APIRequestContext): Promise<number> {
  const response = await request.get('/api-public/languages')
  await expect(response).toBeOK()
  const languages = (await response.json()) as { id: number; name: string }[]
  return languages.find(({ name }) => name === 'English')!.id
}

async function post<T>(request: APIRequestContext, url: string, data: object): Promise<T> {
  const response = await request.post(url, { data })
  await expect(response).toBeOK()
  return (await response.json()) as T
}
