import { toRef, watch } from 'vue'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useLanguageStore } from '@/stores/language-store.ts'
import { useSpaceToaster } from '@/stores/toast-store.ts'
import { Log, LogTag } from '@/utils/logger.ts'
import { sendLanguagesGetRequest } from '@/api/public-api-client.ts'
import { userApiErrors } from '@/api/user-api-error.ts'
import {
  sendChronoBulkUpdateRequest,
  sendChronoSyncRequest,
  sendFlashcardAudioMetadataGetRequest,
  sendFlashcardPictureMetadataRequest,
  sendFlashcardSetExtraRequest,
  sendFlashcardSetGetRequest,
  sendFlashcardSetsGetRequest,
  sendFlashcardsGetRequest,
  sendUserTaskLimitsGetRequest,
  sendUserTasksGetRequest,
  sendUserTaskStateGetRequest,
} from '@/api/api-client.ts'
import { useLaunchScheduleStore } from '@/stores/launch-schedule-store.ts'
import { useLaunchedFlashcardsStore } from '@/stores/launched-flashcards-store.ts'
import { UserTaskType } from '@/model/user-task.ts'
import { sortFlashcardSets } from '@/features/flashcards/flashcard-logic.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { selectedSetIdCookie } from '@/utils/cookies-ref.ts'
import { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import { errorResponseData } from '@/core-logic/media-error.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { createReviewQueue } from '@/features/review/review-queue.ts'

export function getCurrFlashcardSet(): FlashcardSet | undefined {
  const flashcardSetStore = useFlashcardSetStore()
  if (selectedSetIdCookie.value) {
    const flashcardSet = flashcardSetStore.findSet(selectedSetIdCookie.value)
    if (flashcardSet) {
      return flashcardSet
    }
  }
  const firstSet = flashcardSetStore.firstFlashcardSet
  if (firstSet) {
    selectedSetIdCookie.value = firstSet.id
    return firstSet
  }
}

/**
 * Waits for a specific property on a Pinia store to become truthy.
 * @param store The Pinia store instance
 * @param property The boolean property to watch (defaults to 'loaded')
 * @param timeout The timeout in milliseconds (defaults to 10000)
 */
export function waitUntilStoreLoaded<T extends object>(
  store: T,
  property: keyof T = 'loaded' as keyof T,
  timeout: number = 10000,
): Promise<void> {
  const propRef = toRef(store, property)
  if (propRef.value) return Promise.resolve()

  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => {
      unwatch()
      reject(new Error(`Store property ${String(property)} timed out after ${timeout}ms`))
    }, timeout)

    const unwatch = watch(
      propRef,
      (value) => {
        if (value) {
          if (timer) clearTimeout(timer)
          unwatch()
          resolve()
        }
      },
      { immediate: true },
    )
  })
}

