import apiClient from '@/shared/api/clients/api-client.ts'
import { LONG_TIMEOUT_MS } from '@/shared/api/retry-config.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { Flashcard, FlashcardContent } from '@/features/flashcards/flashcard-model.ts'
import type { Page } from '@/shared/api/page.ts'

export interface FlashcardId {
  id: number
}

export interface FlashcardCreationResponse {
  flashcard: Flashcard
}

export interface FlashcardBulkCreationResponse {
  flashcards: Flashcard[]
}

export interface FlashcardLaunchRequest {
  ids: { id: number }[]
}

export interface FlashcardLaunchResponse {
  flashcards: Flashcard[]
  launchedIds: number[]
  initialized: boolean
}

export interface FlashcardMoveBackRequest {
  ids: FlashcardId[]
  reviewDate: string // LocalDate
}

export interface FlashcardMoveBackResponse {
  flashcards: Flashcard[]
}

export async function sendFlashcardsGetRequest(setId: number): Promise<Flashcard[]> {
  const first = await sendFlashcardsGetPageRequest(setId, 0)
  const all: Flashcard[] = [...first.data.content]
  for (let page = 1; page < first.data.totalPages; page++) {
    const response = await sendFlashcardsGetPageRequest(setId, page)
    const pageContent = response.data.content
    const last = response.data.last
    Log.log(
      LogTag.DEBUG,
      `Fetched page ${page} (last: ${last}): ${all.length} + ${pageContent.length} flashcards`,
    )
    all.push(...pageContent)
    if (last) break
  }
  return all
}

export async function sendFlashcardsGetPageRequest(setId: number, page: number) {
  Log.log(LogTag.GET, `flashcards-sets/${setId}/flashcards?page=${page}`)
  return apiClient.get<Page<Flashcard>>(`/flashcard-sets/${setId}/flashcards`, { params: { page } })
}

export async function sendFlashcardDraftCreationRequest(setId: number, flashcard: Flashcard) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards`)
  return apiClient.post<FlashcardCreationResponse>(`/flashcard-sets/${setId}/flashcards`, {
    ...flashcard,
    draft: true,
  })
}

export async function sendFlashcardPublishRequest(setId: number, id: number) {
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/flashcards/${id}/publish`)
  return apiClient.put(`/flashcard-sets/${setId}/flashcards/${id}/publish`)
}

export async function sendFlashcardBulkCreationRequest(setId: number, flashcards: Flashcard[]) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/bulk`)
  return apiClient.post<FlashcardBulkCreationResponse>(
    `/flashcard-sets/${setId}/flashcards/bulk`,
    { requests: flashcards },
    // after a lost answer a retry would add the flashcards twice
    { timeout: LONG_TIMEOUT_MS, 'axios-retry': { retries: 0 } },
  )
}

export async function sendFlashcardLaunchRequest(setId: number, ids: number[]) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/launch`)
  const request: FlashcardLaunchRequest = { ids: ids.map((id) => ({ id })) }
  return apiClient.post<FlashcardLaunchResponse>(
    `/flashcard-sets/${setId}/flashcards/launch`,
    request,
  )
}

export async function sendFlashcardMoveBackRequest(
  setId: number,
  ids: number[],
  reviewDate: string,
) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/move-back`)
  const request: FlashcardMoveBackRequest = { ids: ids.map((id) => ({ id })), reviewDate }
  return apiClient.post<FlashcardMoveBackResponse>(
    `/flashcard-sets/${setId}/flashcards/move-back`,
    request,
  )
}

export async function sendFlashcardContentUpdateRequest(
  setId: number,
  id: number,
  changes: Partial<FlashcardContent>,
) {
  Log.log(LogTag.PATCH, `/flashcard-sets/${setId}/flashcards/${id}`)
  return apiClient.patch<Flashcard>(`/flashcard-sets/${setId}/flashcards/${id}`, changes)
}

export async function sendFlashcardBulkRemovalRequest(setId: number, ids: number[]) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/bulk`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/bulk`, {
    params: { ids: ids.join(',') },
  })
}

export async function sendFlashcardRemovalRequest(setId: number, id: number) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/${id}`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/${id}`)
}
