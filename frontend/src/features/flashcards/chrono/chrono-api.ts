import apiClient from '@/shared/api/clients/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { Chronoday, DayStreak } from '@/features/flashcards/chrono/chrono.ts'

export interface ChronodayId {
  id: number
}

export interface ChronoSyncResponse {
  chronodays: Chronoday[]
  currDay: Chronoday
  dayStreak: DayStreak
}

export interface ChronoBulkUpdateRequest {
  ids: ChronodayId[]
  status: string
}

export interface ChronoUpdateResponse {
  chronodays: Chronoday[]
  dayStreak: DayStreak
}

export async function sendChronoSyncRequest(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync`)
  return apiClient.post<ChronoSyncResponse>(`/flashcard-sets/${setId}/chrono/sync`)
}

export async function sendChronoSyncNextDay(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync/next`)
  return apiClient.post<void>(`/flashcard-sets/${setId}/chrono/sync/next`)
}

export async function sendChronoSyncPrevDay(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync/prev`)
  return apiClient.post<void>(`/flashcard-sets/${setId}/chrono/sync/prev`)
}

export async function sendChronoBulkUpdateRequest(
  setId: number,
  status: string,
  days: Chronoday[],
) {
  Log.log(LogTag.PATCH, `/flashcard-sets/${setId}/chrono/bulk`)
  const request: ChronoBulkUpdateRequest = {
    ids: days.map((v): ChronodayId => ({ id: v.id })),
    status: status,
  }

  return apiClient.patch<ChronoUpdateResponse>(`/flashcard-sets/${setId}/chrono/bulk`, request)
}
