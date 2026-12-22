import axios from 'axios'
import {
  type ChronoBulkUpdateRequest,
  type ChronodayId,
  ChronoSyncResponse,
  ChronoUpdateResponse,
  FlashcardBulkCreationResponse,
  FlashcardCreationResponse,
  type FlashcardLaunchRequest,
  FlashcardLaunchResponse,
  type FlashcardContentUpdateRequest,
  type FlashcardMoveBackRequest,
  type FlashcardMoveBackResponse,
  type FlashcardReviewUpdateRequest,
  type FlashcardSessionBulkUpdateRequest,
  type FlashcardSessionBulkUpdateResponse,
  type FlashcardSessionUpdateRequest,
  type FlashcardSessionUpdateResponse,
  FlashcardSetSuspendResponse,
  Page,
  ReviewSessionCreateRequest,
  ReviewSessionUpdateRequest,
  SessionAttachment,
} from '@/api/communication.ts'
import {
  Flashcard,
  FlashcardAudio,
  FlashcardAudioMetadata,
  FlashcardPicture,
  FlashcardPictureMetadata,
  type FlashcardReview,
  FlashcardSet,
  FlashcardSetExtra,
} from '@/model/flashcard.ts'
import { Chronoday } from '@/model/chrono.ts'
import { configureDateTransformers } from './date-transformers.ts'
import { configureTokenRefreshInterceptor } from '@/api/token-refresh.ts'
import { configureRetry, DEFAULT_TIMEOUT_MS, LONG_TIMEOUT_MS } from '@/api/retry-config.ts'
import { User } from '@/model/user.ts'
import { QuizReviewSession, ReviewSession } from '@/model/review.ts'
import {
  type UserTask,
  type UserTaskLimits,
  type UserTaskRequest,
  type UserTaskRun,
  type UserTaskRunStatus,
  type UserTaskSettableStatus,
  type UserTaskState,
  type UserTaskType,
} from '@/model/user-task.ts'
import { Log, LogTag } from '@/utils/logger.ts'

const apiClient = axios.create({
  baseURL: '/api',
  withCredentials: true,
  timeout: DEFAULT_TIMEOUT_MS,
})

configureDateTransformers(apiClient)
configureTokenRefreshInterceptor(apiClient)
configureRetry(apiClient)

export default apiClient

export async function sendFlashcardSetsGetRequest() {
  Log.log(LogTag.GET, `/flashcard-sets`)
  return apiClient.get<FlashcardSet[]>('/flashcard-sets')
}

export async function sendFlashcardSetExtraRequest() {
  Log.log(LogTag.GET, `/flashcard-sets/extra`)
  return apiClient.get<FlashcardSetExtra[]>('/flashcard-sets/extra')
}

export async function sendFlashcardSetSuspendRequest(id: number, flashcardSet: FlashcardSet) {
  Log.log(LogTag.POST, `/flashcard-sets/${id}/suspend`)
  return apiClient.post<FlashcardSetSuspendResponse>(`/flashcard-sets/${id}/suspend`, flashcardSet)
}

export async function sendFlashcardSetGetRequest(id: number) {
  Log.log(LogTag.GET, `flashcard-sets/${id}`)
  return apiClient.get<FlashcardSet>(`/flashcard-sets/${id}`)
}

export async function sendFlashcardSetUpdateRequest(id: number, flashcardSet: FlashcardSet) {
  Log.log(LogTag.PUT, `flashcard-sets/${id}`)
  return apiClient.put<FlashcardSet>(`/flashcard-sets/${id}`, flashcardSet)
}

export async function sendFlashcardSetRemovalRequest(id: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${id}`)
  return apiClient.delete(`/flashcard-sets/${id}`)
}

export async function sendFlashcardSetCreationRequest(flashcardSet: FlashcardSet) {
  Log.log(LogTag.POST, `/flashcard-sets`)
  return apiClient.post<FlashcardSet>(`/flashcard-sets`, flashcardSet)
}

export async function sendFlashcardsGetRequest(setId: number): Promise<Flashcard[]> {
  const first = await sendFlashcardsGetPageRequest(setId, 0)
  const all: Flashcard[] = [...first.data.content]
  for (let page = 1; page < first.data.totalPages; page++) {
    const response = await sendFlashcardsGetPageRequest(setId, page)
    const pageContent = response.data.content
    const last = response.data.last
    Log.log(
      LogTag.DEBUG,
      `Fetched page ${page} (last: ${last}): ${all.length} + ${pageContent.length} flashcards`,
    )
    all.push(...pageContent)
    if (last) break
  }
  return all
}

export async function sendFlashcardsGetPageRequest(setId: number, page: number) {
  Log.log(LogTag.GET, `flashcards-sets/${setId}/flashcards?page=${page}`)
  return apiClient.get<Page<Flashcard>>(`/flashcard-sets/${setId}/flashcards`, { params: { page } })
}

export async function sendFlashcardCreationRequest(setId: number, flashcard: Flashcard) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards`)
  return apiClient.post<FlashcardCreationResponse>(`/flashcard-sets/${setId}/flashcards`, flashcard)
}

