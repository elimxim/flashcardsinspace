<template>
  <div class="launch-widget">
    <LaunchButton :on-click="startReview" :disabled="isDisabled" />
  </div>
</template>

<script setup lang="ts">
import LaunchButton from '@/features/control-panel/widgets/launch/LaunchButton.vue'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useReverseMode } from '@/features/review/reverse-mode.ts'
import { createReviewQueue } from '@/features/review/review-queue.ts'

const router = useRouter()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()

const { flashcards, isEmpty, isSuspended } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const { reversed } = useReverseMode(ReviewSessionType.LIGHTSPEED)

const noFlashcardsForReview = computed<boolean>(() => {
  const queue = createReviewQueue(flashcards.value, currDay.value)
  return queue.remaining() === 0
})

const isDisabled = computed(() => isEmpty.value || isSuspended.value || noFlashcardsForReview.value)

function startReview() {
  router.push({
    name: routeNames.review,
    query: {
      sessionType: ReviewSessionType.LIGHTSPEED,
      reversed: reversed.value ? 'true' : undefined,
    },
  })
}
</script>

<style scoped>
.launch-widget {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
  height: 100%;
}
</style>
