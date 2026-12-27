import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { AxiosHeaders, AxiosResponse } from 'axios'
import { ref, Ref } from 'vue'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import {
  FlashcardReview,
  PlainReviewSession,
  QuizMetadata,
  QuizReviewSession,
} from '@/features/review/review-model.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import { flashcardSetStatuses } from '@/features/flashcards/flashcard-logic.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import {
  createReviewSessionAttendant,
  ReviewSessionAttendant,
} from '@/features/review/review-session-attendant.ts'
import {
  sendFlashcardSessionBulkUpdateRequest,
  sendReviewSessionCreateRequest,
  sendReviewSessionGetRequest,
  sendReviewSessionUpdateRequest,
} from '@/features/review/review-api.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

vi.mock(import('@/features/review/review-api.ts'), () => ({
  sendFlashcardSessionBulkUpdateRequest: vi.fn(),
  sendReviewSessionCreateRequest: vi.fn(),
  sendReviewSessionGetRequest: vi.fn(),
  sendReviewSessionUpdateRequest: vi.fn(),
}))

const { router } = vi.hoisted(() => ({
  router: { replace: vi.fn(), currentRoute: { value: { query: {} } } },
}))

vi.mock(import('vue-router'), () => ({ useRouter: () => router }) as never)

const { bakeError } = vi.hoisted(() => ({ bakeError: vi.fn() }))

vi.mock(
  import('@/shared/ui/toasts/toast-store.ts'),
  () =>
    ({
      useSpaceToaster: () => ({ bakeError: bakeError }),
    }) as never,
)

const SET_ID = 40
const CHRONODAY_ID = 42
const SESSION_ID = 1000

const bulkRequest = vi.mocked(sendFlashcardSessionBulkUpdateRequest)
const createRequest = vi.mocked(sendReviewSessionCreateRequest)
const getRequest = vi.mocked(sendReviewSessionGetRequest)
const updateRequest = vi.mocked(sendReviewSessionUpdateRequest)
const routerReplace = vi.mocked(router.replace)

