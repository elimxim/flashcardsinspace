<template>
  <div
    class="launch-button launch-button--theme"
    :class="{ 'launch-button--disabled': disabled, 'launch-button--lifted': lifted }"
    @pointerdown="liftOnTouch"
    @pointercancel="lifted = false"
  >
    <Starfield
      class="launch-button-starfield"
      :star-size="4"
      :density="16"
      vertical-drift="6px"
      twinkle
    />
    <AwesomeButton
      v-bind="$attrs"
      icon="fa-solid fa-rocket"
      :disabled="disabled"
      :tap-animation-duration="600"
      :hold-time="REVERSE_HOLD_TIME"
      :held="reversed"
      :on-hold="toggleReversedAndDropCurtain"
      await-tap-animation
      fill-space
    />
    <WidgetReviewBadge style="z-index: 4" :reversed="reversed" :disabled="disabled" />
    <div class="curtain">
      <div class="curtain-text">
        <template v-if="!disabled"> Start Review </template>
        <template v-else> Nothing to Review </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import Starfield from '@/components/common/Starfield.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import { REVERSE_HOLD_TIME, useReverseMode } from '@/features/review/reverse-mode.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import WidgetReviewBadge from '@/features/control-panel/widgets/WidgetReviewBadge.vue'
import { ref } from 'vue'

const props = withDefaults(
  defineProps<{
    disabled?: boolean
  }>(),
  {
    disabled: false,
  },
)

const { reversed, toggle: toggleReversed } = useReverseMode(ReviewSessionType.LIGHTSPEED)

const lifted = ref(false)

function liftOnTouch(event: PointerEvent) {
  if (event.pointerType !== 'mouse' && !props.disabled) lifted.value = true
}

function toggleReversedAndDropCurtain() {
  toggleReversed()
  lifted.value = false
}
</script>

<style scoped>
.launch-button--theme {
  --awesome-button--icon--size: max(70px, 50cqmin);
  --awesome-button--icon--color: var(--cp--text--color);
  --awesome-button--icon--color--hover: var(--cp--text--color--active);
  --awesome-button--icon--color--disabled: var(--cp--text--color);
  --awesome-button--bg: var(--cp--launch--color);
  --awesome-button--bg--hover: var(--cp--widget--color--active);
  --awesome-button--bg--disabled: var(--cp--launch--color--inactive);
  --awesome-button--bg--held: var(--cp--launch--color--reversed);
  --awesome-button--bg--held--hover: var(--cp--widget--color--reversed--active);
  --awesome-button--border: 1px solid var(--cp--border-color);
  --awesome-button--border-radius: 6px;
}

.launch-button-starfield {
  z-index: 1;
}

.launch-button {
  position: relative;
  container-type: size;
  width: 100%;
  height: 100%;
  overflow: hidden;
  border-radius: 6px;
}

.curtain {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: transparent;
  backdrop-filter: blur(3px);
  border: 1px solid #1a202c;
  border-radius: 6px;
  pointer-events: none;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.6s ease-in-out;
  z-index: 2;
}

.curtain-text {
  font-size: 16px;
  color: #e2e8f0;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
  letter-spacing: 0.05rem;
  text-transform: uppercase;
  text-align: center;
}

@media (hover: hover) {
  .launch-button:hover .curtain {
    transform: translateY(-100%);
  }
}

.launch-button--lifted .curtain {
  transform: translateY(-100%);
}

.launch-button--disabled .curtain {
  border-color: var(--cp--curtain--border-color--inactive);
}

.launch-button--disabled .curtain-text {
  color: var(--cp--curtain--text--color--inactive);
  text-shadow: none;
}

.launch-button--disabled:hover .curtain {
  transform: none;
}
</style>
