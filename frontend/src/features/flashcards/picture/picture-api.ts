import apiClient from '@/shared/api/clients/api-client.ts'
import { LONG_TIMEOUT_MS } from '@/shared/api/retry-config.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type {
  FlashcardPicture,
  FlashcardPictureMetadata,
} from '@/features/flashcards/flashcard-model.ts'

export async function sendFlashcardPictureMetadataRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/pictures/metadata`)
  return apiClient.get<FlashcardPictureMetadata[]>(`/flashcard-sets/${setId}/pictures/metadata`)
}

export async function sendFlashcardPictureThumbnailsRequest(
  setId: number,
  flashcardIds: number[],
  side: string,
  signal?: AbortSignal,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/pictures/thumbnails?side=${side}`)
  return apiClient.get<Blob>(`/flashcard-sets/${setId}/pictures/thumbnails`, {
    responseType: 'blob',
    params: { side, ids: flashcardIds.join(',') },
    signal: signal,
  })
}

export async function sendFlashcardPictureUploadRequest(
  setId: number,
  flashcardId: number,
  side: string,
  pictureBlob: Blob,
) {
  const form = new FormData()
  form.append('side', side)
  form.append(
    'file',
    new File([pictureBlob], `picture-${Date.now()}.webp`, {
      type: 'image/webp',
    }),
  )

  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/${flashcardId}/picture?side=${side}`)
  return apiClient.post<FlashcardPicture>(
    `/flashcard-sets/${setId}/flashcards/${flashcardId}/picture`,
    form,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: LONG_TIMEOUT_MS,
    },
  )
}

export async function sendFlashcardPictureGetRequest(
  setId: number,
  flashcardId: number,
  side: string,
  signal?: AbortSignal,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/flashcards/${flashcardId}/picture?side=${side}`)
  return apiClient.get<Blob>(`/flashcard-sets/${setId}/flashcards/${flashcardId}/picture`, {
    responseType: 'blob',
    timeout: LONG_TIMEOUT_MS,
    params: { side },
    signal: signal,
  })
}

export async function sendFlashcardPictureRemovalRequest(
  setId: number,
  flashcardId: number,
  pictureId: number,
) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/${flashcardId}/picture/${pictureId}`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/${flashcardId}/picture/${pictureId}`)
}
