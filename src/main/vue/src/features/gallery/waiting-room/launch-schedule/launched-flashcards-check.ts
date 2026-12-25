import { onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { routeNames } from '@/router'
import { sendUserTaskLatestRunGetRequest } from '@/api/api-client.ts'
import { UserTaskRunStatus, UserTaskType } from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useLaunchedFlashcardsStore } from '@/features/gallery/waiting-room/launch-schedule/launched-flashcards-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { Log, LogTag } from '@/shared/log/logger.ts'

const CHECK_MS = 30_000

/**
 * Asks the server every minute, while the tab is in front and focused, for the current set's
 * latest successful launch, and offers a reload once it's newer than the loaded data.
 * The offer waits while a modal is open or a review is running.
 */
export function useLaunchedFlashcardsWatch() {
  const route = useRoute()
  const launchedStore = useLaunchedFlashcardsStore()
  const flashcardStore = useFlashcardStore()
  const toggleStore = useToggleStore()

  let timer: ReturnType<typeof setTimeout> | undefined
  let checking = false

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

      launchedStore.consume(setId, run?.id ?? null, run?.result?.flashcardIds.length ?? 0)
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
    [() => launchedStore.launched, () => route.name, () => toggleStore.isAnyModalOpen()],
    ([launched, routeName, anyModalOpen]) => {
      if (launched && routeName !== routeNames.review && !anyModalOpen) {
        toggleStore.liftoffOpen = true
      }
    },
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
