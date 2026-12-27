<template>
  <span ref="root" class="grid-picker grid-picker--theme" @keydown="onKeydown">
    <button
      ref="trigger"
      type="button"
      class="grid-picker-trigger"
      :class="{ 'grid-picker-trigger--open': open }"
      :aria-label="ariaLabel"
      :aria-expanded="open"
      aria-haspopup="listbox"
      @click="toggle"
    >
      {{ selectedLabel }}
    </button>
    <div
      ref="popover"
      popover="manual"
      class="grid-picker-popover"
      role="listbox"
      :aria-label="ariaLabel"
      :style="{ top: `${position.top}px`, left: `${position.left}px`, '--columns': columns }"
    >
      <button
        v-for="item in items"
        :key="String(item.value)"
        type="button"
        role="option"
        class="grid-picker-cell"
        :class="{ 'grid-picker-cell--selected': item.value === model }"
        :aria-selected="item.value === model"
        :disabled="item.disabled"
        @click="choose(item.value)"
      >
        {{ item.label }}
      </button>
    </div>
  </span>
</template>

<script lang="ts">
export interface GridPickerItem<V extends string | number> {
  value: V
  label: string
  disabled?: boolean
}
</script>

<script setup lang="ts" generic="T extends string | number">
import { computed, nextTick, onUnmounted, ref } from 'vue'

const model = defineModel<T>({ required: true })

const props = withDefaults(
  defineProps<{
    items: GridPickerItem<T>[]
    columns?: number
    ariaLabel?: string
  }>(),
  {
    columns: 4,
    ariaLabel: undefined,
  },
)

// between the button and the grid, and between the grid and the window's edges
const GAP_PX = 6

const root = ref<HTMLElement>()
const trigger = ref<HTMLButtonElement>()
const popover = ref<HTMLElement>()
const open = ref(false)
const position = ref({ top: 0, left: 0 })

const selectedLabel = computed(
  () => props.items.find((item) => item.value === model.value)?.label ?? '',
)

function cells(): HTMLButtonElement[] {
  return Array.from(popover.value?.querySelectorAll('button') ?? [])
}

function place() {
  if (!trigger.value || !popover.value) return
  const anchor = trigger.value.getBoundingClientRect()
  const { width, height } = popover.value.getBoundingClientRect()
  const below = anchor.bottom + GAP_PX
  const top = below + height + GAP_PX > window.innerHeight ? anchor.top - GAP_PX - height : below
  const left = Math.min(anchor.left, window.innerWidth - width - GAP_PX)
  position.value = { top: Math.max(top, GAP_PX), left: Math.max(left, GAP_PX) }
}

async function show() {
  if (!popover.value) return
  popover.value.showPopover()
  open.value = true
  place()
  window.addEventListener('pointerdown', onOutsidePointer, true)
  window.addEventListener('scroll', hide, true)
  window.addEventListener('resize', hide)
  await nextTick()
  const all = cells()
  // no scrolling into view: a scroll closes the grid
  const selected = all.find((cell) => cell.getAttribute('aria-selected') === 'true')
  ;(selected ?? all[0])?.focus({ preventScroll: true })
}

function hide() {
  if (!open.value) return
  open.value = false
  popover.value?.hidePopover()
  window.removeEventListener('pointerdown', onOutsidePointer, true)
  window.removeEventListener('scroll', hide, true)
  window.removeEventListener('resize', hide)
}

function toggle() {
  if (open.value) hide()
  else void show()
}

function choose(value: T) {
  model.value = value
  hide()
  trigger.value?.focus()
}

function onOutsidePointer(event: PointerEvent) {
  if (!root.value?.contains(event.target as Node)) hide()
}

const ARROW_STEPS: Record<string, (columns: number) => number> = {
  ArrowLeft: () => -1,
  ArrowRight: () => 1,
  ArrowUp: (columns) => -columns,
  ArrowDown: (columns) => columns,
}

