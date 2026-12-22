import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AxiosError, AxiosHeaders, AxiosResponse } from 'axios'
import { ref, Ref } from 'vue'
import { Flashcard, FlashcardReview, FlashcardSet } from '@/model/flashcard.ts'
import {
  FlashcardSessionBulkUpdateResponse,
  SessionAttachment,
} from '@/api/communication.ts'
import { flashcardSetStatuses } from '@/core-logic/flashcard-logic.ts'
import { ReviewSessionType } from '@/core-logic/review-logic.ts'
import { ReviewSession } from '@/model/review.ts'
import { sendFlashcardSessionBulkUpdateRequest } from '@/api/api-client.ts'
import {
  createFlashcardProgressSync,
  FlashcardProgressSync,
  FlashcardProgressSyncOptions,
} from '@/core-logic/flashcard-progress-sync.ts'

vi.mock('@/api/api-client.ts', () => ({
  sendFlashcardSessionBulkUpdateRequest: vi.fn(),
}))

const SET_ID = 40
const SESSION_ID = 7
const REVIEW_DATE = '2026-11-02'
const INTERVAL_MS = 1_000
const MAX_BATCH_SIZE = 3

const bulkUpdate = vi.mocked(sendFlashcardSessionBulkUpdateRequest)

type BulkUpdateResponse = AxiosResponse<FlashcardSessionBulkUpdateResponse>

function flashcardSet(): FlashcardSet {
  return {
    id: SET_ID,
    name: 'Set',
    status: flashcardSetStatuses.ACTIVE,
    languageId: 1,
    createdAt: new Date(),
  }
}

function flashcard(id: number, stage: string = 'S1'): Flashcard {
  return {
    id: id,
    stage: stage,
    timesReviewed: 1,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: '2026-11-01',
  }
}

function update(id: number, toStage: string = 'S1'): FlashcardReview {
  return { flashcardId: id, reviewDate: REVIEW_DATE, fromStage: 'S1', toStage: toStage }
}

function attachment(flashcardIds: number[]): SessionAttachment {
  return {
    sessionId: SESSION_ID,
    request: { elapsedTime: 42, flashcardIds: flashcardIds.map((id) => ({ id: id })) },
  }
}

function reviewSession(): ReviewSession {
  return {
    id: SESSION_ID,
    type: ReviewSessionType.LIGHTSPEED,
    flashcardIds: [],
    elapsedTime: 42,
    startedAt: new Date(),
  }
}

/** The flashcards as the server returns them after applying the updates */
function applied(updates: FlashcardReview[]): Flashcard[] {
  return updates.map((it) => flashcard(it.flashcardId, it.toStage))
}

