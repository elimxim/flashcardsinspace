import {
  ReviewSessionCreateRequest,
  ReviewSessionMetadataRequest,
  ReviewSessionUpdateRequest,
  SessionAttachment,
} from '@/api/communication.ts'
import {
  sendFlashcardSessionBulkUpdateRequest,
  sendReviewSessionCreateRequest,
  sendReviewSessionGetRequest,
  sendReviewSessionUpdateRequest,
} from '@/api/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/api/user-api-error.ts'
import { Flashcard, FlashcardReview } from '@/features/flashcards/flashcard-model.ts'
import { useRouter } from 'vue-router'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { ref, Ref } from 'vue'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { errorResponseData } from '@/api/api-error.ts'
import { useStopWatch } from '@/features/review/stop-watch.ts'
import { QuizMetadata, ReviewSession, SelectedMetadata } from '@/features/review/review-model.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

export interface CreateOptions {
  elapsedTime?: number
  flashcardIdsToTrack?: number[]
  metadata?: QuizMetadata | SelectedMetadata
}

export interface LoadOrCreateOptions extends CreateOptions {
  sessionId?: number | undefined
  onboarding?: (session: ReviewSession) => void
}

export interface FlushOptions {
  metadata?: QuizMetadata
  all?: boolean
}

export interface ReviewSessionAttendant {
  readonly sessionId: Ref<number | undefined>
  readonly elapsedTime: Ref<number>

  init(session: ReviewSession): void

  create(options?: CreateOptions): Promise<void>

  loadOrCreate(options?: LoadOrCreateOptions): Promise<void>

  flush(options?: FlushOptions): Promise<void>

  touch(options?: FlushOptions): ReviewSessionUpdateRequest | undefined

  attach(flashcardIds: number[], metadata?: QuizMetadata): SessionAttachment | undefined

  update(reviews: FlashcardReview[], metadata?: QuizMetadata): Promise<Flashcard[]>

  track(flashcardId: number): void

  freeze(): void

  unfreeze(): void

  clear(): void
}

