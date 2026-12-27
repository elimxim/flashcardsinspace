import { QuizReviewSession, ReviewSession } from '@/features/review/review-model.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { sendLatestUncompletedQuizGetRequest } from '@/features/review/review-api.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

export function readQuizSession(session: ReviewSession, flashcards: Flashcard[]) {
  const metadata = session.type === ReviewSessionType.QUIZ ? session.metadata : undefined
  const stages = metadata?.stages ?? []
  const round = metadata?.round ?? 1
  const overallCorrect = metadata?.overallCorrectCount ?? 0
  const overallIncorrect = metadata?.overallIncorrectCount ?? 0
  // elapsedTotalTime already includes this session's elapsedTime
  const elapsedTotal = metadata?.elapsedTotalTime ?? 0
  const elapsedPrevious = Math.max(0, elapsedTotal - session.elapsedTime)

  const reviewedFlashcardIdSet = new Set(session.flashcardIds ?? [])
  const currRoundFlashcardIdSet = new Set(metadata?.currRoundFlashcardIds ?? [])
  const nextRoundFlashcardIdSet = new Set(metadata?.nextRoundFlashcardIds ?? [])

  const currRound = flashcards.filter((f) => currRoundFlashcardIdSet.has(f.id))
  const nextRound = currRound.filter((f) => nextRoundFlashcardIdSet.has(f.id))
  const forReview = currRound.filter((f) => !reviewedFlashcardIdSet.has(f.id))

  return {
    stages,
    round,
    overallCorrect,
    overallIncorrect,
    elapsedPrevious, // elapsed time of the previous rounds
    currRound, // all flashcards for this session / quiz round
    nextRound, // flashcards for the next round
    forReview, // not yet reviewed flashcards
  }
}

export async function getActualLatestUncompletedQuizSession(
  flashcardSet: FlashcardSet | undefined,
  flashcards: Flashcard[],
): Promise<QuizReviewSession | undefined> {
  if (!flashcardSet || flashcards.length === 0) return

  const session = await getLatestUncompletedQuizSession(flashcardSet)
  if (session) {
    const { forReview, nextRound } = readQuizSession(session, flashcards)
    return forReview.length > 0 || nextRound.length > 0 ? session : undefined
  }
}

async function getLatestUncompletedQuizSession(
  flashcardSet: FlashcardSet,
): Promise<QuizReviewSession | undefined> {
  return await sendLatestUncompletedQuizGetRequest(flashcardSet.id)
    .then((response) => {
      if (response.status === 204) {
        return undefined
      } else {
        return response.data
      }
    })
    .catch((error) => {
      console.error(`Failed to fetch latest quiz session`, error.response?.data)
      return undefined
    })
}
