<template>
  <div
    class="scroll-roller scroll-roller--theme select-none"
    role="listbox"
    :aria-label="ariaLabel"
    tabindex="0"
    @keydown="onKeydown"
  >
    <div class="scroll-roller-window" aria-hidden="true" />
    <div
      ref="track"
      class="scroll-roller-track"
      @scroll.passive="onScroll"
      @touchstart.passive="touching = true"
      @touchend.passive="release"
      @touchcancel.passive="release"
    >
      <button
        v-for="(item, index) in items"
        :key="String(item.value)"
        type="button"
        tabindex="-1"
        role="option"
        class="scroll-roller-item"
        :class="{
          'scroll-roller-item--centered': index === centeredIndex,
          'scroll-roller-item--disabled': item.disabled,
        }"
        :aria-selected="item.value === model"
        :aria-disabled="item.disabled"
        @click="scrollToIndex(index, 'smooth')"
      >
        <span class="scroll-roller-label">{{ item.label }}</span>
        <span v-if="item.caption" class="scroll-roller-caption">{{ item.caption }}</span>
      </button>
    </div>
  </div>
</template>

<script lang="ts">
export interface ScrollRollerItem<V extends string | number> {
  value: V
  label: string
  caption?: string
  disabled?: boolean
}
</script>

<script setup lang="ts" generic="T extends string | number">
import { onMounted, onUnmounted, ref, watch } from 'vue'

const model = defineModel<T>({ required: true })

const props = defineProps<{
  items: ScrollRollerItem<T>[]
  ariaLabel?: string
}>()

const SETTLE_MS = 150

const track = ref<HTMLElement>()
const centeredIndex = ref(indexOf(model.value))
const touching = ref(false)
let settleTimer: ReturnType<typeof setTimeout> | undefined

function indexOf(value: T): number {
  return props.items.findIndex((item) => item.value === value)
}

function itemWidth(): number {
  return track.value?.firstElementChild?.getBoundingClientRect().width || 1
}

// the track is padded by half its width, so item i is centered at scrollLeft i × width
function indexAt(): number {
  const index = Math.round((track.value?.scrollLeft ?? 0) / itemWidth())
  return Math.min(Math.max(index, 0), props.items.length - 1)
}

function scrollToIndex(index: number, behavior: ScrollBehavior) {
  track.value?.scrollTo({ left: index * itemWidth(), behavior })
}

function nearestEnabled(index: number): number {
  for (let distance = 0; distance < props.items.length; distance++) {
    for (const candidate of [index - distance, index + distance]) {
      if (props.items[candidate] && !props.items[candidate].disabled) return candidate
    }
  }
  return -1
}

function onScroll() {
  centeredIndex.value = indexAt()
  clearTimeout(settleTimer)
  settleTimer = setTimeout(settle, SETTLE_MS)
}

function release() {
  touching.value = false
  clearTimeout(settleTimer)
  settleTimer = setTimeout(settle, SETTLE_MS)
}

function settle() {
  clearTimeout(settleTimer)
  if (touching.value) return
  const centered = indexAt()
  const index = nearestEnabled(centered)
  if (index === -1) return
  if (index !== centered) {
    scrollToIndex(index, 'smooth')
    return
  }
  const value = props.items[index].value
  if (value !== model.value) model.value = value
}

function step(direction: 1 | -1) {
  for (
    let index = indexOf(model.value) + direction;
    index >= 0 && index < props.items.length;
    index += direction
  ) {
    if (!props.items[index].disabled) {
      model.value = props.items[index].value
      return
    }
  }
}

function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return
  event.preventDefault()
  step(event.key === 'ArrowLeft' ? -1 : 1)
}

// a value set from outside (or by the keyboard) rolls into the middle
watch(model, (value) => {
  const index = indexOf(value)
  if (index === -1) return
  centeredIndex.value = index
  if (index !== indexAt()) scrollToIndex(index, 'smooth')
})

onMounted(() => {
  scrollToIndex(indexOf(model.value), 'instant')
  track.value?.addEventListener('scrollend', settle)
})

onUnmounted(() => {
  clearTimeout(settleTimer)
  track.value?.removeEventListener('scrollend', settle)
})
</script>

<style scoped>
.scroll-roller--theme {
  --scrl-rllr--item-width: var(--scroll-roller--item-width, 52px);
  --scrl-rllr--window-height: var(--scroll-roller--window-height, 38px);
  --scrl-rllr--window-inset: var(--scroll-roller--window-inset, 4px);
  --scrl-rllr--font-size: var(--scroll-roller--font-size, 18px);
  --scrl-rllr--caption-font-size: var(--scroll-roller--caption-font-size, 10px);
  --scrl-rllr--color: var(--scroll-roller--color, #9a9eab);
  --scrl-rllr--color--centered: var(--scroll-roller--color--centered, white);
  --scrl-rllr--window-bg: var(--scroll-roller--window-bg, #494a6c);
  --scrl-rllr--border-color: var(--scroll-roller--border-color, #c5c9d8);
  --scrl-rllr--border-radius: var(--scroll-roller--border-radius, 10px);
  --scrl-rllr--bg: var(--scroll-roller--bg, white);
}

.scroll-roller {
  position: relative;
  width: 100%;
  height: calc(var(--scrl-rllr--window-height) + 2 * var(--scrl-rllr--window-inset) + 2px);
  border: 1px solid var(--scrl-rllr--border-color);
  border-radius: var(--scrl-rllr--border-radius);
  background: var(--scrl-rllr--bg);
  overflow: hidden;
  outline: none;
}

.scroll-roller:focus-visible {
  box-shadow: 0 0 0 2px #8a9cff;
}

/* the slot in the middle that the picked item rolls into */
.scroll-roller-window {
  position: absolute;
  top: var(--scrl-rllr--window-inset);
  height: var(--scrl-rllr--window-height);
  left: 50%;
  width: var(--scrl-rllr--item-width);
  transform: translateX(-50%);
  border-radius: calc(var(--scrl-rllr--border-radius) - 3px);
  background: var(--scrl-rllr--window-bg);
}

.scroll-roller-track {
  position: relative;
  display: flex;
  height: 100%;
  padding-inline: calc(50% - var(--scrl-rllr--item-width) / 2);
  overflow-x: auto;
  scroll-snap-type: x mandatory;
  overscroll-behavior-x: contain;
  scrollbar-width: none;
  /* the items fade out towards the edges */
  mask-image: linear-gradient(to right, transparent, black 25%, black 75%, transparent);
}

.scroll-roller-track::-webkit-scrollbar {
  display: none;
}

.scroll-roller-item {
  flex: 0 0 var(--scrl-rllr--item-width);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--scrl-rllr--color);
  font-size: var(--scrl-rllr--font-size);
  line-height: 1;
  font-variant-numeric: tabular-nums;
  scroll-snap-align: center;
  cursor: pointer;
}

.scroll-roller-item--centered {
  color: var(--scrl-rllr--color--centered);
}

.scroll-roller-item--disabled {
  opacity: 0.35;
}

.scroll-roller-caption {
  font-size: var(--scrl-rllr--caption-font-size);
  letter-spacing: 0.04em;
}
</style>
