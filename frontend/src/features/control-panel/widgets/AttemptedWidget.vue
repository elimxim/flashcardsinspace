<template>
  <div class="attempted-widget">
    <AwesomeButton
      class="cp-widget cp-widget--special-stage"
      :icon="ICON"
      :on-click="startReview"
      :disabled="flashcardsCount === 0"
      :hold-time="REVERSE_HOLD_TIME"
      :held="reversed"
      :on-hold="toggleReversed"
      await-tap-animation
      fill-space
    >
      <template #below>
        <div class="cp-text" style="margin-top: 10px">
          {{ specialStages.ATTEMPTED.displayName }}
        </div>
      </template>
    </AwesomeButton>
    <WidgetCountBadge :count="flashcardsCount" :disabled="flashcardsCount === 0" />
    <WidgetReviewBadge :reversed="reversed" :disabled="flashcardsCount === 0" />
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import WidgetCountBadge from '@/features/control-panel/widgets/WidgetCountBadge.vue'
import WidgetReviewBadge from '@/features/control-panel/widgets/WidgetReviewBadge.vue'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { computed } from 'vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { reviewIcons, ReviewSessionType } from '@/features/review/review-session.ts'
import { storeToRefs } from 'pinia'
import { routeNames } from '@/router/route-names.ts'
import { useRouter } from 'vue-router'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { REVERSE_HOLD_TIME, useReverseMode } from '@/features/review/reverse-mode.ts'
import { countFlashcards } from '@/features/flashcards/flashcard-due.ts'

const ICON = reviewIcons.get(ReviewSessionType.ATTEMPTED)!

const router = useRouter()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()

const sessionType = ReviewSessionType.ATTEMPTED
const { reversed, toggle: toggleReversed } = useReverseMode(sessionType)

const { flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const flashcardsCount = computed(() =>
  countFlashcards(flashcards.value, specialStages.ATTEMPTED, currDay.value),
)

function startReview() {
  if (flashcardsCount.value === 0) return
  router.push({
    name: routeNames.review,
    query: { sessionType, reversed: reversed.value ? 'true' : undefined },
  })
}
</script>

<style scoped>
.attempted-widget {
  position: relative;
  width: 100%;
  height: 100%;
}
</style>