function onKeydown(event: KeyboardEvent) {
  if (!open.value) return
  if (event.key === 'Enter' || event.key === ' ') {
    // the cell takes it as a click; nothing around the grid (e.g. a modal's Enter) does
    event.stopPropagation()
    return
  }
  if (event.key === 'Escape') {
    // the grid closes, not the modal around it
    event.preventDefault()
    event.stopPropagation()
    hide()
    trigger.value?.focus()
    return
  }
  const stepOf = ARROW_STEPS[event.key]
  if (!stepOf) return
  event.preventDefault()
  const all = cells()
  const step = stepOf(props.columns)
  let index = all.indexOf(document.activeElement as HTMLButtonElement)
  // the next enabled cell that way, if there is one
  for (index += step; index >= 0 && index < all.length; index += step) {
    if (!all[index].disabled) {
      all[index].focus({ preventScroll: true })
      return
    }
  }
}

onUnmounted(hide)
</script>

<style scoped>
.grid-picker--theme {
  --grd-pckr--font-size: var(--grid-picker--font-size, 13px);
  --grd-pckr--padding-y: var(--grid-picker--padding-y, 7px);
  --grd-pckr--border-color: var(--grid-picker--border-color, #c5c9d8);
  --grd-pckr--border-color--focus: var(--grid-picker--border-color--focus, #494a6c);
  --grd-pckr--border-radius: var(--grid-picker--border-radius, 8px);
  --grd-pckr--color: var(--grid-picker--color, #1f2230);
  --grd-pckr--bg: var(--grid-picker--bg, white);
  --grd-pckr--glass-bg: var(--grid-picker--glass-bg, rgba(255, 255, 255, 0.6));
  --grd-pckr--glass-border-color: var(--grid-picker--glass-border-color, rgba(197, 201, 216, 0.8));
  --grd-pckr--cell-bg--hover: var(--grid-picker--cell-bg--hover, rgba(73, 74, 108, 0.12));
  --grd-pckr--cell-bg--selected: var(--grid-picker--cell-bg--selected, #494a6c);
  --grd-pckr--cell-color--selected: var(--grid-picker--cell-color--selected, white);
}

.grid-picker {
  display: inline-flex;
}

.grid-picker-trigger {
  min-width: 3.2em;
  padding: var(--grd-pckr--padding-y) 10px;
  border: 1px solid var(--grd-pckr--border-color);
  border-radius: var(--grd-pckr--border-radius);
  font-size: var(--grd-pckr--font-size);
  line-height: normal;
  font-variant-numeric: tabular-nums;
  color: var(--grd-pckr--color);
  background: var(--grd-pckr--bg);
  cursor: pointer;
  outline: none;
}

.grid-picker-trigger:hover,
.grid-picker-trigger:focus-visible,
.grid-picker-trigger--open {
  border-color: var(--grd-pckr--border-color--focus);
}

.grid-picker-popover {
  position: fixed;
  inset: auto;
  margin: 0;
  padding: 6px;
  border: 1px solid var(--grd-pckr--glass-border-color);
  border-radius: calc(var(--grd-pckr--border-radius) + 4px);
  background: var(--grd-pckr--glass-bg);
  backdrop-filter: blur(12px) saturate(1.4);
  box-shadow: 0 8px 24px rgba(31, 34, 48, 0.18);
  color: var(--grd-pckr--color);
  overflow: visible;
}

/* the browser hides a closed popover; a display set here would show it */
.grid-picker-popover:popover-open {
  display: grid;
  grid-template-columns: repeat(var(--columns), auto);
  gap: 4px;
}

.grid-picker-cell {
  min-width: 40px;
  padding: 8px 6px;
  border: none;
  border-radius: calc(var(--grd-pckr--border-radius) - 2px);
  font-size: var(--grd-pckr--font-size);
  font-variant-numeric: tabular-nums;
  color: inherit;
  background: transparent;
  cursor: pointer;
  outline: none;
}

.grid-picker-cell:not(:disabled):hover,
.grid-picker-cell:focus-visible {
  background: var(--grd-pckr--cell-bg--hover);
}

.grid-picker-cell--selected,
.grid-picker-cell--selected:not(:disabled):hover {
  color: var(--grd-pckr--cell-color--selected);
  background: var(--grd-pckr--cell-bg--selected);
}

.grid-picker-cell:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}
</style>
