import { ReviewSessionType } from '@/features/review/review-session.ts'

export interface FlashcardReview {
  flashcardId: number
  reviewDate: string // "yyyy-MM-dd"
  fromStage: string
  toStage: string
}

interface ReviewSessionFields {
  id: number
  flashcardIds: number[]
  elapsedTime: number
  startedAt: Date // ZonedDateTime
  finishedAt: Date | null // ZonedDateTime
  lastUpdatedAt: Date | null // ZonedDateTime
}

export interface QuizReviewSession extends ReviewSessionFields {
  type: ReviewSessionType.QUIZ
  metadata: QuizMetadata | null
}

export interface SelectedReviewSession extends ReviewSessionFields {
  type: ReviewSessionType.SELECTED
  metadata: SelectedMetadata | null
}

export interface PlainReviewSession extends ReviewSessionFields {
  type:
    | ReviewSessionType.LIGHTSPEED
    | ReviewSessionType.WAITING_ROOM
    | ReviewSessionType.ATTEMPTED
    | ReviewSessionType.OUTER_SPACE
  metadata: null
}

export type ReviewSession = QuizReviewSession | SelectedReviewSession | PlainReviewSession

export interface QuizMetadata {
  stages?: string[]
  round?: number
  currRoundFlashcardIds?: number[]
  nextRoundFlashcardIds?: number[]
  overallCorrectCount?: number
  overallIncorrectCount?: number
  elapsedTotalTime?: number
}

export interface SelectedMetadata {
  selectedFlashcardIds?: number[]
}
