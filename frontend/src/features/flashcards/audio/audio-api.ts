import apiClient from '@/shared/api/clients/api-client.ts'
import { LONG_TIMEOUT_MS } from '@/shared/api/retry-config.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type {
  FlashcardAudio,
  FlashcardAudioMetadata,
} from '@/features/flashcards/flashcard-model.ts'

export async function sendFlashcardAudioMetadataGetRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/audios/metadata`)
  return apiClient.get<FlashcardAudioMetadata[]>(`/flashcard-sets/${setId}/audios/metadata`)
}

export async function sendFlashcardAudioUploadRequest(
  setId: number,
  flashcardId: number,
  side: string,
  audioBlob: Blob,
) {
  const ext = audioBlob.type.includes('ogg')
    ? 'ogg'
    : audioBlob.type.includes('mp4')
      ? 'm4a'
      : audioBlob.type.includes('webm')
        ? 'webm'
        : 'unknown'

  const form = new FormData()
  form.append('side', side)
  form.append(
    'file',
    new File([audioBlob], `voice-${Date.now()}.${ext}`, {
      type: audioBlob.type,
    }),
  )

  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio?side=${side}`)
  return apiClient.post<FlashcardAudio>(
    `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio`,
    form,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: LONG_TIMEOUT_MS,
    },
  )
}

export async function sendFlashcardAudioGetRequest(
  setId: number,
  flashcardId: number,
  side: string,
  signal?: AbortSignal,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio?side=${side}`)
  return apiClient.get<Blob>(`/flashcard-sets/${setId}/flashcards/${flashcardId}/audio`, {
    responseType: 'blob',
    timeout: LONG_TIMEOUT_MS,
    params: { side: side },
    signal: signal,
  })
}

export async function sendFlashcardAudioFetchByIdRequest(
  setId: number,
  flashcardId: number,
  audioId: number,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
  return apiClient.get<Blob>(
    `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`,
    {
      responseType: 'blob',
      timeout: LONG_TIMEOUT_MS,
    },
  )
}

export async function sendFlashcardAudioRemovalRequest(
  setId: number,
  flashcardId: number,
  audioId: number,
) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
}
