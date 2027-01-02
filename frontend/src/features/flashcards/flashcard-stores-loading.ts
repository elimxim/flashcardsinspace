import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import {
  sendChronoBulkUpdateRequest,
  sendChronoSyncRequest,
} from '@/features/flashcards/chrono/chrono-api.ts'
import { sendFlashcardAudioMetadataGetRequest } from '@/features/flashcards/audio/audio-api.ts'
import { sendFlashcardPictureMetadataRequest } from '@/features/flashcards/picture/picture-api.ts'
import {
  sendFlashcardSetExtraRequest,
  sendFlashcardSetGetRequest,
  sendFlashcardSetsGetRequest,
} from '@/features/flashcards/flashcard-set-api.ts'
import { sendFlashcardsGetRequest } from '@/features/flashcards/flashcard-api.ts'
import { sortFlashcardSets } from '@/features/flashcards/flashcard-logic.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { isFlashcardDue } from '@/features/flashcards/flashcard-due.ts'
import { selectedSetIdCookie } from '@/features/flashcards/cookies-ref.ts'

let lastLoading = 0

/** Returns a check for whether another set started loading since then, so this one must not replace it */
function startLoading(): () => boolean {
  const loading = ++lastLoading
  return () => loading !== lastLoading
}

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

  const currSetId = flashcardStore.flashcardSet?.id
  if (flashcardStore.loaded && flashcardSet.id === currSetId && !forced) {
    Log.log(LogTag.STORE, `flashcard store is already loaded`)
    return true
  }

  flashcardStore.$reset()
  chronoStore.$reset()
  audioStore.$reset()
  pictureStore.$reset()

  const isOutdated = startLoading()
  try {
    const flashcards = await sendFlashcardsGetRequest(flashcardSet.id)
    if (isOutdated()) return false
    flashcardStore.loadState(flashcardSet, flashcards)

    const { chronodays, currDay, dayStreak } = (await sendChronoSyncRequest(flashcardSet.id)).data
    if (isOutdated()) return false
    chronoStore.loadState(chronodays, currDay, dayStreak)
    await markCurrDayAsCompleted(flashcardSet.id, currDay)

    const [audioResponse, pictureResponse] = await Promise.all([
      sendFlashcardAudioMetadataGetRequest(flashcardSet.id),
      sendFlashcardPictureMetadataRequest(flashcardSet.id),
    ])
    if (isOutdated()) return false
    audioStore.loadState(audioResponse.data)
    pictureStore.loadState(pictureResponse.data)
    return true
  } catch (error) {
    if (isOutdated()) return false
    Log.error(LogTag.STORE, `Failed to load stores for FlashcardSet.id=${flashcardSet.id}`, error)
    toaster.bakeError(userApiErrors.DATA_LOADING, errorResponseData(error))
    return false
  }
}

export async function loadStoresForNewFlashcardSet(flashcardSet: FlashcardSet): Promise<void> {
  const toaster = useSpaceToaster()
  const flashcardSetStore = useFlashcardSetStore()
  const chronoStore = useChronoStore()

  startLoading()
  const chrono = await sendChronoSyncRequest(flashcardSet.id)
    .then((response) => response.data)
    .catch((error) => {
      Log.error(LogTag.STORE, `Failed to load the day of FlashcardSet.id=${flashcardSet.id}`, error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
    })

  if (flashcardSetStore.loaded) {
    flashcardSetStore.addSet(flashcardSet)
  } else {
    await loadFlashcardSetStore()
  }

  selectedSetIdCookie.value = flashcardSet.id
  useFlashcardStore().loadState(flashcardSet, [])
  useAudioStore().loadState([])
  usePictureStore().loadState([])

  if (chrono) {
    chronoStore.loadState(chrono.chronodays, chrono.currDay, chrono.dayStreak)
  } else {
    chronoStore.$reset()
  }
}

export async function loadStoresForCurrFlashcardSet(forced: boolean = false): Promise<boolean> {
  const flashcardStore = useFlashcardStore()

  const currFlashcardSet = getCurrFlashcardSet()
  Log.log(LogTag.STORE, `Current FlashcardSet.id=${currFlashcardSet?.id}`)
  if (currFlashcardSet) {
    return await loadStoresForFlashcardSet(currFlashcardSet, forced)
  } else {
    flashcardStore.$reset()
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

  const anyDue = flashcardStore.flashcards.some((f) => isFlashcardDue(f, currDay))

  if (currDay.status === chronodayStatuses.NOT_STARTED && !anyDue) {
    try {
      const response = await sendChronoBulkUpdateRequest(
        flashcardSetId,
        chronodayStatuses.COMPLETED,
        [currDay],
      )
      if (flashcardStore.flashcardSet?.id !== flashcardSetId) return
      chronoStore.updateDays(response.data.chronodays)
      chronoStore.updateDayStreak(response.data.dayStreak)
    } catch (error) {
      Log.error(LogTag.STORE, `Failed to mark currDay as COMPLETED`, error)
    }
  }
}
