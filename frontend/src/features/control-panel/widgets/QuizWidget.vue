<template>
  <div class="quiz-widget">
    <AwesomeButton
      :icon="reviewIcons.get(ReviewSessionType.QUIZ)!!"
      class="cp-widget"
      :disabled="!flashcardSet"
      :on-click="toggleStore.toggleQuiz"
      :hold-time="REVERSE_HOLD_TIME"
      :held="reversed"
      :on-hold="toggleReversed"
      await-tap-animation
      fill-space
    >
      <template #below>
        <div class="cp-text quiz-text">Start Quiz</div>
      </template>
    </AwesomeButton>
    <WidgetReviewBadge :reversed="reversed" :disabled="!flashcardSet" />
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import WidgetReviewBadge from '@/features/control-panel/widgets/WidgetReviewBadge.vue'
import { useReviewToggleStore } from '@/features/review/review-toggle-store.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { storeToRefs } from 'pinia'
import { reviewIcons, ReviewSessionType } from '@/features/review/review-session.ts'
import { REVERSE_HOLD_TIME, useReverseMode } from '@/features/review/reverse-mode.ts'

const toggleStore = useReviewToggleStore()
const flashcardStore = useFlashcardStore()

const { flashcardSet } = storeToRefs(flashcardStore)
const { reversed, toggle: toggleReversed } = useReverseMode(ReviewSessionType.QUIZ)
</script>

<style scoped>
.quiz-widget {
  position: relative;
  width: 100%;
  height: 100%;
}

.quiz-text {
  margin-top: 8px;
}
</style>
