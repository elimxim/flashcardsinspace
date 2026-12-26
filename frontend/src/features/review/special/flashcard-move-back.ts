import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import {
  sendFlashcardSessionUpdateRequest,
  type SessionAttachment,
} from '@/features/review/review-api.ts'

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
