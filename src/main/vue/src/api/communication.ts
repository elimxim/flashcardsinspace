import type { Chronoday, DayStreak } from '@/features/flashcards/chrono/chrono.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import type { ReviewSession } from '@/features/review/review-model.ts'
import type { ReviewSessionType } from '@/features/review/review-session.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

export interface Page<T> {
  content: T[]
  totalPages: number
  last: boolean
}

export interface ErrorResponseBody {
  timestamp: Date
  statusCode: number
  statusError: string
  errorCode: string
  message?: string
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

export interface ChronodayId {
  id: number
}

export interface FlashcardCreationResponse {
  flashcard: Flashcard
}

export interface FlashcardBulkCreationResponse {
  flashcards: Flashcard[]
}

export interface FlashcardLaunchRequest {
  ids: { id: number }[]
}

export interface FlashcardLaunchResponse {
  flashcards: Flashcard[]
  launchedIds: number[]
  initialized: boolean
}

export interface FlashcardContentUpdateRequest {
  frontSide: string | null
  backSide: string | null
}

export interface FlashcardReviewUpdateRequest {
  reviewDate: string // LocalDate
  fromStage: string
  toStage: string
}

export interface FlashcardSessionUpdateRequest {
  reviewRequest: FlashcardReviewUpdateRequest
  sessionRequest: ReviewSessionUpdateRequest
}

export interface FlashcardSessionUpdateResponse extends Flashcard {
  session: ReviewSession
}

export interface FlashcardReviewUpdateItem {
  id: number
  reviewRequest: FlashcardReviewUpdateRequest
}

export interface FlashcardSessionBulkUpdateRequest {
  items: FlashcardReviewUpdateItem[]
  sessionRequest: ReviewSessionUpdateRequest
}

export interface FlashcardSessionBulkUpdateResponse {
  flashcards: Flashcard[]
  session: ReviewSession
}

export interface FlashcardMoveBackRequest {
  ids: FlashcardId[]
  reviewDate: string // LocalDate
}

export interface FlashcardMoveBackResponse {
  flashcards: Flashcard[]
}

export interface SessionAttachment {
  sessionId: number
  request: ReviewSessionUpdateRequest
}

export interface FlashcardSetSuspendResponse {
  flashcardSet: FlashcardSet
  currDay: Chronoday
  chronodays: Chronoday[]
}

export interface QuizMetadataRequest {
  type: ReviewSessionType.QUIZ
  stages?: string[]
  currRoundFlashcardIds?: number[]
  nextRoundFlashcardIds?: number[]
  overallCorrectCount?: number
  overallIncorrectCount?: number
  elapsedTotalTime?: number
}

export interface SelectedMetadataRequest {
  type: ReviewSessionType.SELECTED
  selectedFlashcardIds?: number[]
}

export type ReviewSessionMetadataRequest = QuizMetadataRequest | SelectedMetadataRequest

export interface ReviewSessionCreateRequest {
  type: string
  chronodayId: number
  metadata?: ReviewSessionMetadataRequest | undefined
}

export interface ReviewSessionUpdateRequest {
  elapsedTime: number
  flashcardIds?: FlashcardId[]
  finished?: boolean
  metadata?: ReviewSessionMetadataRequest | undefined
}

export interface FlashcardId {
  id: number
}

export interface VerificationIntentResponse {
  result: string
  type: string | null
  attempts: number | null
}
