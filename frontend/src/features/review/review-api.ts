import apiClient from '@/shared/api/clients/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { FlashcardId } from '@/features/flashcards/flashcard-api.ts'
import type { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import type {
  FlashcardReview,
  QuizReviewSession,
  ReviewSession,
} from '@/features/review/review-model.ts'
import type { ReviewSessionType } from '@/features/review/review-session.ts'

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

export interface SessionAttachment {
  sessionId: number
  request: ReviewSessionUpdateRequest
}

export interface FlashcardReviewUpdateRequest {
  reviewDate: string // LocalDate
  fromStage: string
  toStage: string
}

export interface FlashcardReviewUpdateItem {
  id: number
  reviewRequest: FlashcardReviewUpdateRequest
}

export interface FlashcardSessionUpdateRequest {
  reviewRequest: FlashcardReviewUpdateRequest
  sessionRequest: ReviewSessionUpdateRequest
}

export interface FlashcardSessionUpdateResponse extends Flashcard {
  session: ReviewSession
}

export interface FlashcardSessionBulkUpdateRequest {
  items: FlashcardReviewUpdateItem[]
  sessionRequest: ReviewSessionUpdateRequest
}

export interface FlashcardSessionBulkUpdateResponse {
  flashcards: Flashcard[]
  session: ReviewSession
}

export async function sendLatestUncompletedQuizGetRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/review-sessions/latest-uncompleted-quiz`)
  return apiClient.get<QuizReviewSession>(
    `/flashcard-sets/${setId}/review-sessions/latest-uncompleted-quiz`,
  )
}

export async function sendReviewSessionGetRequest(setId: number, id: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/review-sessions/${id}`)
  return apiClient.get<ReviewSession>(`/flashcard-sets/${setId}/review-sessions/${id}`)
}

export async function sendReviewSessionCreateRequest(
  setId: number,
  request: ReviewSessionCreateRequest,
) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/review-sessions`)
  return apiClient.post<ReviewSession>(`/flashcard-sets/${setId}/review-sessions`, request)
}

export async function sendReviewSessionChildCreateRequest(
  setId: number,
  parentId: number,
  request: ReviewSessionCreateRequest,
) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/review-sessions/${parentId}/children`)
  return apiClient.post<ReviewSession>(
    `/flashcard-sets/${setId}/review-sessions/${parentId}/children`,
    request,
  )
}

export async function sendReviewSessionUpdateRequest(
  setId: number,
  id: number,
  request: ReviewSessionUpdateRequest,
) {
  Log.log(LogTag.PATCH, `/flashcard-sets/${setId}/review-sessions/${id}`)
  return apiClient.patch<ReviewSession>(`/flashcard-sets/${setId}/review-sessions/${id}`, request)
}

export async function sendFlashcardSessionUpdateRequest(
  setId: number,
  review: FlashcardReview,
  session: SessionAttachment,
) {
  const request: FlashcardSessionUpdateRequest = {
    reviewRequest: toReviewRequest(review),
    sessionRequest: session.request,
  }
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/review-sessions/${session.sessionId}/flashcards/${review.flashcardId}`)
  return apiClient.put<FlashcardSessionUpdateResponse>(
    `/flashcard-sets/${setId}/review-sessions/${session.sessionId}/flashcards/${review.flashcardId}`,
    request,
  )
}

export async function sendFlashcardSessionBulkUpdateRequest(
  setId: number,
  reviews: FlashcardReview[],
  session: SessionAttachment,
) {
  const request: FlashcardSessionBulkUpdateRequest = {
    items: reviews.map((review) => ({
      id: review.flashcardId,
      reviewRequest: toReviewRequest(review),
    })),
    sessionRequest: session.request,
  }
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/review-sessions/${session.sessionId}/flashcards/bulk`)
  return apiClient.put<FlashcardSessionBulkUpdateResponse>(
    `/flashcard-sets/${setId}/review-sessions/${session.sessionId}/flashcards/bulk`,
    request,
  )
}

function toReviewRequest(review: FlashcardReview): FlashcardReviewUpdateRequest {
  return { reviewDate: review.reviewDate, fromStage: review.fromStage, toStage: review.toStage }
}
