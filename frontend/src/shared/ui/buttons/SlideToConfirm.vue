<template>
  <div
    ref="track"
    class="slide-to-confirm slide-to-confirm--theme"
    :class="{
      'slide-to-confirm--dragging': dragging,
      'slide-to-confirm--disabled': disabled,
      'slide-to-confirm--done': confirming,
    }"
    :style="{ '--slide-progress': progress }"
  >
    <span class="slide-to-confirm-fill" />
    <span class="slide-to-confirm-text select-none">
      <slot>{{ text }}</slot>
    </span>
    <span
      class="slide-to-confirm-thumb touch-none"
      role="slider"
      :tabindex="disabled ? -1 : 0"
      :aria-label="text"
      aria-valuemin="0"
      aria-valuemax="100"
      :aria-valuenow="Math.round(progress * 100)"
      :aria-disabled="disabled"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerCancel"
      @keydown="onKeydown"
    >
      <font-awesome-icon v-if="confirming" icon="fa-solid fa-spinner" spin-pulse />
      <font-awesome-icon v-else :icon="icon" />
    </span>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = withDefaults(
  defineProps<{
    text?: string
    icon?: string
    disabled?: boolean
    onConfirm: () => void | Promise<void>
  }>(),
  {
    text: 'Slide to confirm',
    icon: 'fa-solid fa-chevron-right',
    disabled: false,
  },
)

// a slide released this close to the end still counts
const CONFIRM_AT = 0.92
const KEY_STEP = 0.25

// 0..1, how far the thumb has slid; a parent can follow it with v-model:progress
const progress = defineModel<number>('progress', { default: 0 })

const track = ref<HTMLElement>()
const dragging = ref(false)
const confirming = ref(false)

let dragStartX = 0
let dragStartProgress = 0

function slideRange(thumb: HTMLElement): number {
  return (track.value?.clientWidth ?? 0) - thumb.offsetWidth
}

function locked(): boolean {
  return props.disabled || confirming.value
}

function onPointerDown(event: PointerEvent) {
  if (locked() || event.button !== 0) return
  const thumb = event.currentTarget as HTMLElement
  thumb.setPointerCapture(event.pointerId)
  dragging.value = true
  dragStartX = event.clientX
  dragStartProgress = progress.value
  event.preventDefault()
}

function onPointerMove(event: PointerEvent) {
  if (!dragging.value) return
  const range = slideRange(event.currentTarget as HTMLElement)
  if (range <= 0) return
  const moved = (event.clientX - dragStartX) / range
  progress.value = Math.min(1, Math.max(0, dragStartProgress + moved))
}

async function onPointerUp() {
  if (!dragging.value) return
  dragging.value = false
  await settle()
}

function onPointerCancel() {
  dragging.value = false
  progress.value = 0
}

async function onKeydown(event: KeyboardEvent) {
  if (locked()) return
  if (event.key === 'ArrowRight') {
    // with a v-model the new value can be read only after the parent has rendered
    const next = Math.min(1, progress.value + KEY_STEP)
    progress.value = next
    if (next >= 1) await settle(next)
  } else if (event.key === 'ArrowLeft' || event.key === 'Home') {
    progress.value = event.key === 'Home' ? 0 : Math.max(0, progress.value - KEY_STEP)
  } else {
    return
  }
  event.preventDefault()
  event.stopPropagation()
}

async function settle(slid = progress.value) {
  if (slid < CONFIRM_AT) {
    progress.value = 0
    return
  }
  progress.value = 1
  confirming.value = true
  try {
    await props.onConfirm()
  } finally {
    confirming.value = false
    progress.value = 0
  }
}
</script>

