<template>
  <button
    type="button"
    class="toss-button toss-button--theme"
    :class="{ 'toss-button--spinning': spinning }"
    :aria-label="ariaLabel"
    :aria-pressed="model === faces[1].value"
    :disabled="otherFace.disabled"
    @click="toss"
  >
    <span
      class="toss-button-lift"
      :class="lifts > 0 && `toss-button-lift--${lifts % 2 ? 'odd' : 'even'}`"
    >
      <span
        class="toss-button-coin"
        :style="{ transform: `rotateY(${turns * 180}deg)` }"
        @transitionend.self="spinning = false"
      >
        <span class="toss-button-face">{{ faces[0].label }}</span>
        <span class="toss-button-face toss-button-face--back">{{ faces[1].label }}</span>
      </span>
    </span>
  </button>
</template>

<script lang="ts">
export interface TossButtonFace<V extends string> {
  value: V
  label: string
  disabled?: boolean
}
</script>

<script setup lang="ts" generic="T extends string">
import { computed, ref, watch } from 'vue'

const model = defineModel<T>({ required: true })

const props = defineProps<{
  faces: [TossButtonFace<T>, TossButtonFace<T>]
  ariaLabel?: string
}>()

const turns = ref(faceIndex(model.value))
const spinning = ref(false)
const lifts = ref(0)

const otherFace = computed(() => props.faces[1 - faceIndex(model.value)])

function faceIndex(value: T): number {
  return value === props.faces[1].value ? 1 : 0
}

function toss() {
  if (otherFace.value.disabled) return
  model.value = otherFace.value.value
}

function spin() {
  spinning.value = true
  turns.value += 2
  lifts.value += 1
}

watch(model, (value) => {
  if (turns.value % 2 === faceIndex(value)) return
  turns.value += 1
  lifts.value += 1
})

defineExpose({ spin })
</script>

<style scoped>
.toss-button--theme {
  --tss-btn--font-size: var(--toss-button--font-size, 13px);
  --tss-btn--padding-y: var(--toss-button--padding-y, 7px);
  --tss-btn--padding-x: var(--toss-button--padding-x, 14px);
  --tss-btn--width: var(--toss-button--width, auto);
  --tss-btn--border-radius: var(--toss-button--border-radius, 8px);
  --tss-btn--color: var(--toss-button--color, white);
  --tss-btn--bg: var(--toss-button--bg, #494a6c);
  --tss-btn--bg--hover: var(--toss-button--bg--hover, #262738);
  --tss-btn--toss-ms: var(--toss-button--toss-ms, 550ms);
  --tss-btn--spin-ms: var(--toss-button--spin-ms, 800ms);
  --tss-btn--lift-height: var(--toss-button--lift-height, -14px);
  --tss-btn--lift-scale: var(--toss-button--lift-scale, 1.35);
}

.toss-button {
  display: inline-grid;
  width: var(--tss-btn--width);
  padding: 0;
  border: none;
  background: transparent;
  font-size: var(--tss-btn--font-size);
  line-height: normal;
  cursor: pointer;
  outline: none;
  perspective: 400px;
}

.toss-button-lift {
  --tss-btn--lift-ms: var(--tss-btn--toss-ms);
  position: relative;
  display: grid;
  transform-style: preserve-3d;
}

.toss-button--spinning .toss-button-lift {
  --tss-btn--lift-ms: var(--tss-btn--spin-ms);
}

.toss-button-lift--odd {
  z-index: 1;
  animation: toss-button-lift-odd var(--tss-btn--lift-ms) ease-in-out;
}

.toss-button-lift--even {
  z-index: 1;
  animation: toss-button-lift-even var(--tss-btn--lift-ms) ease-in-out;
}

@keyframes toss-button-lift-odd {
  50% {
    transform: translateY(var(--tss-btn--lift-height)) scale(var(--tss-btn--lift-scale));
  }
}

@keyframes toss-button-lift-even {
  50% {
    transform: translateY(var(--tss-btn--lift-height)) scale(var(--tss-btn--lift-scale));
  }
}

.toss-button-coin {
  display: grid;
  transform-style: preserve-3d;
  transition: transform var(--tss-btn--toss-ms) ease-in-out;
}

.toss-button--spinning .toss-button-coin {
  transition-duration: var(--tss-btn--spin-ms);
}

.toss-button-face {
  grid-area: 1 / 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--tss-btn--padding-y) var(--tss-btn--padding-x);
  border: 1px solid var(--tss-btn--bg);
  border-radius: var(--tss-btn--border-radius);
  color: var(--tss-btn--color);
  background: var(--tss-btn--bg);
  backface-visibility: hidden;
}

.toss-button-face--back {
  transform: rotateY(180deg);
}

.toss-button:disabled {
  cursor: default;
}

.toss-button:focus-visible .toss-button-face {
  box-shadow: inset 0 0 0 2px #8a9cff;
}

@media (hover: hover) {
  .toss-button:not(:disabled):hover .toss-button-face {
    border-color: var(--tss-btn--bg--hover);
    background: var(--tss-btn--bg--hover);
  }
}

@media (prefers-reduced-motion: reduce) {
  .toss-button-coin {
    transition: none;
  }

  .toss-button-lift--odd,
  .toss-button-lift--even {
    animation: none;
  }
}
</style>
