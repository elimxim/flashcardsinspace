import type { Chronoday, DayStreak } from '@/model/chrono.ts'
import { Flashcard, FlashcardSet } from '@/model/flashcard.ts'
import { QuizMetadata, ReviewSession, SelectedMetadata } from '@/model/review.ts'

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

export interface FlashcardUpdateRequest extends Flashcard {
  sessionRequest?: ReviewSessionUpdateRequest | undefined
}

export interface FlashcardUpdateResponse extends Flashcard {
  session?: ReviewSession | undefined
}

export interface FlashcardBulkUpdateRequest {
  requests: { id: number; flashcard: Flashcard }[]
  sessionRequest?: ReviewSessionUpdateRequest | undefined
}

export interface FlashcardBulkUpdateResponse {
  flashcards: Flashcard[]
  session?: ReviewSession | undefined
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

export interface ReviewSessionCreateRequest {
  type: string
  chronodayId: number
  metadata?: QuizMetadata | SelectedMetadata
}

export interface ReviewSessionUpdateRequest {
  elapsedTime: number
  flashcardIds?: FlashcardId[]
  finished?: boolean
  metadata?: QuizMetadata | SelectedMetadata
}

export interface FlashcardId {
  id: number
}

export interface VerificationIntentResponse {
  result: string
  type?: string
  attempts?: number
}
