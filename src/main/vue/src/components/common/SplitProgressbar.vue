<template>
  <div class="split-progressbar split-progressbar--theme">
    <div class="split-progressbar-track">
      <div
        v-for="(layer, index) in layers"
        :key="index"
        :class="['split-progressbar-layer', { 'split-progressbar-layer--fill': layer.fill }]"
        :style="{ background: layer.color, clipPath: layer.clip }"
        :aria-hidden="index > 0 || undefined"
      >
        <span class="split-progressbar-count">{{ left.count }}</span>
        <span class="split-progressbar-count">{{ right.count }}</span>
      </div>
    </div>
    <div class="split-progressbar-labels">
      <span class="split-progressbar-label">{{ left.label }}</span>
      <span class="split-progressbar-label">{{ right.label }}</span>
    </div>
  </div>
</template>

<script lang="ts">
export interface SplitProgressbarSide {
  label: string
  count: number
  color: string
}
</script>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'

const props = withDefaults(
  defineProps<{
    left: SplitProgressbarSide
    right: SplitProgressbarSide
    leftShare?: number
    animationDelay?: number
  }>(),
  {
    leftShare: undefined,
    animationDelay: 200,
  },
)

interface Shares {
  left: number
  right: number
}

function clampShare(share: number): number {
  return Math.min(1, Math.max(0, share))
}

const targetShares = computed<Shares>(() => {
  if (props.leftShare !== undefined) return { left: clampShare(props.leftShare), right: 0 }
  const sum = Math.max(0, props.left.count) + Math.max(0, props.right.count)
  if (sum === 0) return { left: 0, right: 0 }
  return {
    left: Math.max(0, props.left.count) / sum,
    right: Math.max(0, props.right.count) / sum,
  }
})

const grown = ref(false)
let growTimer: ReturnType<typeof setTimeout> | undefined

onMounted(() => {
  growTimer = setTimeout(() => (grown.value = true), props.animationDelay)
})

onUnmounted(() => clearTimeout(growTimer))

const shares = computed<Shares>(() => (grown.value ? targetShares.value : { left: 0, right: 0 }))

const layers = computed(() => {
  const leftOnly = props.leftShare !== undefined
  const track = {
    color: leftOnly ? props.right.color : 'var(--s-progressbar--track--color)',
    clip: 'none',
    fill: false,
  }
  const right = {
    color: props.right.color,
    clip: `inset(0 0 0 ${100 - shares.value.right * 100}%)`,
    fill: true,
  }
  const left = {
    color: props.left.color,
    clip: `inset(0 ${100 - shares.value.left * 100}% 0 0)`,
    fill: true,
  }
  return leftOnly ? [track, left] : [track, right, left]
})
</script>

<style scoped>
.split-progressbar--theme {
  --s-progressbar--track--color: var(--split-progressbar--track--color, rgb(225, 228, 240));
  --s-progressbar--count--color: var(--split-progressbar--count--color, #353535);
  --s-progressbar--count--color--fill: var(--split-progressbar--count--color--fill, #ffffff);
  --s-progressbar--label--color: var(--split-progressbar--label--color, #6a6a6a);
  --s-progressbar--height: var(--split-progressbar--height, 22px);
  --s-progressbar--count--font-size: var(--split-progressbar--count--font-size, 0.8rem);
}

.split-progressbar {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.split-progressbar-track {
  position: relative;
  width: 100%;
  height: var(--s-progressbar--height);
  border-radius: 6px;
  overflow: hidden;
}

.split-progressbar-layer {
  position: absolute;
  inset: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 8px;
  color: var(--s-progressbar--count--color);
  transition: clip-path 1.2s cubic-bezier(0.33, 1, 0.68, 1);
}

.split-progressbar-layer--fill {
  color: var(--s-progressbar--count--color--fill);
}

.split-progressbar-count {
  font-size: var(--s-progressbar--count--font-size);
  font-weight: 600;
  line-height: 1;
}

.split-progressbar-labels {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.split-progressbar-label {
  font-size: 0.75rem;
  font-weight: 600;
  letter-spacing: 0.05rem;
  text-transform: uppercase;
  white-space: nowrap;
  color: var(--s-progressbar--label--color);
}

@media (prefers-reduced-motion: reduce) {
  .split-progressbar-layer {
    transition: none;
  }
}
</style>
