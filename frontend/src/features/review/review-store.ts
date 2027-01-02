import { computed, readonly, Ref, ref } from 'vue'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { defineStore, getActivePinia } from 'pinia'
import {
  createMediaPrefetcher,
  FlashcardMedia,
  FlashcardMediaPrefetcher,
  NO_MEDIA,
} from '@/features/flashcards/flashcard-media-prefetch.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { EmptyReviewQueue, ReviewQueue } from '@/features/review/review-queue.ts'

export type ReviewStore = ReturnType<typeof useReviewStore>

export interface FlashcardPeek {
  flashcard: Flashcard
  media: FlashcardMedia
}

export const useReviewStore = (
  sessionType: ReviewSessionType,
  flashcardSet: Ref<FlashcardSet | undefined>,
) => {
  const storeId = buildStoreId(sessionType)
  return defineStore(storeId, () => {
    // state
    const reviewQueue = ref<ReviewQueue>(new EmptyReviewQueue())
    const flashcardsTotal = ref(0)
    const currFlashcard = ref<Flashcard>()
    const autoPlayVoice = ref(false)
    const autoRepeatVoice = ref(false)
    const frontSideAudio = ref<Blob>()
    const backSideAudio = ref<Blob>()
    const frontSidePicture = ref<Blob>()
    const backSidePicture = ref<Blob>()
    const nextPeek = ref<FlashcardPeek>()
    const prevPeek = ref<FlashcardPeek>()
    const loaded = ref(false)
    let prefetcher: FlashcardMediaPrefetcher | undefined = undefined

    // getters
    const flashcardsRemaining = computed(() => {
      if (currFlashcard.value === undefined) return 0
      return reviewQueue.value.remaining() + 1
    })

    const flashcardsSeen = computed(() =>
      Math.max(0, flashcardsTotal.value - flashcardsRemaining.value),
    )

    const noOneAvailable = computed(() => {
      return currFlashcard.value === undefined
    })

    const noPrevAvailable = computed(() => {
      if (flashcardsTotal.value === 1) {
        return currFlashcard.value !== undefined
      }
      return flashcardsTotal.value === flashcardsRemaining.value
    })

    const noNextAvailable = computed(() => {
      return reviewQueue.value.remaining() === 0
    })

    const progress = computed(() => {
      const completionRate = flashcardsSeen.value / flashcardsTotal.value
      if (completionRate) {
        return Math.max(0, Math.min(1, completionRate))
      } else {
        return 0
      }
    })

    // actions
    function loadState(queue: ReviewQueue) {
      $reset()
      queue.shuffle()
      reviewQueue.value = queue
      flashcardsTotal.value = queue.remaining()
      loaded.value = true
      if (flashcardSet.value) {
        Log.log(LogTag.DEBUG, `FlashcardSet ${flashcardSet.value.id} - creating media prefetcher`)
        prefetcher = createMediaPrefetcher(flashcardSet.value.id)
      } else {
        Log.log(LogTag.DEBUG, `Can't create media prefetcher, unknown FlashcardSet`)
      }
      // starts the first flashcards while the review session is still being created,
      // so even the very first one can be served from work already under way
      slidePrefetchWindow()
    }

    async function fetchMedia() {
      const flashcardId = currFlashcard.value?.id
      if (!prefetcher || !flashcardId) {
        clearMedia()
        return
      }

      const media = await prefetcher.media(flashcardId)
      // the user moved on while this was in flight
      if (currFlashcard.value?.id !== flashcardId) return

      frontSideAudio.value = media.frontAudio
      backSideAudio.value = media.backAudio
      frontSidePicture.value = media.frontPicture
      backSidePicture.value = media.backPicture

      if (media.error !== undefined) {
        useSpaceToaster().bakeError(
          userApiErrors.MEDIA__FETCHING_FAILED,
          errorResponseData(media.error),
        )
      }
    }

    async function refetchMedia() {
      const flashcardId = currFlashcard.value?.id
      if (flashcardId) prefetcher?.forget(flashcardId)
      await fetchMedia()
    }

    function clearMedia() {
      frontSideAudio.value = undefined
      backSideAudio.value = undefined
      frontSidePicture.value = undefined
      backSidePicture.value = undefined
    }

    function slidePrefetchWindow() {
      updatePeek(nextPeek, reviewQueue.value.lookahead(1)[0])
      updatePeek(prevPeek, reviewQueue.value.lookbehind(1)[0])
      if (!prefetcher) return
      prefetcher.slide(
        currFlashcard.value,
        reviewQueue.value.lookahead(prefetcher.lookahead),
        reviewQueue.value.lookbehind(prefetcher.lookbehind),
      )
    }

    // the next or previous flashcard with its media, for the deck to show behind the current one
    function updatePeek(peek: Ref<FlashcardPeek | undefined>, flashcard: Flashcard | undefined) {
      if (flashcard?.id === peek.value?.flashcard.id) return

      peek.value = flashcard ? { flashcard, media: NO_MEDIA } : undefined
      if (!flashcard || !prefetcher) return
      prefetcher.media(flashcard.id).then((media) => {
        if (peek.value?.flashcard.id === flashcard.id) peek.value = { flashcard, media }
      })
    }

    function showFlashcard(flashcard: Flashcard | undefined) {
      clearMedia()
      currFlashcard.value = flashcard
    }

    async function prevFlashcard(
      callback: (success: boolean) => void = () => {},
    ): Promise<boolean> {
      showFlashcard(reviewQueue.value.prev())
      await fetchMedia()
      const result = currFlashcard.value !== undefined
      callback(result)
      slidePrefetchWindow()
      return result
    }

    async function nextFlashcard(
      callback: (success: boolean) => void = () => {},
    ): Promise<boolean> {
      showFlashcard(reviewQueue.value.next())
      await fetchMedia()
      const result = currFlashcard.value !== undefined
      callback(result)
      slidePrefetchWindow()
      return result
    }

    async function removeCurrentFlashcard() {
      if (!currFlashcard.value) return
      reviewQueue.value.removeCurrent()
      flashcardsTotal.value--
      await nextFlashcard()
    }

    function setFlashcardsTotal(total: number) {
      flashcardsTotal.value = total
    }

    function $reset() {
      prefetcher?.dispose()
      prefetcher = undefined
      reviewQueue.value = new EmptyReviewQueue()
      currFlashcard.value = undefined
      flashcardsTotal.value = 0
      autoPlayVoice.value = false
      autoRepeatVoice.value = false
      frontSideAudio.value = undefined
      backSideAudio.value = undefined
      frontSidePicture.value = undefined
      backSidePicture.value = undefined
      nextPeek.value = undefined
      prevPeek.value = undefined
      loaded.value = false
    }

    return {
      reviewStoreLoaded: readonly(loaded),
      reviewQueue,
      flashcardsTotal,
      currFlashcard,
      autoPlayVoice,
      autoRepeatVoice,
      frontSideAudio,
      backSideAudio,
      frontSidePicture,
      backSidePicture,
      nextPeek,
      prevPeek,

      flashcardsRemaining,
      flashcardsSeen,
      noOneAvailable,
      noPrevAvailable,
      noNextAvailable,
      progress,

      loadState,
      $reset,
      fetchMedia,
      refetchMedia,
      prevFlashcard,
      nextFlashcard,
      removeCurrentFlashcard,
      setFlashcardsTotal,
    }
  })()
}

function buildStoreId(sessionType: string) {
  return `review-${sessionType}`
}

export function destroyReviewStore(store: ReviewStore) {
  const storeId = store.$id
  store.$dispose()
  const pinia = getActivePinia()
  if (pinia) {
    delete pinia.state.value[storeId]
  }
}
