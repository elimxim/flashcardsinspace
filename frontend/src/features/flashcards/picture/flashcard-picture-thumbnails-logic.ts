import { usePictureThumbnailStore } from '@/features/flashcards/picture/picture-thumbnail-store.ts'
import { sendFlashcardPictureThumbnailsRequest } from '@/features/flashcards/picture/picture-api.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'

export async function requestFlashcardPictureThumbnails(
  flashcardSetId: number,
  flashcardIds: number[],
  flashcardSide: string,
  signal?: AbortSignal,
): Promise<void> {
  const thumbnailStore = usePictureThumbnailStore()
  const response = await sendFlashcardPictureThumbnailsRequest(
    flashcardSetId,
    flashcardIds,
    flashcardSide,
    signal,
  )

  const thumbnails = new Map<number, Blob>()

  if (response.status !== 204) {
    const body = new Response(response.data, {
      headers: { 'Content-Type': String(response.headers['content-type']) },
    })
    const parts = await body.formData()
    parts.forEach((part, name) => {
      if (part instanceof Blob) thumbnails.set(Number(name), part)
    })
  }

  thumbnailStore.switchSet(flashcardSetId)
  flashcardIds.forEach((flashcardId) =>
    thumbnailStore.setThumbnail(flashcardId, flashcardSide, thumbnails.get(flashcardId) ?? null),
  )

  Log.log(
    LogTag.LOGIC,
    `Received ${thumbnails.size} of ${flashcardIds.length} picture thumbnails for FlashcardSet.id=${flashcardSetId}`,
  )
}
