import apiClient from '@/shared/api/clients/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import type { FlashcardSet, FlashcardSetExtra } from '@/features/flashcards/flashcard-set-model.ts'

/** The server keeps the values that are left out */
export type FlashcardSetChanges = Partial<Pick<FlashcardSet, 'name' | 'languageId' | 'status'>>

export interface FlashcardSetSuspendResponse {
  flashcardSet: FlashcardSet
  currDay: Chronoday
  chronodays: Chronoday[]
}

export async function sendFlashcardSetsGetRequest() {
  Log.log(LogTag.GET, `/flashcard-sets`)
  return apiClient.get<FlashcardSet[]>('/flashcard-sets')
}

export async function sendFlashcardSetExtraRequest() {
  Log.log(LogTag.GET, `/flashcard-sets/extra`)
  return apiClient.get<FlashcardSetExtra[]>('/flashcard-sets/extra')
}

export async function sendFlashcardSetSuspendRequest(id: number, changes: FlashcardSetChanges) {
  Log.log(LogTag.POST, `/flashcard-sets/${id}/suspend`)
  return apiClient.post<FlashcardSetSuspendResponse>(`/flashcard-sets/${id}/suspend`, changes)
}

export async function sendFlashcardSetGetRequest(id: number) {
  Log.log(LogTag.GET, `flashcard-sets/${id}`)
  return apiClient.get<FlashcardSet>(`/flashcard-sets/${id}`)
}

export async function sendFlashcardSetUpdateRequest(id: number, changes: FlashcardSetChanges) {
  Log.log(LogTag.PATCH, `flashcard-sets/${id}`)
  return apiClient.patch<FlashcardSet>(`/flashcard-sets/${id}`, changes)
}

export async function sendFlashcardSetRemovalRequest(id: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${id}`)
  return apiClient.delete(`/flashcard-sets/${id}`)
}

export async function sendFlashcardSetCreationRequest(flashcardSet: FlashcardSet) {
  Log.log(LogTag.POST, `/flashcard-sets`)
  return apiClient.post<FlashcardSet>(`/flashcard-sets`, flashcardSet)
}
