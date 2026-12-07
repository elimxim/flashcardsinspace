import { ReviewSessionType } from '@/core-logic/review-logic.ts'

interface ReviewSessionFields {
  id: number
  flashcardIds: number[]
  elapsedTime: number
  startedAt: Date // ZonedDateTime
  finishedAt?: Date | undefined // ZonedDateTime
  lastUpdatedAt?: Date | undefined // ZonedDateTime
}

export interface QuizReviewSession extends ReviewSessionFields {
  type: ReviewSessionType.QUIZ
  metadata?: QuizMetadata
}

export interface SelectedReviewSession extends ReviewSessionFields {
  type: ReviewSessionType.SELECTED
  metadata?: SelectedMetadata
}

export interface PlainReviewSession extends ReviewSessionFields {
  type:
    | ReviewSessionType.LIGHTSPEED
    | ReviewSessionType.WAITING_ROOM
    | ReviewSessionType.ATTEMPTED
    | ReviewSessionType.OUTER_SPACE
  metadata?: undefined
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