export function createReviewSessionAttendant(
  sessionType: ReviewSessionType,
  flashcardSet: Ref<FlashcardSet | undefined>,
  chronoDay: Ref<Chronoday>,
): ReviewSessionAttendant {
  const router = useRouter()

  const sessionId: Ref<number | undefined> = ref()
  const sessionElapsedTime = ref(0)
  const { startWatch, stopWatch, resetWatch } = useStopWatch(sessionElapsedTime)

  const trackedFlashcardIds: number[] = []

  let finished = false

  function init(session: ReviewSession) {
    clear()

    sessionId.value = session.id
    trackedFlashcardIds.push(...session.flashcardIds)
    sessionElapsedTime.value = session.elapsedTime
    finished = false

    if (shouldStartWatch(session)) startWatch()
  }

  function shouldStartWatch(session: ReviewSession) {
    if (session.type === ReviewSessionType.QUIZ) {
      return trackedFlashcardIds.length < (session.metadata?.currRoundFlashcardIds?.length ?? 0)
    }
    return !session.finishedAt
  }


  async function create(options: CreateOptions = {}) {
    const { elapsedTime = 0, flashcardIdsToTrack = [], metadata = undefined } = options

    if (!flashcardSet.value) {
      Log.log(
        LogTag.SYSTEM,
        `Can't create review session ${sessionType}, FlashcardSet is undefined`,
      )
      return Promise.resolve()
    }

    clear()

    sessionElapsedTime.value = elapsedTime
    trackedFlashcardIds.push(...flashcardIdsToTrack)

    const request: ReviewSessionCreateRequest = {
      type: sessionType,
      chronodayId: chronoDay.value.id,
      metadata: toMetadataRequest(metadata),
    }

    const reviewSession = await createReviewSession(flashcardSet.value, request)
    if (!reviewSession) {
      clear()
      await router.replace({
        query: {
          ...router.currentRoute.value.query,
          sessionId: undefined,
        },
      })
      return
    } else {
      sessionId.value = reviewSession.id
      await router.replace({
        query: {
          ...router.currentRoute.value.query,
          sessionId: reviewSession.id,
        },
      })

      startWatch()
    }
  }

  async function loadOrCreate(options: LoadOrCreateOptions = {}) {
    const {
      elapsedTime = 0,
      flashcardIdsToTrack = [],
      metadata = undefined,
      sessionId = undefined,
      onboarding = () => {},
    } = options

    if (!flashcardSet.value) {
      Log.log(
        LogTag.SYSTEM,
        `Can't create review session ${sessionType}, FlashcardSet is undefined`,
      )
      return Promise.resolve()
    }

    clear()

    if (sessionId) {
      const existingSession = await fetchReviewSession(flashcardSet.value, sessionId)
      if (existingSession && canBeOnboarded(existingSession)) {
        onboarding(existingSession)
        init(existingSession)
      } else if (canBeRecreated()) {
        await create({ elapsedTime, flashcardIdsToTrack, metadata })
      }
    } else {
      await create({ elapsedTime, flashcardIdsToTrack, metadata })
    }
  }

  function canBeOnboarded(session: ReviewSession): boolean {
    if (session.type === ReviewSessionType.QUIZ) return true
    return !session.finishedAt
  }

  function canBeRecreated(): boolean {
    return sessionType !== ReviewSessionType.QUIZ
  }

  async function flush(options: FlushOptions = {}): Promise<void> {
    if (finished) return

    if (!flashcardSet.value) {
      Log.log(LogTag.SYSTEM, `Can't flush review session ${sessionType}, FlashcardSet is undefined`)
      return Promise.resolve()
    } else if (!sessionId.value) {
      Log.log(
        LogTag.SYSTEM,
        `Can't flush lost review session for FlashcardSet ${flashcardSet.value.id}`,
      )
      return Promise.resolve()
    }

    const request = touch(options)
    if (!request) return

    await updateReviewSession(flashcardSet.value, sessionId.value, request)
  }

  function touch(options: FlushOptions = {}) {
    if (finished) return

    const { metadata = undefined, all = false } = options

    const request: ReviewSessionUpdateRequest = {
      elapsedTime: sessionElapsedTime.value,
      finished: all,
      metadata: toMetadataRequest(metadata),
    }

    if (all) {
      stopWatch()
      finished = true

      request.flashcardIds = [...trackedFlashcardIds].map((id) => ({ id: id }))
    } else {
      const lastFlashcardId = trackedFlashcardIds.at(-1)
      request.flashcardIds = lastFlashcardId ? [{ id: lastFlashcardId }] : []
    }

    return request
  }

  function toMetadataRequest(
    metadata: QuizMetadata | SelectedMetadata | undefined,
  ): ReviewSessionMetadataRequest | undefined {
    if (!metadata) return undefined
    switch (sessionType) {
      case ReviewSessionType.QUIZ:
        return { type: sessionType, ...metadata }
      case ReviewSessionType.SELECTED:
        return { type: sessionType, ...metadata }
      default:
        return undefined
    }
  }

  function attach(
    flashcardIds: number[],
    metadata?: QuizMetadata,
  ): SessionAttachment | undefined {
    if (finished || !sessionId.value) return undefined
    return {
      sessionId: sessionId.value,
      request: {
        elapsedTime: sessionElapsedTime.value,
        finished: false,
        flashcardIds: flashcardIds.map((id) => ({ id: id })),
        metadata: toMetadataRequest(metadata),
      },
    }
  }

  async function update(reviews: FlashcardReview[], metadata?: QuizMetadata) {
    const session = attach(reviews.map((it) => it.flashcardId), metadata)
    if (!flashcardSet.value || !session) throw new Error('Review session is undefined')
    const response = await sendFlashcardSessionBulkUpdateRequest(
      flashcardSet.value.id,
      reviews,
      session,
    )
    return response.data.flashcards
  }

  function track(flashcardId: number) {
    trackedFlashcardIds.push(flashcardId)
  }

  function freeze() {
    stopWatch()
  }

  function unfreeze() {
    Log.log(LogTag.DEBUG, "Unfreezing review session")
    startWatch()
  }

  function clear() {
    sessionId.value = undefined
    trackedFlashcardIds.length = 0
    resetWatch()
    finished = false
  }

  return {
    sessionId: sessionId,
    elapsedTime: sessionElapsedTime,
    init,
    create,
    loadOrCreate,
    flush,
    touch,
    attach,
    update,
    track,
    freeze,
    unfreeze,
    clear,
  }
}

export async function fetchReviewSession(
  flashcardSet: FlashcardSet,
  sessionId: number,
): Promise<ReviewSession | undefined> {
  return await sendReviewSessionGetRequest(flashcardSet.id, sessionId)
    .then((response) => {
      return response.data
    })
    .catch((error) => {
      Log.error(LogTag.LOGIC, `Failed to fetch review session ${sessionId}`, error.response?.data)
      useSpaceToaster().bakeError(
        userApiErrors.REVIEW_SESSION__FETCHING_FAILED,
        error.response?.data,
      )
      return undefined
    })
}

export async function createReviewSession(
  flashcardSet: FlashcardSet,
  request: ReviewSessionCreateRequest,
): Promise<ReviewSession | undefined> {
  try {
    const response = await sendReviewSessionCreateRequest(flashcardSet.id, request)
    Log.log(LogTag.LOGIC, `Review session ${request.type}-${response.data.id} created`)
    return response.data
  } catch (error) {
    Log.error(LogTag.LOGIC, `Failed to create review session ${request.type}`, error)
    useSpaceToaster().bakeError(
      userApiErrors.REVIEW_SESSION__CREATION_FAILED,
      errorResponseData(error),
    )
    return undefined
  }
}

export async function updateReviewSession(
  flashcardSet: FlashcardSet,
  sessionId: number,
  request: ReviewSessionUpdateRequest,
): Promise<ReviewSession | undefined> {
  try {
    const response = await sendReviewSessionUpdateRequest(flashcardSet.id, sessionId, request)
    Log.log(LogTag.LOGIC, `Review session ${sessionId} updated`)
    return response.data
  } catch (error) {
    Log.error(LogTag.LOGIC, `Failed to update review session ${sessionId}`, error)
    useSpaceToaster().bakeError(
      userApiErrors.REVIEW_SESSION__UPDATING_FAILED,
      errorResponseData(error),
    )
    return undefined
  }
}