function okResponse<T>(data: T): AxiosResponse<T> {
  return {
    data: data,
    status: 200,
    statusText: 'OK',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
}

function flashcardSet(): FlashcardSet {
  return {
    id: SET_ID,
    name: 'Orbital Mechanics',
    status: flashcardSetStatuses.ACTIVE,
    languageId: 1,
    createdAt: new Date('2026-08-01T00:00:00Z'),
    startedAt: null,
    lastUpdatedAt: null,
  }
}

function chronoday(): Chronoday {
  return {
    id: CHRONODAY_ID,
    chronodate: '2026-08-31',
    seqNumber: 4,
    status: chronodayStatuses.IN_PROGRESS,
    stages: [],
  }
}

function reviewSession(overrides: Partial<QuizReviewSession> = {}): QuizReviewSession {
  return {
    id: SESSION_ID,
    type: ReviewSessionType.QUIZ,
    flashcardIds: [],
    elapsedTime: 0,
    startedAt: new Date('2026-08-31T10:00:00Z'),
    finishedAt: null,
    lastUpdatedAt: null,
    metadata: null,
    ...overrides,
  }
}

function outerSpaceSession(overrides: Partial<PlainReviewSession> = {}): PlainReviewSession {
  return {
    id: SESSION_ID,
    type: ReviewSessionType.OUTER_SPACE,
    flashcardIds: [],
    elapsedTime: 0,
    startedAt: new Date('2026-08-31T10:00:00Z'),
    finishedAt: null,
    lastUpdatedAt: null,
    metadata: null,
    ...overrides,
  }
}

/** Metadata of a quiz with one card answered and one still to go. */
function quizMetadata(overrides: Partial<QuizMetadata> = {}): QuizMetadata {
  return {
    round: 1,
    currRoundFlashcardIds: [1, 2],
    nextRoundFlashcardIds: [],
    overallCorrectCount: 1,
    overallIncorrectCount: 0,
    elapsedTotalTime: 1000,
    ...overrides,
  }
}

/** The update request the attendant sent on its nth flush, counting from 0. */
function flushedRequest(nth: number = 0) {
  return updateRequest.mock.calls[nth][2]
}

describe('review-session-attendant', () => {
  let attendant: ReviewSessionAttendant
  let set: Ref<FlashcardSet | undefined>
  let day: Ref<Chronoday>

  beforeEach(() => {
    vi.clearAllMocks()
    createRequest.mockResolvedValue(okResponse(reviewSession()))
    updateRequest.mockResolvedValue(okResponse(reviewSession()))
    set = ref<FlashcardSet | undefined>(flashcardSet())
    day = ref<Chronoday>(chronoday())
    attendant = createReviewSessionAttendant(ReviewSessionType.QUIZ, set, day)
  })

  afterEach(() => {
    attendant.clear()
    vi.useRealTimers()
  })

  describe('create', () => {
    it('should expose the id of the session it just created', async () => {
      await attendant.create()

      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should create the session for the current type and chronoday', async () => {
      await attendant.create({ metadata: { stages: ['S1'] } })

      expect(createRequest).toHaveBeenCalledWith(SET_ID, {
        type: ReviewSessionType.QUIZ,
        chronodayId: CHRONODAY_ID,
        metadata: { type: ReviewSessionType.QUIZ, stages: ['S1'] },
      })
    })

    it('should put the new session id into the route query', async () => {
      await attendant.create()

      expect(routerReplace).toHaveBeenCalledWith({
        query: { sessionId: SESSION_ID },
      })
    })

    it('should not reach the network when the flashcard set is unknown', async () => {
      set.value = undefined

      await attendant.create()

      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBeUndefined()
    })

    it('should hold no session and strip the route query when creation fails', async () => {
      createRequest.mockRejectedValue(new Error('boom'))

      await attendant.create({ flashcardIdsToTrack: [1, 2] })

      expect(attendant.sessionId.value).toBeUndefined()
      expect(bakeError).toHaveBeenCalledWith(
        userApiErrors.REVIEW_SESSION__CREATION_FAILED,
        undefined,
      )
      expect(routerReplace).toHaveBeenCalledWith({
        query: { sessionId: undefined },
      })

      // and: the ids handed to the failed create are gone with it
      await attendant.flush({ all: true })
      expect(updateRequest).not.toHaveBeenCalled()
    })
  })

  describe('init', () => {
    it('should adopt the session id, elapsed time and reviewed flashcards', async () => {
      attendant.init(reviewSession({ flashcardIds: [11, 22], elapsedTime: 4200 }))

      expect(attendant.sessionId.value).toBe(SESSION_ID)
      expect(attendant.elapsedTime.value).toBe(4200)

      // and: the adopted ids are replayed when the session is finished
      await attendant.flush({ all: true })
      expect(flushedRequest().flashcardIds).toEqual([{ id: 11 }, { id: 22 }])
    })

    it('should start clean for a session nobody has reviewed yet', async () => {
      // every freshly created session comes back with an empty list
      attendant.init(reviewSession({ flashcardIds: [] }))

      attendant.track(5)
      await attendant.flush({ all: true })

      expect(flushedRequest().flashcardIds).toEqual([{ id: 5 }])
    })

    it('should drop the previous session', async () => {
      // a running session with a reviewed flashcard
      await attendant.create()
      attendant.track(1)

      attendant.init(reviewSession({ id: 200, flashcardIds: [9] }))

      expect(attendant.sessionId.value).toBe(200)

      // and: the flush targets the new session, carrying only its own flashcards
      updateRequest.mockResolvedValue(okResponse(reviewSession({ id: 200 })))
      await attendant.flush({ all: true })
      expect(updateRequest).toHaveBeenCalledWith(SET_ID, 200, expect.anything())
      expect(flushedRequest().flashcardIds).toEqual([{ id: 9 }])
    })
  })

  describe('loadOrCreate', () => {
    it('should resume a stored session that still has work left', async () => {
      const stored = reviewSession({
        id: SESSION_ID,
        flashcardIds: [1],
        elapsedTime: 900,
        metadata: quizMetadata(),
      })
      getRequest.mockResolvedValue(okResponse(stored))
      const onboarding = vi.fn()

      await attendant.loadOrCreate({ sessionId: SESSION_ID, onboarding: onboarding })

      expect(getRequest).toHaveBeenCalledWith(SET_ID, SESSION_ID)
      expect(createRequest).not.toHaveBeenCalled()
      expect(onboarding).toHaveBeenCalledWith(stored)
      expect(attendant.sessionId.value).toBe(SESSION_ID)
      expect(attendant.elapsedTime.value).toBe(900)
    })

    it('should not start a new quiz when the stored one cannot be fetched', async () => {
      getRequest.mockRejectedValue(new Error('gone'))

      await attendant.loadOrCreate({ sessionId: SESSION_ID })

      expect(bakeError).toHaveBeenCalledWith(
        userApiErrors.REVIEW_SESSION__FETCHING_FAILED,
        undefined,
      )
      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBeUndefined()
    })

    it('should start a new session when no session id is given', async () => {
      await attendant.loadOrCreate()

      expect(getRequest).not.toHaveBeenCalled()
      expect(createRequest).toHaveBeenCalledOnce()
      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })
  })

  describe('onboarding a quiz', () => {
    async function loadStored(metadata: QuizMetadata | null) {
      getRequest.mockResolvedValue(okResponse(reviewSession({ id: SESSION_ID, metadata: metadata })))
      await attendant.loadOrCreate({ sessionId: SESSION_ID })
    }

    it('should resume a round that still has cards to show', async () => {
      await loadStored(quizMetadata({ currRoundFlashcardIds: [1, 2] }))

      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should resume when only the next round has cards left', async () => {
      await loadStored(
        quizMetadata({
          currRoundFlashcardIds: [],
          nextRoundFlashcardIds: [3],
        }),
      )

      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should resume a quiz whose cards have all been answered correctly', async () => {
      await loadStored(quizMetadata({ overallCorrectCount: 2, overallIncorrectCount: 0 }))

      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should resume a quiz when neither round has cards left', async () => {
      await loadStored(
        quizMetadata({
          currRoundFlashcardIds: [],
          nextRoundFlashcardIds: [],
        }),
      )

      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should resume a quiz that carries no metadata', async () => {
      await loadStored(null)

      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should resume a quiz that is already finished', async () => {
      getRequest.mockResolvedValue(
        okResponse(
          reviewSession({
            id: SESSION_ID,
            metadata: quizMetadata(),
            finishedAt: new Date('2026-08-31T11:00:00Z'),
          }),
        ),
      )

      await attendant.loadOrCreate({ sessionId: SESSION_ID })

      expect(createRequest).not.toHaveBeenCalled()
      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })
  })

  describe('onboarding a plain review', () => {
    let specialAttendant: ReviewSessionAttendant

    beforeEach(() => {
      specialAttendant = createReviewSessionAttendant(ReviewSessionType.OUTER_SPACE, set, day)
      createRequest.mockResolvedValue(
        okResponse(outerSpaceSession()),
      )
    })

    afterEach(() => {
      specialAttendant.clear()
    })

    it('should resume a session that was never finished', async () => {
      getRequest.mockResolvedValue(
        okResponse(
          outerSpaceSession({
            id: SESSION_ID,
            }),
        ),
      )

      await specialAttendant.loadOrCreate({ sessionId: SESSION_ID })

      expect(createRequest).not.toHaveBeenCalled()
      expect(specialAttendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should start over when the stored session cannot be fetched', async () => {
      getRequest.mockRejectedValue(new Error('gone'))

      await specialAttendant.loadOrCreate({ sessionId: SESSION_ID })

      expect(createRequest).toHaveBeenCalledOnce()
      expect(specialAttendant.sessionId.value).toBe(SESSION_ID)
    })

    it('should start over when the stored session is already finished', async () => {
      getRequest.mockResolvedValue(
        okResponse(
          outerSpaceSession({
            id: SESSION_ID,
            finishedAt: new Date('2026-08-31T11:00:00Z'),
          }),
        ),
      )

      await specialAttendant.loadOrCreate({ sessionId: SESSION_ID })

      expect(createRequest).toHaveBeenCalledOnce()
      expect(specialAttendant.sessionId.value).toBe(SESSION_ID)
    })
  })

  describe('flush', () => {
    beforeEach(async () => {
      await attendant.create()
    })

    it('should send only the last tracked flashcard while the review is running', async () => {
      attendant.track(1)
      attendant.track(2)

      await attendant.flush()

      expect(flushedRequest().flashcardIds).toEqual([{ id: 2 }])
      expect(flushedRequest().finished).toBe(false)
    })

    it('should send no flashcards when nothing has been tracked yet', async () => {
      await attendant.flush()

      expect(flushedRequest().flashcardIds).toEqual([])
    })

    it('should send every tracked flashcard when the review is finished', async () => {
      attendant.track(1)
      attendant.track(2)

      await attendant.flush({ all: true })

      expect(flushedRequest().flashcardIds).toEqual([{ id: 1 }, { id: 2 }])
      expect(flushedRequest().finished).toBe(true)
    })

    it('should send the metadata with the type of the session', async () => {
      await attendant.flush({ metadata: { nextRoundFlashcardIds: [3], overallCorrectCount: 2 } })

      expect(flushedRequest().metadata).toEqual({
        type: ReviewSessionType.QUIZ,
        nextRoundFlashcardIds: [3],
        overallCorrectCount: 2,
      })
    })

    it('should keep the session usable when an update fails', async () => {
      updateRequest.mockRejectedValueOnce(new Error('offline'))

      await attendant.flush()

      expect(bakeError).toHaveBeenCalledWith(
        userApiErrors.REVIEW_SESSION__UPDATING_FAILED,
        undefined,
      )

      // and: the session is still there to be finished
      attendant.track(1)
      await attendant.flush({ all: true })
      expect(updateRequest).toHaveBeenLastCalledWith(
        SET_ID,
        SESSION_ID,
        expect.objectContaining({
          finished: true,
          flashcardIds: [{ id: 1 }],
        }),
      )
    })

    it('should do nothing without a session', async () => {
      attendant.clear()

      await attendant.flush({ all: true })

      expect(updateRequest).not.toHaveBeenCalled()
    })
  })

  describe('touch', () => {
    beforeEach(async () => {
      await attendant.create()
    })

    it('should build a request for only the last tracked flashcard while the review is running', () => {
      attendant.track(1)
      attendant.track(2)

      expect(attendant.touch()).toMatchObject({
        flashcardIds: [{ id: 2 }],
        finished: false,
      })
    })

    it('should build a request for every tracked flashcard when the review is finished', () => {
      attendant.track(1)
      attendant.track(2)

      expect(attendant.touch({ all: true })).toMatchObject({
        flashcardIds: [{ id: 1 }, { id: 2 }],
        finished: true,
      })
    })

    it('should send the metadata with the type of the session', () => {
      const request = attendant.touch({
        metadata: { nextRoundFlashcardIds: [3], overallCorrectCount: 2 },
      })

      expect(request?.metadata).toEqual({
        type: ReviewSessionType.QUIZ,
        nextRoundFlashcardIds: [3],
        overallCorrectCount: 2,
      })
    })

    it('should send nothing itself', () => {
      attendant.touch({ all: true })

      expect(updateRequest).not.toHaveBeenCalled()
    })
  })

  describe('attach', () => {
    it('should build a running-session update for the given flashcards', async () => {
      await attendant.create()
      attendant.track(1)

      expect(attendant.attach([2, 3])).toEqual({
        sessionId: SESSION_ID,
        request: { elapsedTime: 0, finished: false, flashcardIds: [{ id: 2 }, { id: 3 }] },
      })
    })

    it('should attach the metadata with the type of the session', async () => {
      await attendant.create()

      expect(attendant.attach([2], { overallCorrectCount: 1 })?.request.metadata).toEqual({
        type: ReviewSessionType.QUIZ,
        overallCorrectCount: 1,
      })
    })

    it('should track nothing itself', async () => {
      await attendant.create()
      attendant.attach([2])

      await attendant.flush({ all: true })

      expect(flushedRequest().flashcardIds).toEqual([])
    })

    it('should attach nothing once the session is finished', async () => {
      await attendant.create()
      await attendant.flush({ all: true })

      expect(attendant.attach([2])).toBeUndefined()
    })

    it('should attach nothing without a session', () => {
      expect(attendant.attach([2])).toBeUndefined()
    })
  })

  describe('update', () => {
    const reviews: FlashcardReview[] = [
      { flashcardId: 2, reviewDate: '2026-08-31', fromStage: 'S1', toStage: 'S1' },
      { flashcardId: 3, reviewDate: '2026-08-31', fromStage: 'S2', toStage: 'S2' },
    ]

    it('should save the reviews with the session and return the saved flashcards', async () => {
      const saved = [{ id: 2 }, { id: 3 }] as Flashcard[]
      bulkRequest.mockResolvedValueOnce(
        okResponse({ flashcards: saved, session: reviewSession({}) }),
      )
      await attendant.create()

      const flashcards = await attendant.update(reviews, { overallCorrectCount: 1 })

      expect(flashcards).toEqual(saved)
      expect(bulkRequest).toHaveBeenCalledWith(SET_ID, reviews, {
        sessionId: SESSION_ID,
        request: {
          elapsedTime: 0,
          finished: false,
          flashcardIds: [{ id: 2 }, { id: 3 }],
          metadata: { type: ReviewSessionType.QUIZ, overallCorrectCount: 1 },
        },
      })
    })

    it('should reject when the request fails', async () => {
      await attendant.create()
      bulkRequest.mockRejectedValueOnce(new Error('offline'))

      await expect(attendant.update(reviews)).rejects.toThrow('offline')
    })

    it('should reject without a session', async () => {
      await expect(attendant.update(reviews)).rejects.toThrow()
      expect(bulkRequest).not.toHaveBeenCalled()
    })
  })

  describe('clear', () => {
    it('should let a later session be finished again', async () => {
      // a session that has been finished
      await attendant.create()
      await attendant.flush({ all: true })

      // the page starts over
      attendant.clear()
      await attendant.create()
      await attendant.flush({ all: true })

      expect(updateRequest).toHaveBeenCalledTimes(2)
    })

    it('should forget the session, its flashcards and its elapsed time', async () => {
      attendant.init(reviewSession({ flashcardIds: [1], elapsedTime: 5000 }))

      attendant.clear()

      expect(attendant.sessionId.value).toBeUndefined()
      expect(attendant.elapsedTime.value).toBe(0)
    })
  })

  describe('elapsed time', () => {
    it('should count the time spent in the session', async () => {
      vi.useFakeTimers()
      await attendant.create()

      vi.advanceTimersByTime(2000)

      expect(attendant.elapsedTime.value).toBeGreaterThanOrEqual(2000)
      await attendant.flush()
      expect(flushedRequest().elapsedTime).toBeGreaterThanOrEqual(2000)
    })

    it('should resume counting from the elapsed time of a loaded session', async () => {
      vi.useFakeTimers()
      attendant.init(
        reviewSession({ flashcardIds: [1], elapsedTime: 30_000, metadata: quizMetadata() }),
      )

      vi.advanceTimersByTime(1000)

      expect(attendant.elapsedTime.value).toBeGreaterThanOrEqual(31_000)
    })

    it('should not start counting a quiz round whose cards have all been answered', () => {
      vi.useFakeTimers()

      attendant.init(
        reviewSession({ flashcardIds: [1, 2], elapsedTime: 5000, metadata: quizMetadata() }),
      )
      vi.advanceTimersByTime(3000)

      expect(attendant.elapsedTime.value).toBe(5000)
    })

    it('should not start counting a quiz that carries no metadata', () => {
      vi.useFakeTimers()

      attendant.init(reviewSession({ elapsedTime: 5000 }))
      vi.advanceTimersByTime(3000)

      expect(attendant.elapsedTime.value).toBe(5000)
    })

    it('should not start counting for a plain review that is already finished', () => {
      vi.useFakeTimers()
      const specialAttendant = createReviewSessionAttendant(ReviewSessionType.OUTER_SPACE, set, day)

      specialAttendant.init(
        outerSpaceSession({
          elapsedTime: 5000,
          finishedAt: new Date('2026-08-31T11:00:00Z'),
        }),
      )
      vi.advanceTimersByTime(3000)

      expect(specialAttendant.elapsedTime.value).toBe(5000)
      specialAttendant.clear()
    })

    it('should stop counting once the session is finished', async () => {
      vi.useFakeTimers()
      await attendant.create()
      vi.advanceTimersByTime(1000)
      await attendant.flush({ all: true })
      const finalTime = attendant.elapsedTime.value

      vi.advanceTimersByTime(5000)

      expect(attendant.elapsedTime.value).toBe(finalTime)
    })
  })

  describe('detached methods', () => {
    it('should keep working when its methods are pulled off the object', async () => {
      // pages are free to destructure the attendant
      const { create, track, flush, clear } = attendant

      await create()
      track(1)
      await flush({ all: true })

      expect(updateRequest).toHaveBeenCalledWith(
        SET_ID,
        SESSION_ID,
        expect.objectContaining({
          finished: true,
          flashcardIds: [{ id: 1 }],
        }),
      )

      // and:
      clear()
      expect(attendant.sessionId.value).toBeUndefined()
    })

    it('should keep working when loadOrCreate is pulled off the object', async () => {
      const { loadOrCreate } = attendant
      getRequest.mockResolvedValue(okResponse(reviewSession({ id: SESSION_ID, metadata: quizMetadata() })))

      await loadOrCreate({ sessionId: SESSION_ID })

      expect(attendant.sessionId.value).toBe(SESSION_ID)
    })
  })
})
