import { readonly, Ref, ref } from 'vue'
import type { Flashcard, FlashcardReview, FlashcardSet } from '@/model/flashcard.ts'
import { sendFlashcardSessionBulkUpdateRequest } from '@/api/api-client.ts'
import type { SessionAttachment } from '@/api/communication.ts'
import { Log, LogTag } from '@/utils/logger.ts'

export interface FlashcardProgressSyncOptions {
  attachSession: (flashcardIds: number[]) => SessionAttachment | undefined
  intervalMs?: number
  maxBatchSize?: number
  onSaved?: (flashcards: Flashcard[]) => void
  onFailed?: (error: unknown, reviews: FlashcardReview[]) => void
}

export interface FlashcardProgressSync {
  readonly pendingCount: Readonly<Ref<number>>
  readonly failedCount: Readonly<Ref<number>>

  enqueue(review: FlashcardReview): void

  flush(): Promise<boolean>
}

export function createFlashcardProgressSync(
  flashcardSet: Ref<FlashcardSet | undefined>,
  options: FlashcardProgressSyncOptions,
): FlashcardProgressSync {
  const {
    intervalMs = 2_000,
    maxBatchSize = 10,
    attachSession,
    onSaved = () => {},
    onFailed = () => {},
  } = options

  const queue = new Map<number, FlashcardReview>()

  let inFlight: FlashcardReview[] = []

  const pendingCount = ref(0)
  const failedCount = ref(0)

  let timer: ReturnType<typeof setTimeout> | undefined

  let sending: Promise<void> | undefined
  let flushing: Promise<boolean> | undefined

  function enqueue(review: FlashcardReview) {
    queue.set(review.flashcardId, review)
    countPending()
    if (queue.size >= maxBatchSize) {
      Log.log(
        LogTag.LOGIC,
        `Progress sync: batch of ${queue.size} is full, sending without waiting`,
      )
      clearTimer()
      void pump()
    } else {
      schedule()
    }
  }

  function flush(): Promise<boolean> {
    if (!flushing) {
      Log.log(
        LogTag.LOGIC,
        `Progress sync: flushing ${queue.size} waiting, ${inFlight.length} in flight`,
      )
      clearTimer()
      flushing = sendAll().finally(() => {
        flushing = undefined
        // an enqueue between the loop's last check and here found the timer blocked
        schedule()
      })
    }
    return flushing
  }

  async function sendAll(): Promise<boolean> {
    while (queue.size > 0 || sending) {
      await sendBatch()
    }
    const allSaved = isAllSaved()
    if (allSaved) {
      Log.log(LogTag.LOGIC, 'Progress sync: flushed, everything is saved')
    } else {
      Log.error(
        LogTag.LOGIC,
        `Progress sync: flushed, ${failedCount.value} flashcards failed to save during the review`,
      )
    }
    return allSaved
  }

  async function pump() {
    while (queue.size > 0 && !flushing) {
      await sendBatch()
      if (queue.size < maxBatchSize) {
        schedule()
        return
      }
    }
  }

  function sendBatch(): Promise<void> {
    if (!sending) {
      sending = send().finally(() => {
        sending = undefined
      })
    }
    return sending
  }

  async function send() {
    if (queue.size === 0) return

    const batch = [...queue.values()].slice(0, maxBatchSize)
    batch.forEach((review) => queue.delete(review.flashcardId))
    inFlight = batch
    countPending()

    const set = flashcardSet.value
    if (!set) {
      fail(batch, new Error('FlashcardSet is undefined'))
      return
    }

    const startedAt = performance.now()
    let saved: Flashcard[]
    try {
      const session = attachSession(batch.map((review) => review.flashcardId))

      if (!session) {
        fail(batch, Error('Review session is undefined'))
        return
      }

      Log.log(
        LogTag.LOGIC,
        `Progress sync: sending ${describe(batch)} with session ${session.sessionId}, ${queue.size} left waiting`,
      )
      const response = await sendFlashcardSessionBulkUpdateRequest(set.id, batch, session)
      saved = response.data.flashcards
    } catch (error) {
      fail(batch, error)
      return
    }
    inFlight = []
    countPending()
    Log.log(
      LogTag.LOGIC,
      `Progress sync: saved ${batch.length} flashcards in ${Math.round(performance.now() - startedAt)}ms`,
    )
    notify(() => onSaved(saved))
  }

  function fail(batch: FlashcardReview[], error: unknown) {
    inFlight = []
    countPending()
    failedCount.value += batch.length
    Log.error(
      LogTag.LOGIC,
      `Progress sync: failed to save ${describe(batch)}, ${failedCount.value} failed so far`,
      error,
    )
    notify(() => onFailed(error, batch))
  }

  function notify(callback: () => void) {
    try {
      callback()
    } catch (error) {
      Log.error(LogTag.LOGIC, 'Progress sync: a callback failed', error)
    }
  }

  function schedule() {
    if (timer || sending || flushing || queue.size === 0) return
    timer = setTimeout(() => {
      timer = undefined
      void pump()
    }, intervalMs)
  }

  function clearTimer() {
    if (timer) clearTimeout(timer)
    timer = undefined
  }

  function countPending() {
    const ids = new Set(queue.keys())
    inFlight.forEach((review) => ids.add(review.flashcardId))
    pendingCount.value = ids.size
  }

  function describe(batch: FlashcardReview[]) {
    return `${batch.length} flashcards [${batch.map((it) => it.flashcardId).join(', ')}]`
  }

  function isAllSaved() {
    return queue.size === 0 && inFlight.length === 0 && failedCount.value === 0
  }

  return {
    pendingCount: readonly(pendingCount),
    failedCount: readonly(failedCount),
    enqueue,
    flush,
  }
}
