import { computed, type MaybeRefOrGetter, ref, toValue } from 'vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import {
  loadReversedReviewsFromCookies,
  saveReversedReviewsToCookies,
} from '@/features/review/cookies.ts'

export const REVERSE_HOLD_TIME = 0.8

const reversedReviews = ref(new Map<number, Set<string>>())

function loadReversedReviews(setId: number): Set<string> {
  return reversedReviews.value.get(setId) ?? new Set(loadReversedReviewsFromCookies(setId))
}

export function useReverseMode(sessionType: MaybeRefOrGetter<ReviewSessionType | undefined>) {
  const flashcardStore = useFlashcardStore()

  const reversed = computed(() => {
    const type = toValue(sessionType)
    const setId = flashcardStore.flashcardSet?.id
    return type !== undefined && setId !== undefined && loadReversedReviews(setId).has(type)
  })

  function toggle() {
    const type = toValue(sessionType)
    const setId = flashcardStore.flashcardSet?.id
    if (type === undefined || setId === undefined) return
    const next = new Set(loadReversedReviews(setId))
    if (!next.delete(type)) next.add(type)
    reversedReviews.value.set(setId, next)
    saveReversedReviewsToCookies(setId, [...next])
  }

  return { reversed, toggle }
}
