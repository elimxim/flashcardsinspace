<template>
  <div ref="root" class="sort-menu">
    <button
      ref="trigger"
      type="button"
      class="sort-menu-trigger"
      :class="{ 'sort-menu-trigger--active': active }"
      :disabled="disabled"
      aria-haspopup="menu"
      :aria-expanded="open"
      @click="toggle"
    >
      <font-awesome-icon :icon="activeOption?.icon ?? 'fa-solid fa-arrow-down-wide-short'" />
      <span class="sort-menu-trigger-label">{{ activeOption?.label ?? 'Sort' }}</span>
      <font-awesome-icon
        v-if="sort"
        :icon="sort.direction === 'asc' ? 'fa-solid fa-arrow-up' : 'fa-solid fa-arrow-down'"
        class="sort-menu-trigger-direction"
      />
    </button>
    <Teleport defer :to="inlineTarget" :disabled="!inline">
      <Transition :name="inline ? 'sort-menu-inline' : 'sort-menu-popover'">
        <div
          v-if="open"
          ref="panelWrapper"
          :class="inline ? 'sort-menu-inline' : 'sort-menu-popover'"
          :style="{
            '--sort-menu--categories': groupable ? 1 : 0,
            '--sort-menu--options': options.length,
          }"
        >
          <div class="sort-menu-panel" role="menu">
            <div
              v-if="groupable"
              class="sort-menu-row sort-menu-row--category"
              :class="{
                'sort-menu-row--active': !sort,
                'sort-menu-row--pressed': pressedRow === DEFAULT_ROW,
              }"
            >
              <button
                type="button"
                class="sort-menu-row-main"
                role="menuitemradio"
                :aria-checked="!sort"
                @click="chooseDefault"
              >
                <font-awesome-icon icon="fa-solid fa-layer-group" class="sort-menu-row-icon" />
                <span class="sort-menu-row-label">By category</span>
              </button>
              <Toggle v-model="grouped" class="sort-menu-toggle" size="L" track-length="S" />
            </div>
            <div
              v-for="option in options"
              :key="option.key"
              class="sort-menu-row sort-menu-row--option"
              :class="{
                'sort-menu-row--active': sort?.key === option.key,
                'sort-menu-row--pressed': pressedRow === option.key,
              }"
              @click="chooseRow(option.key)"
            >
              <span class="sort-menu-row-name">
                <font-awesome-icon :icon="option.icon" class="sort-menu-row-icon" />
                <span class="sort-menu-row-label">{{ option.label }}</span>
              </span>
              <SplitButton
                :ref="(el) => setSplitButton(option.key, el)"
                :parts="[
                  { value: 'asc', label: option.ascLabel },
                  { value: 'desc', label: option.descLabel },
                ]"
                :selected="optionDirections[option.key]"
                class="sort-menu-split"
                @click.stop
                @pick="(direction: GallerySortDirection) => choose(option.key, direction)"
              />
            </div>
            <div class="sort-menu-row sort-menu-row--badges">
              <button
                type="button"
                class="sort-menu-row-main"
                role="menuitemcheckbox"
                :aria-checked="badges"
                @click="badges = !badges"
              >
                <font-awesome-icon icon="fa-solid fa-tag" class="sort-menu-row-icon" />
                <span class="sort-menu-row-label">Sort badges</span>
              </button>
              <Toggle v-model="badges" class="sort-menu-toggle" size="L" track-length="S" />
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import Toggle from '@/components/common/Toggle.vue'
import SplitButton from '@/components/common/SplitButton.vue'
import { type ComponentPublicInstance, computed, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  type GallerySort,
  type GallerySortDirection,
  type GallerySortKey,
  gallerySortOptionMap,
  gallerySortOptions,
} from '@/utils/gallery-sort.ts'

const sort = defineModel<GallerySort | undefined>('sort', { required: true })
const grouped = defineModel<boolean>('grouped', { required: true })
const badges = defineModel<boolean>('badges', { required: true })

const props = withDefaults(
  defineProps<{
    inlineTarget: string
    disabled?: boolean
    groupable?: boolean
    sortKeys?: GallerySortKey[]
    defaultSort?: GallerySort
  }>(),
  {
    disabled: false,
    groupable: true,
    sortKeys: undefined,
    defaultSort: undefined,
  },
)

const options = computed(() =>
  props.sortKeys
    ? gallerySortOptions.filter((option) => props.sortKeys!.includes(option.key))
    : gallerySortOptions,
)

const active = computed(
  () =>
    sort.value?.key !== props.defaultSort?.key ||
    sort.value?.direction !== props.defaultSort?.direction ||
    (props.groupable && !grouped.value) ||
    !badges.value,
)

const INLINE_BELOW_WIDTH = 520
// as long as a row's press, which outlasts a SplitButton's
const PRESS_MS = 300
const DEFAULT_ROW = 'default'

type RowKey = GallerySortKey | typeof DEFAULT_ROW

