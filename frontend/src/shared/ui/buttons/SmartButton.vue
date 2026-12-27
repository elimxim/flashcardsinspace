<template>
  <Transition name="smart-button-bubble" :css="bubble">
    <button
      v-if="!bubble || !hidden"
      ref="button"
      class="smart-button smart-button--theme appearance-none touch-callout-none select-none"
      :class="{
        'smart-button--loading': resolvedLoading,
        'smart-button--disabled': disabled,
        'smart-button--rounded': rounded,
        'smart-button--fill-width': fillWidth,
        'smart-button--fill-height': fillHeight,
        'smart-button--fit-content': fitContent,
        'smart-button--tapped': animatingOnTap,
        'smart-button--clicked': clicked,
        'smart-button--holdable': holdTime > 0,
        'smart-button--hold-hinted': holdHinted,
      }"
      :disabled="disabled"
      :hidden="hidden"
      v-bind="$attrs"
      @mousedown="onMouseDown"
      @mouseup="onMouseUp"
      @mouseleave="onMouseLeave"
      @touchstart="onTouchStart"
      @touchmove.passive="onTouchMove"
      @touchend="onTouchEnd"
      @touchcancel="onTouchEnd"
      @click.stop="handleClick"
      @contextmenu.prevent
    >
      <span
        class="smart-button-progress"
        :class="{ 'smart-button-progress--drain': holdFill === 'drain' }"
        :style="{ width: progressPercentage }"
      />
      <span class="smart-button-title">
        <span v-if="resolvedLoading">
          <font-awesome-icon icon="fa-solid fa-spinner" spin-pulse class="smart-button-spinner" />
        </span>
        <template v-else>
          <span class="smart-button-label">
            <slot v-if="hasSlot" />
            <template v-else>{{ text }}</template>
          </span>
          <span v-if="holdHinted" class="smart-button-hold-hint" aria-hidden="true">Hold…</span>
        </template>
      </span>
    </button>
  </Transition>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, useSlots } from 'vue'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'
import { UXConfig } from '@/shared/ui/ux-config.ts'

const props = withDefaults(
  defineProps<{
    text?: string
    disabled?: boolean
    hidden?: boolean
    bubble?: boolean
    clicked?: boolean
    rounded?: boolean
    holdTime?: number
    holdFill?: 'grow' | 'drain'
    autoBlur?: boolean
    fillWidth?: boolean
    fillHeight?: boolean
    fitContent?: boolean
    titleScale?: number
    animateTap?: boolean
    tapDuration?: number
    onClick?: () => void | Promise<void>
  }>(),
  {
    text: '',
    disabled: false,
    hidden: false,
    bubble: false,
    clicked: false,
    rounded: false,
    holdTime: 0,
    holdFill: 'drain',
    autoBlur: false,
    fillWidth: false,
    fillHeight: false,
    fitContent: false,
    titleScale: 1,
    animateTap: true,
    tapDuration: 200,
    onClick: async () => {},
  },
)

const HOLD_HINT_LINGER_MS = 1500

const { resolvedLoading, startLoading, stopLoading } = useDeferredLoading()

const slots = useSlots()
const hasSlot = computed(() => !!slots.default)

let holdTimeout: ReturnType<typeof setTimeout> | null = null
let holdHintTimeout: ReturnType<typeof setTimeout> | undefined
let animationFrame: number | null = null
let pressStartTime: number | null = null
let running = false

const button = ref<HTMLButtonElement>()
const animatingOnTap = ref(false)
const holdHinted = ref(false)
const progress = ref(0)
const progressPercentage = computed(() => `${progress.value * 100}%`)

async function handleClick() {
  if (props.disabled || running) return
  if (props.autoBlur) button.value?.blur()
  if (props.holdTime <= 0) {
    running = true
    if (UXConfig.showAnimationOnTap && props.animateTap) {
      startTapAnimation()
    } else {
      await run()
    }
  }
}

async function run() {
  running = true
  try {
    startLoading()
    await props.onClick()
  } finally {
    await stopLoading()
    running = false
  }
}

function startTapAnimation() {
  animatingOnTap.value = true
  setTimeout(async () => {
    animatingOnTap.value = false
    await run()
  }, props.tapDuration)
}

function onMouseDown(event: Event) {
  startHold(event)
}

function onMouseUp() {
  cancelHold()
}

function onMouseLeave() {
  cancelHold()
}

function onTouchStart(event: Event) {
  startHold(event)
}

// Touch has no "leave" event: the button keeps getting touchmove after the finger
// slides off it, so check the finger's position to cancel the hold
function onTouchMove(event: TouchEvent) {
  const touch = event.targetTouches[0]
  const rect = button.value?.getBoundingClientRect()
  if (!pressStartTime || !touch || !rect) return
  const inside =
    touch.clientX >= rect.left &&
    touch.clientX <= rect.right &&
    touch.clientY >= rect.top &&
    touch.clientY <= rect.bottom
  if (!inside) cancelHold()
}

