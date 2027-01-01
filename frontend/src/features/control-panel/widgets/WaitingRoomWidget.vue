<template>
  <div class="waiting-room-widget" role="group" aria-label="Waiting Room">
    <AwesomeButton
      class="cp-widget"
      :icon="ICON"
      :disabled="flashcardsCount === 0"
      :on-click="openWaitingRoom"
      await-tap-animation
      fill-space
    >
      <template #below>
        <div class="cp-text">Waiting <br />Room</div>
      </template>
    </AwesomeButton>
    <WidgetCountBadge :count="flashcardsCount" :disabled="flashcardsCount === 0" />
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import WidgetCountBadge from '@/features/control-panel/widgets/WidgetCountBadge.vue'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { computed } from 'vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { reviewIcons, ReviewSessionType } from '@/features/review/review-session.ts'
import { storeToRefs } from 'pinia'
import { routeNames } from '@/router/route-names.ts'
import { useRouter } from 'vue-router'
import { countFlashcards } from '@/features/flashcards/flashcard-due.ts'

const ICON = reviewIcons.get(ReviewSessionType.WAITING_ROOM)!

const router = useRouter()

const { flashcards } = storeToRefs(useFlashcardStore())
const { currDay } = storeToRefs(useChronoStore())

const flashcardsCount = computed(() =>
  countFlashcards(flashcards.value, specialStages.WAITING_ROOM, currDay.value),
)

async function openWaitingRoom() {
  if (flashcardsCount.value === 0) return
  await router.push({ name: routeNames.waitingRoom })
}
</script>

<style scoped>
.waiting-room-widget {
  position: relative;
  width: 100%;
  height: 100%;
}
</style>