<style scoped>
.slide-to-confirm--theme {
  --s2c--height: var(--slide-to-confirm--height, 48px);
  --s2c--border-radius: var(--slide-to-confirm--border-radius, 999px);
  --s2c--padding: var(--slide-to-confirm--padding, 4px);
  --s2c--bg: var(--slide-to-confirm--bg, #eef1fa);
  --s2c--border-color: var(--slide-to-confirm--border-color, #dde2ef);
  --s2c--fill: var(--slide-to-confirm--fill, linear-gradient(90deg, #9dcee2, #4091c9));
  --s2c--text--color: var(--slide-to-confirm--text--color, #6b6f7b);
  --s2c--text--font-size: var(--slide-to-confirm--text--font-size, 16px);
  --s2c--thumb--bg: var(--slide-to-confirm--thumb--bg, #1368aa);
  --s2c--thumb--bg--hover: var(--slide-to-confirm--thumb--bg--hover, #033270);
  --s2c--thumb--color: var(--slide-to-confirm--thumb--color, #faf9f6);
  --s2c--text--color--disabled: var(--slide-to-confirm--text--color--disabled, #a3a3a3);
  --s2c--thumb--bg--disabled: var(--slide-to-confirm--thumb--bg--disabled, #c8c8c8);
  --s2c--thumb--size: calc(var(--s2c--height) - 2 * var(--s2c--padding));
  --s2c--travel: calc(100% - var(--s2c--thumb--size) - 2 * var(--s2c--padding));
}

.slide-to-confirm {
  position: relative;
  height: var(--s2c--height);
  border-radius: var(--s2c--border-radius);
  background: var(--s2c--bg);
  box-shadow: inset 0 0 0 1px var(--s2c--border-color);
  overflow: hidden;
  isolation: isolate;
}

.slide-to-confirm-fill {
  position: absolute;
  inset: 0 auto 0 0;
  width: calc(var(--s2c--thumb--size) + 2 * var(--s2c--padding) + var(--s2c--travel) * var(--slide-progress));
  border-radius: var(--s2c--border-radius);
  background: var(--s2c--fill);
  z-index: 0;
}

.slide-to-confirm-text {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--button--font-family);
  font-size: var(--s2c--text--font-size);
  font-weight: 500;
  letter-spacing: 0.05rem;
  white-space: nowrap;
  color: var(--s2c--text--color);
  opacity: calc(1 - 1.6 * var(--slide-progress));
  z-index: 1;
}

.slide-to-confirm-thumb {
  position: absolute;
  top: var(--s2c--padding);
  left: calc(var(--s2c--padding) + var(--s2c--travel) * var(--slide-progress));
  width: var(--s2c--thumb--size);
  height: var(--s2c--thumb--size);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--s2c--border-radius);
  background: var(--s2c--thumb--bg);
  color: var(--s2c--thumb--color);
  font-size: calc(var(--s2c--thumb--size) * 0.45);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
  cursor: grab;
  outline: none;
  z-index: 2;
}

/* released short of the end, the slide springs back */
.slide-to-confirm:not(.slide-to-confirm--dragging) .slide-to-confirm-thumb {
  transition:
    left 0.35s cubic-bezier(0.34, 1.56, 0.64, 1),
    background 0.2s ease;
}

.slide-to-confirm:not(.slide-to-confirm--dragging) .slide-to-confirm-fill {
  transition:
    width 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.slide-to-confirm--dragging .slide-to-confirm-thumb {
  cursor: grabbing;
}

.slide-to-confirm-thumb:focus-visible,
.slide-to-confirm--dragging .slide-to-confirm-thumb {
  background: var(--s2c--thumb--bg--hover);
}

@media (hover: hover) {
  .slide-to-confirm:not(.slide-to-confirm--disabled) .slide-to-confirm-thumb:hover {
    background: var(--s2c--thumb--bg--hover);
  }
}

.slide-to-confirm--done .slide-to-confirm-thumb {
  cursor: default;
}

.slide-to-confirm--disabled .slide-to-confirm-fill {
  display: none;
}

.slide-to-confirm--disabled .slide-to-confirm-thumb {
  background: var(--s2c--thumb--bg--disabled);
  cursor: default;
  box-shadow: none;
}

.slide-to-confirm--disabled .slide-to-confirm-text {
  color: var(--s2c--text--color--disabled);
}

@media (prefers-reduced-motion: reduce) {
  .slide-to-confirm:not(.slide-to-confirm--dragging) .slide-to-confirm-thumb,
  .slide-to-confirm:not(.slide-to-confirm--dragging) .slide-to-confirm-fill {
    transition: none;
  }
}
</style>