export async function sendFlashcardBulkCreationRequest(setId: number, flashcards: Flashcard[]) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/bulk`)
  return apiClient.post<FlashcardBulkCreationResponse>(`/flashcard-sets/${setId}/flashcards/bulk`, {
    requests: flashcards,
  })
}

export async function sendFlashcardLaunchRequest(setId: number, ids: number[]) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/launch`)
  const request: FlashcardLaunchRequest = { ids: ids.map((id) => ({ id })) }
  return apiClient.post<FlashcardLaunchResponse>(
    `/flashcard-sets/${setId}/flashcards/launch`,
    request,
  )
}

export async function sendFlashcardMoveBackRequest(
  setId: number,
  ids: number[],
  reviewDate: string,
) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/move-back`)
  const request: FlashcardMoveBackRequest = { ids: ids.map((id) => ({ id })), reviewDate }
  return apiClient.post<FlashcardMoveBackResponse>(
    `/flashcard-sets/${setId}/flashcards/move-back`,
    request,
  )
}

export async function sendFlashcardContentUpdateRequest(
  setId: number,
  id: number,
  request: FlashcardContentUpdateRequest,
) {
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/flashcards/${id}`)
  return apiClient.put<Flashcard>(`/flashcard-sets/${setId}/flashcards/${id}`, request)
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
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/flashcards/${review.flashcardId}/review`)
  return apiClient.put<FlashcardSessionUpdateResponse>(
    `/flashcard-sets/${setId}/flashcards/${review.flashcardId}/review`,
    request,
    { params: { sessionId: session.sessionId } },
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
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/flashcards/bulk/review`)
  return apiClient.put<FlashcardSessionBulkUpdateResponse>(
    `/flashcard-sets/${setId}/flashcards/bulk/review`,
    request,
    { params: { sessionId: session.sessionId } },
  )
}

function toReviewRequest(review: FlashcardReview): FlashcardReviewUpdateRequest {
  return { reviewDate: review.reviewDate, fromStage: review.fromStage, toStage: review.toStage }
}

export async function sendFlashcardBulkRemovalRequest(setId: number, ids: number[]) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/bulk`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/bulk`, {
    params: { ids: ids.join(',') },
  })
}

export async function sendFlashcardRemovalRequest(setId: number, id: number) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/${id}`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/${id}`)
}

export async function sendChronoSyncRequest(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync`)
  return apiClient.post<ChronoSyncResponse>(`/flashcard-sets/${setId}/chrono/sync`)
}

export async function sendChronoSyncNextDay(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync/next`)
  return apiClient.post<void>(`/flashcard-sets/${setId}/chrono/sync/next`)
}

export async function sendChronoSyncPrevDay(setId: number) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/chrono/sync/prev`)
  return apiClient.post<void>(`/flashcard-sets/${setId}/chrono/sync/prev`)
}

export async function sendChronoBulkUpdateRequest(
  setId: number,
  status: string,
  days: Chronoday[],
) {
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/chrono/bulk`)
  const request: ChronoBulkUpdateRequest = {
    ids: days.map((v): ChronodayId => ({ id: v.id })),
    status: status,
  }

  return apiClient.put<ChronoUpdateResponse>(`/flashcard-sets/${setId}/chrono/bulk`, request)
}

export async function sendFlashcardAudioMetadataGetRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/audios/metadata`)
  return apiClient.get<FlashcardAudioMetadata[]>(`/flashcard-sets/${setId}/audios/metadata`)
}

export async function sendFlashcardAudioUploadRequest(
  setId: number,
  flashcardId: number,
  side: string,
  audioBlob: Blob,
) {
  const ext = audioBlob.type.includes('ogg')
    ? 'ogg'
    : audioBlob.type.includes('mp4')
      ? 'm4a'
      : audioBlob.type.includes('webm')
        ? 'webm'
        : 'unknown'

  const form = new FormData()
  form.append('side', side)
  form.append(
    'file',
    new File([audioBlob], `voice-${Date.now()}.${ext}`, {
      type: audioBlob.type,
    }),
  )

  Log.log(LogTag.POST, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio?side=${side}`)
  return apiClient.post<FlashcardAudio>(
    `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio`,
    form,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: LONG_TIMEOUT_MS,
    },
  )
}