function onTouchEnd() {
  cancelHold()
}

function startHold(event: Event) {
  if (props.disabled || running || props.holdTime <= 0 || holdTimeout !== null) return
  if (event.cancelable) {
    event.preventDefault()
  }

  showHoldHint()
  pressStartTime = performance.now()
  animationFrame = requestAnimationFrame(updateProgress)

  holdTimeout = setTimeout(async () => {
    hideHoldHint()
    if (pressStartTime) await run()
    cancelHold()
  }, props.holdTime * 1000)
}

function cancelHold() {
  if (!pressStartTime) return

  if (holdTimeout) {
    clearTimeout(holdTimeout)
    holdTimeout = null
  }

  if (animationFrame) {
    cancelAnimationFrame(animationFrame)
    animationFrame = null
  }

  pressStartTime = null

  if (button.value) {
    progress.value = 0
  }

  // Released too early: the hint stays long enough to be read
  if (holdHinted.value) {
    holdHintTimeout = setTimeout(hideHoldHint, HOLD_HINT_LINGER_MS)
  }
}

function showHoldHint() {
  clearTimeout(holdHintTimeout)
  holdHinted.value = true
}

function hideHoldHint() {
  clearTimeout(holdHintTimeout)
  holdHinted.value = false
}

function updateProgress() {
  if (!pressStartTime || !button.value) return

  const elapsedTime = performance.now() - pressStartTime
  progress.value = Math.min(elapsedTime / (props.holdTime * 1000), 1)

  if (progress.value < 1) {
    animationFrame = requestAnimationFrame(updateProgress)
  }
}

defineExpose({
  click: handleClick,
  hold: startHold,
  release: cancelHold,
})

onMounted(() => {
  document.addEventListener('mouseup', handleGlobalMouseUp)
})

onUnmounted(() => {
  cancelHold()
  hideHoldHint()
  document.removeEventListener('mouseup', handleGlobalMouseUp)
})

function handleGlobalMouseUp() {
  if (button.value && document.activeElement === button.value) {
    button.value.blur()
  }
}
</script>

