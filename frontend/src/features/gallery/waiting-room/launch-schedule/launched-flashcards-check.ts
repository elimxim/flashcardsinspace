import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { sendUserTaskLatestRunGetRequest } from '@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'
import { UserTaskRunStatus, UserTaskType } from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'

const CHECK_MS = 30_000

/**
 * Asks the server every minute, while the tab is in front and focused, for the current set's
 * latest successful launch, and offers a reload once it's newer than the loaded data.
 * The offer waits while a modal is open or a review is running.
 */
export function useLaunchedFlashcardsWatch() {
  const route = useRoute()
  const flashcardStore = useFlashcardStore()
  const toggleStore = useGalleryToggleStore()
  const overlayStore = useOverlayStore()

  let timer: ReturnType<typeof setTimeout> | undefined
  let checking = false

  const launched = ref(false)
  let latestRunId: number | null | undefined

  async function check() {
    const setId = flashcardStore.flashcardSet?.id

    if (checking || setId === undefined) return
    if (!route.meta.requiresAuth || !inUse()) return

    checking = true
    try {
      const run = await sendUserTaskLatestRunGetRequest(
        setId,
        UserTaskType.FLASHCARDS_LAUNCH,
        UserTaskRunStatus.SUCCEEDED,
      )

      if (flashcardStore.flashcardSet?.id !== setId) return
      const runId = run?.id ?? null
      if (latestRunId !== undefined && latestRunId !== runId) launched.value = true
      latestRunId = runId
    } catch (error) {
      Log.error(LogTag.STORE, `Failed to get the latest launch of FlashcardSet.id=${setId}`, error)
    } finally {
      checking = false
    }
  }

  function scheduleNext() {
    clearTimeout(timer)
    timer = setTimeout(async () => {
      await check()
      scheduleNext()
    }, CHECK_MS)
  }

  function onBackInUse() {
    if (!inUse()) return
    void check()
    scheduleNext()
  }

  watch(
    () => flashcardStore.flashcardSet?.id,
    () => {
      launched.value = false
      latestRunId = undefined
    },
  )

  watch(
    [launched, () => route.name, () => overlayStore.isAnyOpen()],
    ([isLaunched, routeName, anyModalOpen]) => {
      if (isLaunched && routeName !== routeNames.review && !anyModalOpen) {
        launched.value = false
        toggleStore.liftoffOpen = true
      }
    },
    // after the modals: when one replaces another, none is open for a moment
    { flush: 'post' },
  )

  onMounted(() => {
    document.addEventListener('visibilitychange', onBackInUse)
    window.addEventListener('focus', onBackInUse)
    scheduleNext()
  })

  onUnmounted(() => {
    document.removeEventListener('visibilitychange', onBackInUse)
    window.removeEventListener('focus', onBackInUse)
    clearTimeout(timer)
  })
}

function inUse(): boolean {
  return document.visibilityState === 'visible' && document.hasFocus()
}