interface SplitButtonHandle {
  press: (direction: GallerySortDirection) => void
}

const root = ref<HTMLElement>()
const trigger = ref<HTMLButtonElement>()
const panelWrapper = ref<HTMLElement>()
const open = ref(false)
const inline = ref(false)

const activeOption = computed(() =>
  sort.value ? gallerySortOptionMap.get(sort.value.key) : undefined,
)

function toggle() {
  open.value = !open.value
}

function close() {
  open.value = false
}

const optionDirections = ref(
  Object.fromEntries(gallerySortOptions.map((o) => [o.key, o.defaultDirection])) as Record<
    GallerySortKey,
    GallerySortDirection
  >,
)

watch(
  sort,
  (value) => {
    if (value) optionDirections.value[value.key] = value.direction
  },
  { immediate: true },
)

const pressedRow = ref<RowKey>()
const splitButtons = new Map<GallerySortKey, SplitButtonHandle>()

function setSplitButton(key: GallerySortKey, el: Element | ComponentPublicInstance | null) {
  if (el) {
    splitButtons.set(key, el as unknown as SplitButtonHandle)
  } else {
    splitButtons.delete(key)
  }
}

let closeTimer: ReturnType<typeof setTimeout> | undefined

function closeAfterPress(row: RowKey) {
  pressedRow.value = row
  clearTimeout(closeTimer)
  closeTimer = setTimeout(close, PRESS_MS)
}

function choose(key: GallerySortKey, direction: GallerySortDirection) {
  optionDirections.value[key] = direction
  sort.value = { key, direction }
  closeAfterPress(key)
}

function chooseRow(key: GallerySortKey) {
  const direction = optionDirections.value[key]
  splitButtons.get(key)?.press(direction)
  choose(key, direction)
}

function chooseDefault() {
  sort.value = undefined
  closeAfterPress(DEFAULT_ROW)
}

function onPointerDown(event: PointerEvent) {
  const target = event.target as Node
  if (root.value?.contains(target) || panelWrapper.value?.contains(target)) return
  close()
}

function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'Escape') return
  event.stopPropagation()
  close()
  trigger.value?.focus()
}

function removeListeners() {
  document.removeEventListener('pointerdown', onPointerDown, true)
  document.removeEventListener('keydown', onKeydown, true)
}

watch(open, (isOpen) => {
  clearTimeout(closeTimer)
  pressedRow.value = undefined
  if (isOpen) {
    document.addEventListener('pointerdown', onPointerDown, true)
    document.addEventListener('keydown', onKeydown, true)
  } else {
    removeListeners()
  }
})

watch(inline, close)

const resizeObserver = new ResizeObserver(([entry]) => {
  inline.value = entry.contentRect.width < INLINE_BELOW_WIDTH
})

onMounted(() => {
  const target = document.querySelector(props.inlineTarget)
  if (target) resizeObserver.observe(target)
})

onUnmounted(() => {
  clearTimeout(closeTimer)
  removeListeners()
  resizeObserver.disconnect()
})
</script>

<style scoped>
.sort-menu {
  position: relative;
}

.sort-menu-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 14px;
  border: none;
  border-radius: 16px;
  font-size: 14px;
  color: white;
  background: #494a6c;
  cursor: pointer;
  outline: none;
}

.sort-menu-trigger--active {
  background: var(--calm-button--bg-color);
}

.sort-menu-trigger:disabled {
  color: #a3a3a3;
  background: rgba(50, 51, 74, 0.15);
  cursor: default;
}

@media (hover: hover) {
  .sort-menu-trigger:not(:disabled):hover {
    background: #32334a;
  }

  .sort-menu-trigger--active:not(:disabled):hover {
    background: var(--calm-button--bg-color--hover);
  }
}

.sort-menu-trigger:focus-visible {
  box-shadow: 0 0 0 2px #8a9cff;
}

.sort-menu-trigger-direction {
  font-size: 12px;
}

@media (max-width: 520px) {
  .sort-menu-trigger-label {
    display: none;
  }
}

.sort-menu-popover,
.sort-menu-inline {
  --sort-menu--category-row-height: 56px;
  --sort-menu--option-row-height: 52px;
}

.sort-menu-popover {
  --sort-menu-row--bg-hover: #f3f4f9;
  --sort-menu-row--bg-active: #eef0fb;
  --sort-menu-row--bg-press: #e6e9fa;
  position: absolute;
  top: calc(100% + 6px);
  right: 0;
  z-index: 100;
  transform-origin: top right;
}

.sort-menu-popover .sort-menu-panel {
  width: max-content;
  min-width: 360px;
  border-radius: 14px;
  overflow: hidden;
  background: white;
  box-shadow:
    0 10px 30px rgba(20, 22, 40, 0.18),
    0 2px 6px rgba(20, 22, 40, 0.1);
}

.sort-menu-popover .sort-menu-row:last-child {
  border-radius: 0 0 14px 14px;
}