export async function loadLanguageStore(): Promise<boolean> {
  const languageStore = useLanguageStore()
  const toaster = useSpaceToaster()

  if (languageStore.loaded) {
    Log.log(LogTag.STORE, 'language store is already loaded')
    return true
  }

  return await sendLanguagesGetRequest()
    .then((response) => {
      languageStore.loadState(response.data)
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, 'Failed to load language store', error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

export async function loadFlashcardSetStore(): Promise<boolean> {
  const flashcardSetStore = useFlashcardSetStore()
  const toaster = useSpaceToaster()

  if (flashcardSetStore.loaded) {
    Log.log(LogTag.STORE, 'flashcard-set store is already loaded')
    return true
  }

  return await sendFlashcardSetsGetRequest()
    .then(async (response) => {
      flashcardSetStore.loadState(sortFlashcardSets(response.data))
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, 'Failed to load flashcard-set store', error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

export async function loadFlashcardSetExtras(): Promise<boolean> {
  const flashcardSetStore = useFlashcardSetStore()
  const toaster = useSpaceToaster()

  return await sendFlashcardSetExtraRequest()
    .then((response) => {
      flashcardSetStore.loadExtras(response.data)
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, 'Failed to load flashcard set extra', error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

export async function loadStoresForFlashcardSet(
  flashcardSet: FlashcardSet,
  forced: boolean = false,
): Promise<boolean> {
  const toaster = useSpaceToaster()
  const flashcardStore = useFlashcardStore()
  const chronoStore = useChronoStore()
  const audioStore = useAudioStore()
  const pictureStore = usePictureStore()
  const launchedFlashcardsStore = useLaunchedFlashcardsStore()
  const launchScheduleStore = useLaunchScheduleStore()

  const currSetId = flashcardStore.flashcardSet?.id
  if (flashcardStore.loaded && flashcardSet.id === currSetId && !forced) {
    Log.log(LogTag.STORE, `flashcard store is already loaded`)
    return true
  }

  flashcardStore.$reset()
  chronoStore.$reset()
  audioStore.$reset()
  pictureStore.$reset()
  launchedFlashcardsStore.$reset()
  launchScheduleStore.$reset()

  launchedFlashcardsStore.loadState(flashcardSet.id)

  return await sendFlashcardsGetRequest(flashcardSet.id)
    .then(async (flashcards) => {
      flashcardStore.loadState(flashcardSet, flashcards)
      return sendChronoSyncRequest(flashcardSet.id)
    })
    .then((response) => {
      chronoStore.loadState(
        response.data.chronodays,
        response.data.currDay,
        response.data.dayStreak,
      )
      markCurrDayAsCompleted(flashcardSet.id, response.data.currDay)
      return Promise.all([
        sendFlashcardAudioMetadataGetRequest(flashcardSet.id),
        sendFlashcardPictureMetadataRequest(flashcardSet.id),
      ])
    })
    .then(([audioResponse, pictureResponse]) => {
      audioStore.loadState(audioResponse.data)
      pictureStore.loadState(pictureResponse.data)
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, `Failed to load stores for FlashcardSet.id=${flashcardSet.id}`, error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

export async function loadStoresForCurrFlashcardSet(forced: boolean = false): Promise<boolean> {
  const flashcardStore = useFlashcardStore()
  const launchedFlashcardsStore = useLaunchedFlashcardsStore()
  const launchScheduleStore = useLaunchScheduleStore()

  const currFlashcardSet = getCurrFlashcardSet()
  Log.log(LogTag.STORE, `Current FlashcardSet.id=${currFlashcardSet?.id}`)
  if (currFlashcardSet) {
    return await loadStoresForFlashcardSet(currFlashcardSet, forced)
  } else {
    flashcardStore.$reset()
    launchedFlashcardsStore.$reset()
    launchScheduleStore.$reset()
    return true
  }
}

export async function loadStoresForFlashcardSetId(
  setId: number,
  forced: boolean = false,
): Promise<boolean> {
  const toaster = useSpaceToaster()
  const flashcardSetStore = useFlashcardSetStore()

  return await sendFlashcardSetGetRequest(setId)
    .then((response) => {
      if (flashcardSetStore.findSet(setId)) flashcardSetStore.updateSet(response.data)
      return loadStoresForFlashcardSet(response.data, forced)
    })
    .catch((error) => {
      Log.error(LogTag.STORE, `Failed to load stores for FlashcardSet.id=${setId}`, error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

export async function loadLaunchScheduleStore(setId: number): Promise<boolean> {
  const toaster = useSpaceToaster()
  const launchScheduleStore = useLaunchScheduleStore()

  launchScheduleStore.startLoading(setId)
  // the set can be switched while the requests are on their way
  const switched = () => launchScheduleStore.setId !== setId

  try {
    const [tasks, limits] = await Promise.all([
      sendUserTasksGetRequest(setId),
      sendUserTaskLimitsGetRequest(),
    ])
    const task = tasks.data.find((it) => it.type === UserTaskType.FLASHCARDS_LAUNCH)
    const state = task ? (await sendUserTaskStateGetRequest(setId, task.id)).data : undefined
    if (switched()) return false
    launchScheduleStore.loadState(setId, task, state, limits.data.FLASHCARDS_LAUNCH)
    return true
  } catch (error) {
    Log.error(
      LogTag.STORE,
      `Failed to load launch-schedule store for FlashcardSet.id=${setId}`,
      error,
    )
    if (switched()) return false
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__LOADING_FAILED, errorResponseData(error))
    return false
  }
}

export async function reloadInitializedFlashcardSet(setId: number): Promise<boolean> {
  const toaster = useSpaceToaster()
  return await Promise.all([sendFlashcardSetGetRequest(setId), sendChronoSyncRequest(setId)])
    .then(([setResponse, chronoResponse]) => {
      useFlashcardSetStore().updateSet(setResponse.data)
      useFlashcardStore().changeSet(setResponse.data)
      useChronoStore().loadState(
        chronoResponse.data.chronodays,
        chronoResponse.data.currDay,
        chronoResponse.data.dayStreak,
      )
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, `Failed to reload initialized FlashcardSet.id=${setId}`, error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}

// If the current day is empty (nothing to review), it's marked as completed.
// To keep the day streak the user needs to log in every day but doesn't need to start the review;
// If there is nothing to review (the review button is simply locked in this case) -
// fewer frictions = happier user.
export async function markCurrDayAsCompleted(
  flashcardSetId: number,
  currDay: Chronoday,
): Promise<void> {
  const flashcardStore = useFlashcardStore()
  const chronoStore = useChronoStore()

  const flashcardsToReview = createReviewQueue(flashcardStore.flashcards, currDay).remaining()

  if (currDay.status === chronodayStatuses.NOT_STARTED && flashcardsToReview === 0) {
    try {
      const response = await sendChronoBulkUpdateRequest(
        flashcardSetId,
        chronodayStatuses.COMPLETED,
        [currDay],
      )
      chronoStore.updateDays(response.data.chronodays)
      chronoStore.updateDayStreak(response.data.dayStreak)
    } catch (error) {
      Log.error(LogTag.STORE, `Failed to mark currDay as COMPLETED`, error)
    }
  }
}
