import { readonly, Ref, ref } from 'vue'
import { Log, LogTag } from '@/shared/logger/logger.ts'

export interface ProgressSyncOptions<T> {
  send: (batch: T[]) => Promise<void>
  onFailed?: (error: unknown, batch: T[]) => void
  intervalMs?: number
  maxBatchSize?: number
}

export interface ProgressSync<T> {
  readonly pendingCount: Readonly<Ref<number>>
  readonly failedCount: Readonly<Ref<number>>

  enqueue(item: T): void

  drop(flashcardId: number): void

  flush(): Promise<boolean>
}

export function createProgressSync<T extends { flashcardId: number }>(
  options: ProgressSyncOptions<T>,
): ProgressSync<T> {
  const { send, onFailed = () => {}, intervalMs = 2_000, maxBatchSize = 10 } = options

  const queue = new Map<number, T>()

  let inFlight: T[] = []

  const pendingCount = ref(0)
  const failedCount = ref(0)

  let timer: ReturnType<typeof setTimeout> | undefined

  let sending: Promise<void> | undefined
  let flushing: Promise<boolean> | undefined

  function enqueue(item: T) {
    queue.set(item.flashcardId, item)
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

  function drop(flashcardId: number) {
    queue.delete(flashcardId)
    countPending()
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
      sending = sendNext().finally(() => {
        sending = undefined
      })
    }
    return sending
  }

  async function sendNext() {
    if (queue.size === 0) return

    const batch = [...queue.values()].slice(0, maxBatchSize)
    batch.forEach((it) => queue.delete(it.flashcardId))
    inFlight = batch
    countPending()
    Log.log(
      LogTag.LOGIC,
      `Progress sync: sending ${describe(batch)}, ${queue.size} left waiting`,
    )

    const startedAt = performance.now()
    try {
      await send(batch)
      Log.log(
        LogTag.LOGIC,
        `Progress sync: saved ${batch.length} flashcards in ${Math.round(performance.now() - startedAt)}ms`,
      )
    } catch (error) {
      failedCount.value += batch.length
      Log.error(
        LogTag.LOGIC,
        `Progress sync: failed to save ${describe(batch)}, ${failedCount.value} failed so far`,
        error,
      )
      reportFailure(error, batch)
    } finally {
      inFlight = []
      countPending()
    }
  }

  function reportFailure(error: unknown, batch: T[]) {
    try {
      onFailed(error, batch)
    } catch (callbackError) {
      Log.error(LogTag.LOGIC, 'Progress sync: a callback failed', callbackError)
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
    inFlight.forEach((it) => ids.add(it.flashcardId))
    pendingCount.value = ids.size
  }

  function describe(batch: T[]) {
    return `${batch.length} flashcards [${batch.map((it) => it.flashcardId).join(', ')}]`
  }

  function isAllSaved() {
    return queue.size === 0 && inFlight.length === 0 && failedCount.value === 0
  }

  return {
    pendingCount: readonly(pendingCount),
    failedCount: readonly(failedCount),
    enqueue,
    drop,
    flush,
  }
}