export async function sendFlashcardAudioGetRequest(
  setId: number,
  flashcardId: number,
  side: string,
  signal?: AbortSignal,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio?side=${side}`)
  return apiClient.get<Blob>(`/flashcard-sets/${setId}/flashcards/${flashcardId}/audio`, {
    responseType: 'blob',
    timeout: LONG_TIMEOUT_MS,
    params: { side: side },
    signal: signal,
  })
}

export async function sendFlashcardAudioFetchByIdRequest(
  setId: number,
  flashcardId: number,
  audioId: number,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
  return apiClient.get<Blob>(
    `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`,
    {
      responseType: 'blob',
      timeout: LONG_TIMEOUT_MS,
    },
  )
}

export async function sendFlashcardAudioRemovalRequest(
  setId: number,
  flashcardId: number,
  audioId: number,
) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
  return apiClient.delete(`/flashcard-sets/${setId}/flashcards/${flashcardId}/audio/${audioId}`)
}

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

export async function sendUserTimezoneUpdateRequest(timezone: string) {
  Log.log(LogTag.PUT, `/users/me/timezone`)
  return apiClient.put<User>(`/users/me/timezone`, {
    timezone: timezone,
  })
}

export async function sendUserUpdateRequest(
  username: string,
  userEmail: string,
  languageId: number | undefined,
) {
  Log.log(LogTag.PUT, `/users`)
  return apiClient.put<User>(`/users`, {
    name: username,
    email: userEmail,
    languageId: languageId,
  })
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
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/review-sessions/${id}`)
  return apiClient.put<ReviewSession>(`/flashcard-sets/${setId}/review-sessions/${id}`, request)
}

export async function sendUserTaskLimitsGetRequest() {
  Log.log(LogTag.GET, '/properties/tasks/limits')
  return apiClient.get<Record<UserTaskType, UserTaskLimits>>('/properties/tasks/limits')
}

export async function sendUserTasksGetRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks`)
  return apiClient.get<UserTask[]>(`/flashcard-sets/${setId}/tasks`)
}

export async function sendUserTaskCreateRequest(setId: number, request: UserTaskRequest) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/tasks`)
  return apiClient.post<UserTask>(`/flashcard-sets/${setId}/tasks`, request)
}

export async function sendUserTaskUpdateRequest(
  setId: number,
  id: number,
  request: UserTaskRequest,
) {
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/tasks/${id}`)
  return apiClient.put<UserTask>(`/flashcard-sets/${setId}/tasks/${id}`, request)
}

export async function sendUserTaskStatusUpdateRequest(
  setId: number,
  id: number,
  status: UserTaskSettableStatus,
) {
  Log.log(LogTag.PUT, `/flashcard-sets/${setId}/tasks/${id}/status`)
  return apiClient.put<UserTask>(`/flashcard-sets/${setId}/tasks/${id}/status`, { status })
}

export async function sendUserTaskRemovalRequest(setId: number, id: number) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/tasks/${id}`)
  return apiClient.delete(`/flashcard-sets/${setId}/tasks/${id}`)
}

export async function sendUserTaskStateGetRequest(setId: number, id: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/${id}/state`)
  return apiClient.get<UserTaskState>(`/flashcard-sets/${setId}/tasks/${id}/state`)
}

export async function sendUserTaskLatestRunGetRequest(
  setId: number,
  type: UserTaskType,
  status: UserTaskRunStatus,
): Promise<UserTaskRun | undefined> {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/runs/latest?type=${type}&status=${status}`)
  const response = await apiClient.get<UserTaskRun>(`/flashcard-sets/${setId}/tasks/runs/latest`, {
    params: { type, status },
  })
  return response.status === 204 ? undefined : response.data
}

export async function sendUserTaskRunsGetRequest(
  setId: number,
  id: number,
  page: number,
  size: number,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/${id}/runs?page=${page}&size=${size}`)
  return apiClient.get<Page<UserTaskRun>>(`/flashcard-sets/${setId}/tasks/${id}/runs`, {
    params: { page, size },
  })
}
