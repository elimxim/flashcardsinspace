import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import {
  sendFlashcardBulkRemovalRequest,
  sendFlashcardLaunchRequest,
  sendFlashcardMoveBackRequest,
  sendFlashcardRemovalRequest,
  sendFlashcardSessionUpdateRequest,
} from '@/api/api-client.ts'
import type { SessionAttachment } from '@/api/communication.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { useAudioCache } from '@/features/flashcards/audio/audio-cache.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { usePictureCache } from '@/features/flashcards/picture/picture-cache.ts'
import { usePictureThumbnailStore } from '@/features/flashcards/picture/picture-thumbnail-store.ts'
import { reloadInitializedFlashcardSet } from '@/features/flashcards/flashcard-stores-loading.ts'

export async function removeFlashcard(setId: number, flashcardId: number): Promise<void> {
  await sendFlashcardRemovalRequest(setId, flashcardId)
  forgetFlashcards(setId, [flashcardId])
}

export async function removeFlashcards(setId: number, flashcardIds: number[]): Promise<void> {
  await sendFlashcardBulkRemovalRequest(setId, flashcardIds)
  forgetFlashcards(setId, flashcardIds)
}

function forgetFlashcards(setId: number, flashcardIds: number[]) {
  const flashcardStore = useFlashcardStore()
  const flashcardSetStore = useFlashcardSetStore()
  const audioStore = useAudioStore()
  const audioCache = useAudioCache()
  const pictureStore = usePictureStore()
  const pictureCache = usePictureCache()
  const thumbnailStore = usePictureThumbnailStore()
  for (const flashcardId of flashcardIds) {
    flashcardStore.removeFlashcard(flashcardId)
    flashcardSetStore.decrementFlashcardsNumber(setId)
    for (const side of [flashcardSides.FRONT, flashcardSides.BACK]) {
      audioStore.removeAudioId(flashcardId, side)
      audioCache.deleteAudio(flashcardId, side)
      pictureStore.removePictureId(flashcardId, side)
      pictureCache.deletePicture(flashcardId, side)
      thumbnailStore.deleteThumbnail(flashcardId, side)
    }
  }
}

export async function moveFlashcardBack(
  setId: number,
  flashcardId: number,
  chronodate: string,
  session: SessionAttachment,
): Promise<Flashcard> {
  const response = await sendFlashcardSessionUpdateRequest(
    setId,
    {
      flashcardId,
      reviewDate: chronodate,
      fromStage: specialStages.OUTER_SPACE.name,
      toStage: specialStages.WAITING_ROOM.name,
    },
    session,
  )

  useFlashcardStore().changeFlashcard(response.data)
  return response.data
}

export async function moveFlashcardsBack(
  setId: number,
  flashcardIds: number[],
  chronodate: string,
): Promise<Flashcard[]> {
  const response = await sendFlashcardMoveBackRequest(setId, flashcardIds, chronodate)
  const flashcardStore = useFlashcardStore()
  response.data.flashcards.forEach((flashcard) => flashcardStore.changeFlashcard(flashcard))
  return response.data.flashcards
}

export async function moveFlashcardsToS1(
  setId: number,
  flashcards: Flashcard[],
): Promise<number[]> {
  const flashcardIds = flashcards.map((flashcard) => flashcard.id)
  const response = await sendFlashcardLaunchRequest(setId, flashcardIds)
  const flashcardStore = useFlashcardStore()
  response.data.flashcards.forEach((flashcard) => flashcardStore.changeFlashcard(flashcard))
  if (response.data.initialized) await reloadInitializedFlashcardSet(setId)
  return response.data.launchedIds
}