function savedResponse(flashcards: Flashcard[]): BulkUpdateResponse {
  return {
    data: { flashcards: flashcards, session: reviewSession() },
    status: 200,
    statusText: 'OK',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
}

function httpError(status?: number): AxiosError {
  const config = { headers: new AxiosHeaders() }
  const response = status
    ? { data: {}, status: status, statusText: '', headers: {}, config: config }
    : undefined
  return new AxiosError('failed', 'ERR', config, undefined, response)
}

function echoBulkUpdate() {
  bulkUpdate.mockImplementation(async (_setId, items) => savedResponse(applied(items)))
}

/** The next request hangs until the returned function is called. */
function holdNextBulkUpdate(): () => void {
  let release: () => void = () => {}
  bulkUpdate.mockImplementationOnce(
    (_setId, items) =>
      new Promise((resolve) => {
        release = () => resolve(savedResponse(applied(items)))
      }),
  )
  return () => release()
}

interface ServerStats {
  requests: number
  inFlight: number
  maxInFlight: number
  /** The latest update of each flashcard, in the order requests arrive. */
  state: Map<number, FlashcardReview>
}

/** A server answering after `latencyMs`, failing the requests `fails` picks (counted from 0). */
function serverWithLatency(
  latencyMs: number,
  fails: (requestNo: number) => boolean = () => false,
): ServerStats {
  const stats: ServerStats = { requests: 0, inFlight: 0, maxInFlight: 0, state: new Map() }
  bulkUpdate.mockImplementation((_setId, items) => {
    const requestNo = stats.requests++
    stats.inFlight++
    stats.maxInFlight = Math.max(stats.maxInFlight, stats.inFlight)
    return new Promise<BulkUpdateResponse>((resolve, reject) => {
      setTimeout(() => {
        stats.inFlight--
        if (fails(requestNo)) {
          reject(httpError())
        } else {
          items.forEach((it) => stats.state.set(it.flashcardId, it))
          resolve(savedResponse(applied(items)))
        }
      }, latencyMs)
    })
  })
  return stats
}

/** Moves fake time on until the promise settles, as a real clock would while awaiting it. */
async function settle<T>(promise: Promise<T>, stepMs: number = 50): Promise<T> {
  let settled = false
  void promise.finally(() => {
    settled = true
  })
  for (let i = 0; i < 10_000 && !settled; i++) {
    await vi.advanceTimersByTimeAsync(stepMs)
  }
  return promise
}

function sentIds(nth: number = 0): number[] {
  return bulkUpdate.mock.calls[nth][1].map((it) => it.flashcardId)
}

function allSentIds(): number[] {
  return bulkUpdate.mock.calls.flatMap((call) => call[1].map((it) => it.flashcardId))
}

function batchSizes(): number[] {
  return bulkUpdate.mock.calls.map((call) => call[1].length)
}

function range(from: number, to: number): number[] {
  return Array.from({ length: to - from + 1 }, (_, i) => from + i)
}

describe('flashcard-progress-sync', () => {
  const onSaved = vi.fn<(flashcards: Flashcard[]) => void>()
  const onFailed = vi.fn<(error: unknown, reviews: FlashcardReview[]) => void>()
  let set: Ref<FlashcardSet | undefined>
  let sync: FlashcardProgressSync

  function createSync(options: Partial<FlashcardProgressSyncOptions> = {}) {
    sync = createFlashcardProgressSync(set, {
      intervalMs: INTERVAL_MS,
      maxBatchSize: MAX_BATCH_SIZE,
      attachSession: attachment,
      onSaved: onSaved,
      onFailed: onFailed,
      ...options,
    })
  }

  function savedIds(): number[] {
    return onSaved.mock.calls.flatMap((call) => call[0].map((it) => it.id))
  }

  function failedIds(): number[] {
    return onFailed.mock.calls.flatMap((call) => call[1].map((it) => it.flashcardId))
  }

  /** The user holds the right arrow: one answer every `everyMs`, each for a new flashcard. */
  async function holdRightArrow(count: number, everyMs: number, firstId: number = 1) {
    for (let id = firstId; id < firstId + count; id++) {
      sync.enqueue(update(id, 'S2'))
      await vi.advanceTimersByTimeAsync(everyMs)
    }
  }

  beforeEach(() => {
    vi.useFakeTimers()
    vi.clearAllMocks()
    echoBulkUpdate()
    set = ref(flashcardSet())
    createSync()
  })

  afterEach(() => {
    vi.clearAllTimers()
    vi.useRealTimers()
  })

  describe('enqueue', () => {
    it('should send nothing before the interval passes', async () => {
      sync.enqueue(update(1))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)

      expect(bulkUpdate).not.toHaveBeenCalled()
      expect(sync.pendingCount.value).toBe(1)
    })

    it('should send the waiting updates together once the interval passes', async () => {
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS / 2)
      sync.enqueue(update(2))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS / 2)

      expect(bulkUpdate).toHaveBeenCalledOnce()
      expect(bulkUpdate).toHaveBeenCalledWith(SET_ID, [update(1), update(2)], attachment([1, 2]))
      expect(onSaved).toHaveBeenCalledWith([flashcard(1), flashcard(2)])
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should count the interval from the first waiting update, later ones not pushing it back', async () => {
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)
      sync.enqueue(update(2))

      await vi.advanceTimersByTimeAsync(1)

      expect(sentIds()).toEqual([1, 2])
    })

    it('should start a new interval for updates coming after a send', async () => {
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(2))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)
      expect(bulkUpdate).toHaveBeenCalledOnce()

      await vi.advanceTimersByTimeAsync(1)
      expect(sentIds(1)).toEqual([2])
    })

    it('should send right away when a batch is full', async () => {
      sync.enqueue(update(1))
      sync.enqueue(update(2))
      sync.enqueue(update(3))

      await vi.advanceTimersByTimeAsync(0)

      expect(sentIds()).toEqual([1, 2, 3])
    })

    it('should not fire the interval after a full batch already went out', async () => {
      sync.enqueue(update(1))
      sync.enqueue(update(2))
      sync.enqueue(update(3))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 5)

      expect(bulkUpdate).toHaveBeenCalledOnce()
    })

    it('should keep only the latest update of a flashcard, in its original place', async () => {
      sync.enqueue(update(1, 'S1'))
      sync.enqueue(update(2))
      sync.enqueue(update(1, 'S2'))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(bulkUpdate).toHaveBeenCalledWith(SET_ID, [update(1, 'S2'), update(2)], attachment([1, 2]))
    })

    it('should not fill a batch by updating the same flashcard again', async () => {
      sync.enqueue(update(1, 'S1'))
      sync.enqueue(update(1, 'S2'))
      sync.enqueue(update(1, 'S3'))

      await vi.advanceTimersByTimeAsync(0)
      expect(bulkUpdate).not.toHaveBeenCalled()
      expect(sync.pendingCount.value).toBe(1)

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      expect(bulkUpdate).toHaveBeenCalledWith(SET_ID, [update(1, 'S3')], attachment([1]))
    })

    it('should send one request at a time', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(1, 'S2'))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 5)
      expect(bulkUpdate).toHaveBeenCalledOnce()
      expect(sync.pendingCount.value).toBe(1)

      release()
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      expect(bulkUpdate).toHaveBeenCalledTimes(2)
      expect(bulkUpdate).toHaveBeenLastCalledWith(SET_ID, [update(1, 'S2')], attachment([1]))
    })

    it('should give updates queued during a request a full interval after its response', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      sync.enqueue(update(2))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 3)

      release()
      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)
      expect(bulkUpdate).toHaveBeenCalledOnce()

      await vi.advanceTimersByTimeAsync(1)
      expect(sentIds(1)).toEqual([2])
    })

    it('should send the next full batch right after the request in flight', async () => {
      const release = holdNextBulkUpdate()
      ;[1, 2, 3].forEach((id) => sync.enqueue(update(id)))
      await vi.advanceTimersByTimeAsync(0)
      ;[4, 5, 6, 7].forEach((id) => sync.enqueue(update(id)))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 3)
      expect(bulkUpdate).toHaveBeenCalledOnce()

      release()
      await vi.advanceTimersByTimeAsync(0)
      expect(sentIds(1)).toEqual([4, 5, 6])

      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)
      expect(bulkUpdate).toHaveBeenCalledTimes(2)
      await vi.advanceTimersByTimeAsync(1)
      expect(sentIds(2)).toEqual([7])
    })

    it('should send every update on its own with a batch of one', async () => {
      createSync({ maxBatchSize: 1 })
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      sync.enqueue(update(2))
      sync.enqueue(update(3))
      await vi.advanceTimersByTimeAsync(0)
      expect(bulkUpdate).toHaveBeenCalledOnce()

      release()
      await vi.advanceTimersByTimeAsync(0)

      expect(batchSizes()).toEqual([1, 1, 1])
      expect(allSentIds()).toEqual([1, 2, 3])
    })
  })

  describe('pendingCount', () => {
    it('should count an update until the server confirms it', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      sync.enqueue(update(2))
      expect(sync.pendingCount.value).toBe(2)

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      expect(sync.pendingCount.value).toBe(2)

      release()
      await vi.advanceTimersByTimeAsync(0)
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should count a flashcard once while it is both in flight and queued again', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(1, 'S2'))
      sync.enqueue(update(2))

      expect(sync.pendingCount.value).toBe(2)
      release()
    })

    it('should stop counting a failed update', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError())
      sync.enqueue(update(1))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(sync.pendingCount.value).toBe(0)
    })
  })

  describe('failures', () => {
    it('should report a failed batch and drop it', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError(500))
      sync.enqueue(update(1))
      sync.enqueue(update(2))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 10)

      expect(bulkUpdate).toHaveBeenCalledOnce()
      expect(onFailed).toHaveBeenCalledWith(expect.any(AxiosError), [update(1), update(2)])
      expect(onSaved).not.toHaveBeenCalled()
      expect(sync.pendingCount.value).toBe(0)
      expect(sync.failedCount.value).toBe(2)
    })

    it('should keep sending later updates after a failure', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError())
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(2))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(sentIds(1)).toEqual([2])
      expect(onSaved).toHaveBeenCalledWith([flashcard(2)])
    })

    it('should add up failed updates across batches', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError()).mockRejectedValueOnce(httpError(400))
      sync.enqueue(update(1))
      sync.enqueue(update(2))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(3))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(sync.failedCount.value).toBe(3)
      expect(failedIds()).toEqual([1, 2, 3])
    })

    it('should fail the batch without a request while the flashcard set is unknown', async () => {
      set.value = undefined
      sync.enqueue(update(1))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(bulkUpdate).not.toHaveBeenCalled()
      expect(onFailed).toHaveBeenCalledWith(expect.any(Error), [update(1)])
    })

    it('should read the flashcard set at send time', async () => {
      set.value = undefined
      sync.enqueue(update(1))
      set.value = { ...flashcardSet(), id: 77 }

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(bulkUpdate).toHaveBeenCalledWith(77, [update(1)], attachment([1]))
    })

    it('should fail the batch when its session update can not be built', async () => {
      createSync({
        attachSession: () => {
          throw new Error('broken session')
        },
      })
      sync.enqueue(update(1))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(bulkUpdate).not.toHaveBeenCalled()
      expect(onFailed).toHaveBeenCalledWith(expect.any(Error), [update(1)])
    })
  })

  describe('callbacks', () => {
    it('should keep going when onSaved throws', async () => {
      onSaved.mockImplementationOnce(() => {
        throw new Error('store not loaded')
      })
      ;[1, 2, 3, 4].forEach((id) => sync.enqueue(update(id)))

      expect(await sync.flush()).toBe(true)
      expect(sentIds(1)).toEqual([4])
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should keep going when onFailed throws', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError())
      onFailed.mockImplementationOnce(() => {
        throw new Error('toaster broken')
      })
      ;[1, 2, 3, 4].forEach((id) => sync.enqueue(update(id)))

      expect(await sync.flush()).toBe(false)
      expect(onSaved).toHaveBeenCalledWith([flashcard(4)])
    })

    it('should hand onSaved the server copies, not the queued ones', async () => {
      bulkUpdate.mockResolvedValueOnce(savedResponse([flashcard(1, 'S7')]))
      sync.enqueue(update(1))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(onSaved).toHaveBeenCalledWith([flashcard(1, 'S7')])
    })
  })

  describe('attachSession', () => {
    it('should name every flashcard of the batch in its session update', async () => {
      sync.enqueue(update(1))
      sync.enqueue(update(2))

      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      expect(bulkUpdate).toHaveBeenCalledWith(SET_ID, [update(1), update(2)], {
        sessionId: SESSION_ID,
        request: { elapsedTime: 42, flashcardIds: [{ id: 1 }, { id: 2 }] },
      })
    })

    it('should be asked once per request, with exactly that request batch', async () => {
      const attachSession = vi.fn(attachment)
      createSync({ attachSession: attachSession })
      ;[1, 2, 3, 4, 5].forEach((id) => sync.enqueue(update(id)))

      await sync.flush()

      expect(attachSession).toHaveBeenCalledTimes(2)
      expect(attachSession).toHaveBeenNthCalledWith(1, [1, 2, 3])
      expect(attachSession).toHaveBeenNthCalledWith(2, [4, 5])
    })

    it('should fail the batch without a request while there is no session', async () => {
      createSync({ attachSession: () => undefined })
      sync.enqueue(update(1))

      expect(await sync.flush()).toBe(false)

      expect(bulkUpdate).not.toHaveBeenCalled()
      expect(onFailed).toHaveBeenCalledWith(expect.any(Error), [update(1)])
    })
  })

  describe('flush', () => {
    it('should send everything at once in full batches', async () => {
      ;[1, 2, 3, 4].forEach((id) => sync.enqueue(update(id)))
      sync.enqueue(update(5))

      expect(await sync.flush()).toBe(true)

      expect(sentIds(0)).toEqual([1, 2, 3])
      expect(sentIds(1)).toEqual([4, 5])
    })

    it('should not let the interval fire an extra request afterwards', async () => {
      sync.enqueue(update(1))

      await sync.flush()
      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 5)

      expect(bulkUpdate).toHaveBeenCalledOnce()
    })

    it('should wait for a send already in flight', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      const flushed = sync.flush()
      release()

      expect(await flushed).toBe(true)
      expect(bulkUpdate).toHaveBeenCalledOnce()
    })

    it('should not resolve before the request in flight is answered', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      const settled = vi.fn()

      void sync.flush().then(settled)
      await vi.advanceTimersByTimeAsync(INTERVAL_MS * 5)
      expect(settled).not.toHaveBeenCalled()

      release()
      await vi.advanceTimersByTimeAsync(0)
      expect(settled).toHaveBeenCalledWith(true)
    })

    it('should report a failed send as unsaved and still send the rest', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError())
      ;[1, 2, 3, 4].forEach((id) => sync.enqueue(update(id)))

      expect(await sync.flush()).toBe(false)

      expect(bulkUpdate).toHaveBeenCalledTimes(2)
      expect(onSaved).toHaveBeenCalledWith([flashcard(4)])
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should keep reporting a failure from earlier in the review', async () => {
      bulkUpdate.mockRejectedValueOnce(httpError())
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)

      sync.enqueue(update(2))

      expect(await sync.flush()).toBe(false)
      expect(onSaved).toHaveBeenCalledWith([flashcard(2)])
    })

    it('should send what was queued during an in-flight send without waiting for the timer', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS)
      sync.enqueue(update(2))

      const flushed = sync.flush()
      release()

      expect(await flushed).toBe(true)
      expect(sentIds(1)).toEqual([2])
    })

    it('should take in updates enqueued while it runs', async () => {
      const release = holdNextBulkUpdate()
      sync.enqueue(update(1))
      const flushed = sync.flush()
      await vi.advanceTimersByTimeAsync(0)

      sync.enqueue(update(2))
      release()

      expect(await flushed).toBe(true)
      expect(allSentIds()).toEqual([1, 2])
    })

    it('should stop a pump between batches and send the rest itself, each update once', async () => {
      const release = holdNextBulkUpdate()
      ;[1, 2, 3, 4, 5, 6, 7].forEach((id) => sync.enqueue(update(id)))
      await vi.advanceTimersByTimeAsync(0)

      const flushed = sync.flush()
      release()

      expect(await flushed).toBe(true)
      expect(allSentIds()).toEqual([1, 2, 3, 4, 5, 6, 7])
    })

    it('should join a flush already running', async () => {
      sync.enqueue(update(1))

      const first = sync.flush()
      const second = sync.flush()

      expect(second).toBe(first)
      expect(await second).toBe(true)
      expect(bulkUpdate).toHaveBeenCalledOnce()
    })

    it('should start a new flush once the previous one is done', async () => {
      sync.enqueue(update(1))
      await sync.flush()

      sync.enqueue(update(2))
      await sync.flush()

      expect(bulkUpdate).toHaveBeenCalledTimes(2)
      expect(sentIds(1)).toEqual([2])
    })

    it('should go back to the interval afterwards', async () => {
      await sync.flush()

      sync.enqueue(update(1))
      await vi.advanceTimersByTimeAsync(INTERVAL_MS - 1)
      expect(bulkUpdate).not.toHaveBeenCalled()

      await vi.advanceTimersByTimeAsync(1)
      expect(sentIds()).toEqual([1])
    })

    it('should resolve true when there is nothing to send', async () => {
      expect(await sync.flush()).toBe(true)
      expect(bulkUpdate).not.toHaveBeenCalled()
    })

    it('should never reject, even when every request fails', async () => {
      bulkUpdate.mockRejectedValue(httpError())
      ;[1, 2, 3, 4, 5, 6, 7].forEach((id) => sync.enqueue(update(id)))

      await expect(sync.flush()).resolves.toBe(false)
      expect(sync.failedCount.value).toBe(7)
    })

    // whichever microtask the enqueue lands in, the update must not be stranded
    it.each(range(0, 12))(
      'should still send an update enqueued %i microtasks after the last response',
      async (hops) => {
        onSaved.mockImplementationOnce(() => {
          let chain = Promise.resolve()
          for (let i = 0; i < hops; i++) chain = chain.then(() => {})
          void chain.then(() => sync.enqueue(update(2)))
        })
        sync.enqueue(update(1))

        await sync.flush()
        await vi.advanceTimersByTimeAsync(INTERVAL_MS)

        expect(allSentIds()).toEqual([1, 2])
        expect(sync.pendingCount.value).toBe(0)
      },
    )
  })

  describe('under load', () => {
    const PROD_INTERVAL_MS = 2_000
    const PROD_BATCH_SIZE = 10

    beforeEach(() => {
      createSync({ intervalMs: PROD_INTERVAL_MS, maxBatchSize: PROD_BATCH_SIZE })
    })

    function expectSentOnceInOrder(count: number) {
      expect(allSentIds()).toEqual(range(1, count))
      expect(Math.max(...batchSizes())).toBeLessThanOrEqual(PROD_BATCH_SIZE)
    }

    it('should batch dozens of fast answers on a quick server', async () => {
      const server = serverWithLatency(300)

      await holdRightArrow(60, 100)
      const flushed = await settle(sync.flush())

      expect(flushed).toBe(true)
      expectSentOnceInOrder(60)
      expect(server.maxInFlight).toBe(1)
      expect(server.requests).toBeGreaterThanOrEqual(6)
      expect(server.requests).toBeLessThanOrEqual(8)
      expect(sync.pendingCount.value).toBe(0)
      expect(savedIds()).toEqual(range(1, 60))
    })

    it('should never let answers pile up past a batch while the server keeps up', async () => {
      serverWithLatency(300)
      let maxPending = 0

      for (let id = 1; id <= 60; id++) {
        sync.enqueue(update(id))
        maxPending = Math.max(maxPending, sync.pendingCount.value)
        await vi.advanceTimersByTimeAsync(100)
      }

      expect(maxPending).toBeLessThanOrEqual(PROD_BATCH_SIZE + 3)
    })

    it('should keep one request in flight on a server slower than the interval', async () => {
      const server = serverWithLatency(3_000)

      await holdRightArrow(40, 100)
      expect(sync.pendingCount.value).toBeGreaterThan(PROD_BATCH_SIZE)
      const flushed = await settle(sync.flush())

      expect(flushed).toBe(true)
      expectSentOnceInOrder(40)
      expect(server.maxInFlight).toBe(1)
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should account for every answer on a flaky server', async () => {
      const server = serverWithLatency(400, (requestNo) => requestNo % 2 === 1)

      await holdRightArrow(50, 80)
      const flushed = await settle(sync.flush())

      expect(flushed).toBe(false)
      expectSentOnceInOrder(50)
      expect(server.maxInFlight).toBe(1)
      expect([...savedIds(), ...failedIds()].sort((a, b) => a - b)).toEqual(range(1, 50))
      expect(savedIds().filter((id) => failedIds().includes(id))).toEqual([])
      expect(sync.failedCount.value).toBe(failedIds().length)
      expect(sync.pendingCount.value).toBe(0)
    })

    it('should send everything when the user leaves mid-burst', async () => {
      const server = serverWithLatency(500)

      await holdRightArrow(25, 100)
      const flushed = await settle(sync.flush())
      const requestsAtFlush = server.requests
      await vi.advanceTimersByTimeAsync(PROD_INTERVAL_MS * 5)

      expect(flushed).toBe(true)
      expectSentOnceInOrder(25)
      expect(server.requests).toBe(requestsAtFlush)
    })

    it('should keep up when the tab hides mid-burst and the user comes back answering', async () => {
      const server = serverWithLatency(800)

      await holdRightArrow(15, 100)
      const flushed = sync.flush()
      await holdRightArrow(15, 100, 16)

      expect(await settle(flushed)).toBe(true)
      await holdRightArrow(10, 100, 31)
      expect(await settle(sync.flush())).toBe(true)
      expectSentOnceInOrder(40)
      expect(server.maxInFlight).toBe(1)
    })

    it('should leave the server with the latest answer of each flashcard', async () => {
      const server = serverWithLatency(700)
      const latest = new Map<number, FlashcardReview>()

      for (let version = 1; version <= 40; version++) {
        const id = (version % 5) + 1
        const answer = update(id, `S${(version % 7) + 1}`)
        latest.set(id, answer)
        sync.enqueue(answer)
        await vi.advanceTimersByTimeAsync(50)
      }
      expect(await settle(sync.flush())).toBe(true)

      expect(server.state).toEqual(latest)
      expect(server.maxInFlight).toBe(1)
      bulkUpdate.mock.calls.forEach((call) => {
        const ids = call[1].map((it) => it.flashcardId)
        expect(new Set(ids).size).toBe(ids.length)
      })
    })
  })
})