<style scoped>
.smart-button--theme {
  --s-btn--title--font-size: var(--smart-button--title--font-size, 18px);
  --s-btn--title--color: var(--smart-button--title--color, #faf9f6);
  --s-btn--title--color--hover: var(--smart-button--title--color--hover, #faf9f6);
  --s-btn--title--color--disabled: var(--smart-button--title--color--disabled, #a3a3a3);
  --s-btn--title--color--clicked: var(--smart-button--title--color--clicked, #faf9f6);
  --s-btn--title--word-spacing: var(--smart-button--title--word-spacing, 0.05rem);
  --s-btn--title--letter-spacing: var(--smart-button--title--letter-spacing, 0.05rem);
  --s-btn--border-color: var(--smart-button--border-color, transparent);
  --s-btn--border-color--hover: var(
    --smart-button--border-color--hover,
    var(--smart-button--border-color)
  );
  --s-btn--border-radius: var(--smart-button--border-radius, 3px);
  --s-btn--border-width: var(--smart-button--border-width, 1px);
  --s-btn--spinner--color: var(--smart-button--spinner--color, #a3a3a3);
  --s-btn--spinner--size: var(--smart-button--spinner--size, 24px);
  --s-btn--width: var(--smart-button--width, 100px);
  --s-btn--min-width: var(--smart-button--min-width, 0);
  --s-btn--height: var(--smart-button--height, 40px);
  --s-btn--padding: var(--smart-button--padding, 0);
  --s-btn--bubble--gap: var(--smart-button--bubble--gap, 0px);
  --s-btn--bg: var(--smart-button--bg, #323232);
  --s-btn--bg--hover: var(--smart-button--bg--hover, #515151);
  --s-btn--bg--progress: var(--smart-button--bg--progress, #515151);
  --s-btn--bg--disabled: var(--smart-button--bg--disabled, #c8c8c8ff);
  --s-btn--bg--loading: var(--smart-button--bg--loading, #c8c8c8ff);
  --s-btn--bg--clicked: var(--smart-button--bg--clicked, #515151);
  --s-btn--bg--clicked--hover: var(--smart-button--bg--clicked--hover, #515151);
}

.smart-button {
  color: var(--s-btn--title--color);
  padding: var(--s-btn--padding);
  border: none;
  border-radius: var(--s-btn--border-radius);
  background: var(--s-btn--bg);
  outline: var(--s-btn--border-width) solid var(--s-btn--border-color);
  position: relative;
  width: var(--s-btn--width);
  min-width: var(--s-btn--min-width);
  height: var(--s-btn--height);
  cursor: pointer;
  overflow: hidden;
  isolation: isolate;
}

.smart-button-progress {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background-color: var(--s-btn--bg--progress);
  transition: width 0.05s linear;
  z-index: 0;
}

.smart-button-progress--drain {
  left: auto;
  right: 0;
}

.smart-button--holdable:not(.smart-button--disabled):not(.smart-button--loading)::after {
  content: '';
  position: absolute;
  inset: auto 0 0 0;
  height: 3px;
  background-color: var(--s-btn--bg--progress);
  pointer-events: none;
}

.smart-button--hold-hinted .smart-button-label {
  opacity: 0;
}

.smart-button-hold-hint {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
}

.smart-button-title {
  position: relative;
  font-weight: 500;
  display: inline-block;
  font-family: var(--button--font-family);
  font-size: var(--s-btn--title--font-size);
  word-spacing: var(--s-btn--title--word-spacing);
  letter-spacing: var(--s-btn--title--letter-spacing);
  transition: transform 0.1s ease-in-out;
  z-index: 1;
}

.smart-button:not(.smart-button--disabled):active {
  transform: translateY(1px);
}

@media (hover: hover) {
  .smart-button:not(.smart-button--disabled):not(.smart-button--loading):hover,
  .smart-button:not(.smart-button--disabled):not(.smart-button--loading):focus {
    outline: 1px solid var(--s-btn--border-color--hover);
    color: var(--s-btn--title--color--hover);
    background: var(--s-btn--bg--hover);
  }

  .smart-button:not(.smart-button--disabled):not(.smart-button--loading):hover .smart-button-title {
    transform: scale(v-bind(titleScale));
  }
}

.smart-button--tapped:not(.smart-button--disabled):not(.smart-button--loading) {
  outline: 1px solid var(--s-btn--border-color--hover);
  color: var(--s-btn--title--color--hover);
  background: var(--s-btn--bg--hover);
}

.smart-button:has(.smart-button--tapped:not(.smart-button--disabled):not(.smart-button--loading))
  .smart-button-title {
  transform: scale(v-bind(titleScale));
}

.smart-button--clicked:not(.smart-button--disabled):not(.smart-button--loading) {
  color: var(--s-btn--title--color--clicked);
  background: var(--s-btn--bg--clicked);
}

@media (hover: hover) {
  .smart-button--clicked:not(.smart-button--disabled):not(.smart-button--loading):hover,
  .smart-button--clicked:not(.smart-button--disabled):not(.smart-button--loading):focus {
    color: var(--s-btn--title--color--clicked);
    background: var(--s-btn--bg--clicked--hover);
  }
}

.smart-button--clicked.smart-button--tapped:not(.smart-button--disabled):not(
    .smart-button--loading
  ) {
  color: var(--s-btn--title--color--clicked);
  background: var(--s-btn--bg--clicked--hover);
}

.smart-button--disabled:not(.smart-button--loading) {
  color: var(--s-btn--title--color--disabled);
  background: var(--s-btn--bg--disabled);
  cursor: default;
}

.smart-button--loading {
  background: var(--s-btn--bg--loading);
  cursor: default;
}

.smart-button-spinner {
  color: var(--s-btn--spinner--color);
  font-size: var(--s-btn--spinner--size);
}

.smart-button--rounded {
  --smart-button--border-radius: 9999px;
}

@supports (corner-shape: superellipse(1.2)) {
  .smart-button--rounded {
    corner-shape: superellipse(1.2);
  }
}

.smart-button--fill-width {
  --smart-button--width: 100%;
}

.smart-button--fill-height {
  --smart-button--height: 100%;
}

.smart-button--fit-content {
  --smart-button--width: fit-content;
  --smart-button--height: fit-content;
}

.smart-button-bubble-enter-active {
  animation: smart-button-bubble 0.55s both;
}

.smart-button-bubble-leave-active {
  animation: smart-button-bubble 0.3s both reverse;
}

.smart-button-bubble-enter-active .smart-button-title {
  white-space: nowrap;
  animation: smart-button-bubble-title 0.55s both;
}

.smart-button-bubble-leave-active .smart-button-title {
  white-space: nowrap;
  animation: smart-button-bubble-title 0.3s both reverse;
}

@keyframes smart-button-bubble {
  0% {
    width: 0;
    height: 0;
    margin-inline-end: calc(-1 * var(--s-btn--bubble--gap));
    animation-timing-function: cubic-bezier(0.2, 0.8, 0.3, 1);
  }
  15% {
    width: var(--s-btn--height);
    height: var(--s-btn--height);
    margin-inline-end: 0;
    animation-timing-function: cubic-bezier(0.34, 1.56, 0.64, 1);
  }
  100% {
    width: var(--s-btn--width);
    height: var(--s-btn--height);
    margin-inline-end: 0;
  }
}

@keyframes smart-button-bubble-title {
  0%,
  15% {
    transform: scale(0);
  }
  100% {
    transform: scale(1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .smart-button-bubble-enter-active,
  .smart-button-bubble-leave-active,
  .smart-button-bubble-enter-active .smart-button-title,
  .smart-button-bubble-leave-active .smart-button-title {
    animation: none;
  }
}
</style>
