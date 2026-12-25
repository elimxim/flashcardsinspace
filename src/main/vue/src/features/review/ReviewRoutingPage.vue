<template>
  <LightspeedReviewPage
    v-if="reviewMode.isLightspeed()"
    :session-id="sessionId"
    :stages="stages"
    :reversed="reversed"
  />
  <SpecialReviewPage
    v-else-if="reviewMode.isSpecial() || reviewMode.isSelected()"
    :session-id="sessionId"
    :review-mode="reviewMode"
    :reversed="reversed"
    :flashcard-ids="flashcardIds"
    :return-to="returnTo"
  />
  <QuizReviewPage
    v-else-if="reviewMode.isQuiz()"
    :session-id="sessionId"
    :stages="stages"
    :reversed="reversed"
    :flashcard-ids="flashcardIds"
    :return-to="returnTo"
  />
</template>

<script setup lang="ts">
import LightspeedReviewPage from '@/features/review/lightspeed/LightspeedReviewPage.vue'
import SpecialReviewPage from '@/features/review/special/SpecialReviewPage.vue'
import QuizReviewPage from '@/features/review/quiz/QuizReviewPage.vue'
import { Stage } from '@/features/flashcards/flashcard-stages.ts'
import { computed } from 'vue'
import { determineReviewMode } from '@/features/review/review-session.ts'

const props = withDefaults(
  defineProps<{
    sessionType?: string
    sessionId?: number
    stages: Stage[]
    reversed?: boolean
    flashcardIds?: number[]
    returnTo?: string
  }>(),
  {
    sessionType: undefined,
    sessionId: undefined,
    reversed: false,
    flashcardIds: () => [],
    returnTo: undefined,
  },
)

const reviewMode = computed(() => determineReviewMode(props.sessionType, props.stages))
</script>

<style scoped></style>
