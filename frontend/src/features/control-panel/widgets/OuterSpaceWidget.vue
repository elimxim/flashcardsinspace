<template>
  <div
    class="outer-space-widget"
    :class="{ 'outer-space-widget--nebula': reversed && !isDisabled }"
  >
    <Starfield twinkle :star-size="2" :density="100" vertical-drift="2px" />
    <div class="left-spacer"></div>
    <div
      class="outer-space-button-holder"
      :class="{ 'outer-space-button-holder--holding': holding }"
      v-on="longPressListeners"
      @click.capture="onClickCapture"
    >
      <SmartButton
        class="outer-space-button"
        :text="isDisabled ? 'Void' : 'Enter Outer Space'"
        :disabled="isDisabled"
        :on-click="startReview"
        await-tap-animation
        fit-content
        auto-blur
      />
    </div>
    <div class="right-spacer">
      <div class="cp-count-box">
        {{ flashcardCount }}
      </div>
    </div>
    <WidgetReviewBadge :reversed="reversed" :disabled="isDisabled" />
  </div>
</template>

<script setup lang="ts">
import Starfield from '@/shared/ui/cosmos/Starfield.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import WidgetReviewBadge from '@/features/control-panel/widgets/WidgetReviewBadge.vue'
import { computed } from 'vue'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { storeToRefs } from 'pinia'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { routeNames } from '@/router/route-names.ts'
import { useRouter } from 'vue-router'
import { REVERSE_HOLD_TIME, useReverseMode } from '@/features/review/reverse-mode.ts'
import { useLongPress } from '@/shared/ui/long-press.ts'
import { countFlashcards } from '@/features/flashcards/flashcard-due.ts'

const router = useRouter()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()

const { flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const flashcardCount = computed(() => {
  return countFlashcards(flashcards.value, specialStages.OUTER_SPACE, currDay.value)
})
const isDisabled = computed(() => flashcardCount.value === 0)

const { reversed, toggle: toggleReversed } = useReverseMode(ReviewSessionType.OUTER_SPACE)

const {
  holding,
  listeners: longPressListeners,
  consumeClick,
} = useLongPress({
  holdTime: REVERSE_HOLD_TIME,
  canStart: () => !isDisabled.value,
  onLongPress: toggleReversed,
})

const holdAnimationSeconds = `${REVERSE_HOLD_TIME}s`

function onClickCapture(event: MouseEvent) {
  if (consumeClick()) event.stopPropagation()
}

function startReview() {
  router.push({
    name: routeNames.review,
    query: {
      sessionType: ReviewSessionType.OUTER_SPACE,
      reversed: reversed.value ? 'true' : undefined,
    },
  })
}
</script>

<style scoped>
.outer-space-widget {
  position: relative;
  display: flex;
  flex-direction: row;
  align-items: center;
  width: 100%;
  height: 100%;
  border-radius: 6px;
  padding: 10px;
  background: #242124;
  isolation: isolate;
  --cp--badge--color: rgba(250, 249, 246, 0.6);
  --cp--text--color--inactive: rgba(250, 249, 246, 0.25);
}

.outer-space-widget::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  border-radius: inherit;
  background:
    radial-gradient(ellipse 45% 90% at 15% 35%, rgba(138, 63, 226, 0.55) 0%, transparent 70%),
    radial-gradient(ellipse 40% 80% at 80% 25%, rgba(219, 68, 155, 0.45) 0%, transparent 70%),
    radial-gradient(ellipse 50% 70% at 60% 95%, rgba(56, 120, 220, 0.45) 0%, transparent 70%),
    radial-gradient(ellipse 30% 60% at 40% 10%, rgba(255, 150, 200, 0.2) 0%, transparent 70%),
    linear-gradient(135deg, #1a1030 0%, #140c22 50%, #0f1428 100%);
  opacity: 0;
  transition: opacity 0.6s ease-in-out;
}

.outer-space-widget--nebula {
  --cp--badge--color: rgba(236, 180, 255, 0.9);
}

.outer-space-widget--nebula::before {
  opacity: 1;
}

.outer-space-widget--nebula .outer-space-button {
  --smart-button--bg: linear-gradient(
    135deg,
    rgba(110, 60, 190, 0.45) 0%,
    rgba(205, 70, 150, 0.4) 100%
  );
  --smart-button--bg--hover: linear-gradient(
    135deg,
    rgba(130, 75, 215, 0.7) 0%,
    rgba(225, 90, 170, 0.65) 100%
  );
  --smart-button--border-color: rgba(214, 160, 255, 0.55);
  --smart-button--border-color--hover: rgba(232, 190, 255, 0.8);
}

.outer-space-button-holder {
  display: flex;
  -webkit-touch-callout: none;
}

.outer-space-button-holder--holding {
  animation: rumble v-bind(holdAnimationSeconds) linear;
}

.left-spacer {
  flex: 1;
}

.right-spacer {
  flex: 1;
  display: flex;
  justify-content: flex-start;
  padding-left: 10px;
}
</style>
