<template>
  <span
    ref="root"
    class="swipe-split-button swipe-split-button--theme"
    :class="{ 'swipe-split-button--fill-width': fillWidth }"
    role="group"
    @pointerdown="startSwipe"
  >
    <button
      v-for="part in parts"
      :key="part.value"
      type="button"
      class="swipe-split-button-part"
      :class="{ 'swipe-split-button-part--selected': selected.includes(part.value) }"
      :aria-pressed="selected.includes(part.value)"
      :disabled="part.disabled"
      @click="onClick($event, part.value)"
    >
      {{ part.label }}
    </button>
  </span>
</template>

<script setup lang="ts" generic="T extends string">
import type { SplitButtonPart } from '@/shared/ui/buttons/SplitButton.vue'
import { onUnmounted, ref } from 'vue'

const props = withDefaults(
  defineProps<{
    parts: SplitButtonPart<T>[]
    selected: T[]
    fillWidth?: boolean
  }>(),
  {
    fillWidth: false,
  },
)

const emit = defineEmits<{
  change: [values: T[]]
}>()

const root = ref<HTMLElement>()

// a swipe keeps its own copy of the selection and emits all of it on each move:
// the `selected` prop updates only when Vue re-renders, so a second move before
// that would start from the old selection and undo the first move's change
let swipe: { pointerId: number; on: boolean; lastIndex: number; values: Set<T> } | null = null

function isDisabled(value: T): boolean {
  return props.parts.find((part) => part.value === value)?.disabled === true
}

function setPart(values: Set<T>, value: T, on: boolean) {
  if (isDisabled(value)) return
  if (on) values.add(value)
  else values.delete(value)
}

function emitChange(values: Set<T>) {
  const next = props.parts.map((part) => part.value).filter((value) => values.has(value))
  if (next.join() !== props.selected.join()) emit('change', next)
}

/** Pointer presses are handled by the swipe; a click with no pointer (detail 0) is Enter or Space */
function onClick(event: MouseEvent, value: T) {
  if (event.detail !== 0) return
  const values = new Set(props.selected)
  setPart(values, value, !values.has(value))
  emitChange(values)
}

/** The part under [clientX]; past either end, the part at that end, so a drifting finger counts */
function partIndexAt(clientX: number): number {
  const parts = Array.from(root.value?.children ?? [])
  const index = parts.findIndex((part) => clientX < part.getBoundingClientRect().right)
  return index === -1 ? parts.length - 1 : index
}

function startSwipe(event: PointerEvent) {
  if (event.button !== 0) return
  const index = partIndexAt(event.clientX)
  const value = props.parts[index]?.value
  if (value === undefined || isDisabled(value)) return
  event.preventDefault()
  const values = new Set(props.selected)
  swipe = { pointerId: event.pointerId, on: !values.has(value), lastIndex: index, values }
  setPart(values, value, swipe.on)
  emitChange(values)
  // followed on the whole window, so the swipe goes on wherever the pointer is while held
  // and ends on a release anywhere; no pointer capture, which would move the hover away
  window.addEventListener('pointermove', moveSwipe)
  window.addEventListener('pointerup', endSwipe)
  window.addEventListener('pointercancel', endSwipe)
}

function moveSwipe(event: PointerEvent) {
  if (!swipe || event.pointerId !== swipe.pointerId) return
  const index = partIndexAt(event.clientX)
  if (index === swipe.lastIndex) return
  // a fast swipe can skip a part between two moves
  const step = index > swipe.lastIndex ? 1 : -1
  for (let i = swipe.lastIndex + step; i !== index + step; i += step) {
    const value = props.parts[i]?.value
    if (value !== undefined) setPart(swipe.values, value, swipe.on)
  }
  swipe.lastIndex = index
  emitChange(swipe.values)
}

function endSwipe(event?: PointerEvent) {
  if (event && event.pointerId !== swipe?.pointerId) return
  swipe = null
  window.removeEventListener('pointermove', moveSwipe)
  window.removeEventListener('pointerup', endSwipe)
  window.removeEventListener('pointercancel', endSwipe)
}

onUnmounted(() => endSwipe())
</script>

<style scoped>
.swipe-split-button--theme {
  --swp-splt-btn--part-width: var(--split-button--part-width, 72px);
  --swp-splt-btn--font-size: var(--split-button--font-size, 13px);
  --swp-splt-btn--part-padding-y: var(--split-button--part-padding-y, 7px);
  --swp-splt-btn--border-color: var(--split-button--border-color, #c5c9d8);
  --swp-splt-btn--divider-color: var(
    --split-button--divider-color,
    var(--swp-splt-btn--border-color)
  );
  --swp-splt-btn--border-radius: var(--split-button--border-radius, 8px);
  --swp-splt-btn--color: var(--split-button--color, #6b6f7b);
  --swp-splt-btn--color--hover: var(--split-button--color--hover, #1f2230);
  --swp-splt-btn--bg: var(--split-button--bg, white);
  --swp-splt-btn--bg--hover: var(--split-button--bg--hover, #dde0ec);
  --swp-splt-btn--color--selected: var(--split-button--color--selected, white);
  --swp-splt-btn--bg--selected: var(--split-button--bg--selected, #494a6c);
  --swp-splt-btn--bg--selected--hover: var(--split-button--bg--selected--hover, #262738);
}

.swipe-split-button {
  display: inline-flex;
  flex-shrink: 0;
  border: 1px solid var(--swp-splt-btn--border-color);
  border-radius: var(--swp-splt-btn--border-radius);
  overflow: hidden;
  background: var(--swp-splt-btn--bg);
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;
}

.swipe-split-button-part {
  width: var(--swp-splt-btn--part-width);
  padding: var(--swp-splt-btn--part-padding-y) 0;
  border: none;
  font-size: var(--swp-splt-btn--font-size);
  color: var(--swp-splt-btn--color);
  background: transparent;
  cursor: pointer;
  outline: none;
}

.swipe-split-button--fill-width {
  display: flex;
  width: 100%;
}

.swipe-split-button--fill-width .swipe-split-button-part {
  flex: 1;
  width: auto;
  min-width: 0;
}

.swipe-split-button-part:first-child {
  border-radius: calc(var(--swp-splt-btn--border-radius) - 1px) 0 0
    calc(var(--swp-splt-btn--border-radius) - 1px);
}

.swipe-split-button-part:last-child {
  border-radius: 0 calc(var(--swp-splt-btn--border-radius) - 1px)
    calc(var(--swp-splt-btn--border-radius) - 1px) 0;
}

.swipe-split-button-part + .swipe-split-button-part {
  border-left: 1px solid var(--swp-splt-btn--divider-color);
}

.swipe-split-button-part--selected {
  color: var(--swp-splt-btn--color--selected);
  background: var(--swp-splt-btn--bg--selected);
}

.swipe-split-button-part:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.swipe-split-button-part:focus-visible {
  box-shadow: inset 0 0 0 2px #8a9cff;
}

@media (hover: hover) {
  .swipe-split-button-part:not(.swipe-split-button-part--selected):not(:disabled):hover {
    color: var(--swp-splt-btn--color--hover);
    background: var(--swp-splt-btn--bg--hover);
  }

  .swipe-split-button-part--selected:hover {
    background: var(--swp-splt-btn--bg--selected--hover);
  }
}
</style>