.sort-menu-inline {
  --sort-menu-row--bg-hover: rgba(73, 74, 108, 0.05);
  --sort-menu-row--bg-active: rgba(73, 74, 108, 0.08);
  --sort-menu-row--bg-press: rgba(73, 74, 108, 0.11);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  height: calc(
    (var(--sort-menu--categories) + 1) * var(--sort-menu--category-row-height) +
      var(--sort-menu--options) * var(--sort-menu--option-row-height) + 1px
  );
  overflow: hidden;
}

.sort-menu-inline .sort-menu-panel {
  flex-shrink: 0;
  border-bottom: 1px solid rgba(47, 51, 64, 0.2);
}

.sort-menu-panel {
  display: flex;
  flex-direction: column;
}

.sort-menu-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 16px;
  padding: 6px 16px;
  color: #2f3340;
}

.sort-menu-row--option {
  height: var(--sort-menu--option-row-height);
  cursor: pointer;
}

@media (hover: hover) {
  .sort-menu-row--option:hover,
  .sort-menu-row--category:has(.sort-menu-row-main:hover),
  .sort-menu-row--badges:has(.sort-menu-row-main:hover) {
    background: var(--sort-menu-row--bg-hover);
  }

  .sort-menu-row--option.sort-menu-row--active:hover,
  .sort-menu-row--category.sort-menu-row--active:has(.sort-menu-row-main:hover) {
    background: var(--sort-menu-row--bg-press);
  }
}

.sort-menu-split {
  --split-button--part-width: 74px;
  --split-button--part-padding-y: 10px;
  --split-button--border-radius: 10px;
  --split-button--bg--selected: #494a6c;
  --split-button--bg--selected--hover: #32334a;
}

.sort-menu-row + .sort-menu-row {
  border-top: 1px solid rgba(47, 51, 64, 0.08);
}

.sort-menu-row--category,
.sort-menu-row--badges {
  height: var(--sort-menu--category-row-height);
  padding: 10px;
}

.sort-menu-row--category + .sort-menu-row,
.sort-menu-row + .sort-menu-row--badges {
  border-top-color: rgba(47, 51, 64, 0.16);
}

.sort-menu-row--active {
  background: var(--sort-menu-row--bg-active);
}

.sort-menu-row--pressed {
  animation: sort-menu-row-press 0.3s ease-out;
}

@keyframes sort-menu-row-press {
  0%,
  40% {
    background: var(--sort-menu-row--bg-press);
  }
}

.sort-menu-row-name {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  font-size: 15px;
}

.sort-menu-row-main {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  padding: 8px;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  color: inherit;
  background: transparent;
  text-align: left;
  cursor: pointer;
  outline: none;
}

.sort-menu-row-main:focus-visible {
  box-shadow: inset 0 0 0 2px #8a9cff;
}

.sort-menu-row-icon {
  width: 16px;
  flex-shrink: 0;
  color: #808daa;
}

.sort-menu-row--active .sort-menu-row-icon {
  color: #494a6c;
}

.sort-menu-row--active .sort-menu-row-label {
  font-weight: 600;
}

.sort-menu-toggle {
  --toggle--color-on: #494a6c;
  --toggle--color-border-on: #494a6c;
  --toggle--color-off: #c5c9d8;
  --toggle--color-border-off: #c5c9d8;
}

.sort-menu-popover-enter-active {
  animation: sort-menu-spread 0.34s cubic-bezier(0.2, 0.8, 0.3, 1);
}

.sort-menu-popover-leave-active {
  animation: sort-menu-fold 0.2s cubic-bezier(0.5, 0, 0.75, 0) forwards;
}

@keyframes sort-menu-spread {
  0% {
    opacity: 0;
    transform: scale(0.35, 0.15);
  }
  55% {
    opacity: 1;
    transform: scale(1.04, 1.06);
  }
  80% {
    transform: scale(0.99, 0.985);
  }
  100% {
    transform: scale(1);
  }
}

@keyframes sort-menu-fold {
  0% {
    opacity: 1;
    transform: scale(1);
  }
  30% {
    transform: scale(1.02, 1.01);
  }
  100% {
    opacity: 0;
    transform: scale(0.3, 0.1);
  }
}

/* like the sidebar: the rows slide out from under the toolbar as their room opens,
   at one even pace both ways, so the groups below move with them. The slide comes from
   the height alone: a transform on the panel would run on the compositor, out of step
   with the folding height, and the last row would vanish before the rest */
.sort-menu-inline-enter-active,
.sort-menu-inline-leave-active {
  transition: height 0.35s ease-in-out;
}

.sort-menu-inline-enter-from,
.sort-menu-inline-leave-to {
  height: 0;
}

@media (prefers-reduced-motion: reduce) {
  .sort-menu-inline-enter-active,
  .sort-menu-inline-leave-active {
    transition: none;
  }
}
</style>
