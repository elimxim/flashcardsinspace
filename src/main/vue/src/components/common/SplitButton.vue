<template>
  <span ref="root" class="split-button split-button--theme" role="group">
    <button
      v-for="part in parts"
      :key="part.value"
      type="button"
      class="split-button-part"
      :class="{ 'split-button-part--selected': part.value === selected }"
      :aria-pressed="part.value === selected"
      :disabled="part.disabled"
      @click="pick(part.value)"
    >
      {{ part.label }}
    </button>
  </span>
</template>

<script lang="ts">
export interface SplitButtonPart<V extends string> {
  value: V
  label: string
  disabled?: boolean
}
</script>

<script setup lang="ts" generic="T extends string">
import { ref } from 'vue'

const props = defineProps<{
  parts: SplitButtonPart<T>[]
  selected: T
}>()

const emit = defineEmits<{
  pick: [value: T]
}>()

const PRESS_MS = 120

const root = ref<HTMLElement>()

function pick(value: T) {
  press(value)
  emit('pick', value)
}

function press(value: T) {
  const part = root.value?.children[props.parts.findIndex((p) => p.value === value)]
  if (!(part instanceof HTMLElement)) return

  const style = getComputedStyle(part)
  const cssVar = (name: string) => style.getPropertyValue(name).trim()
  const wasSelected = value === props.selected
  const pressed = {
    color: cssVar(wasSelected ? '--splt-btn--color--selected' : '--splt-btn--color--hover'),
    backgroundColor: cssVar(
      wasSelected ? '--splt-btn--bg--selected--hover' : '--splt-btn--bg--hover',
    ),
  }

  part.getAnimations().forEach((animation) => animation.cancel())
  part.animate([pressed, pressed], PRESS_MS)
}

defineExpose({ press })
</script>

<style scoped>
.split-button--theme {
  --splt-btn--part-width: var(--split-button--part-width, 72px);
  --splt-btn--font-size: var(--split-button--font-size, 13px);
  --splt-btn--part-padding-y: var(--split-button--part-padding-y, 7px);
  --splt-btn--border-color: var(--split-button--border-color, #c5c9d8);
  --splt-btn--divider-color: var(--split-button--divider-color, var(--splt-btn--border-color));
  --splt-btn--border-radius: var(--split-button--border-radius, 8px);
  --splt-btn--color: var(--split-button--color, #6b6f7b);
  --splt-btn--color--hover: var(--split-button--color--hover, #1f2230);
  --splt-btn--bg: var(--split-button--bg, white);
  --splt-btn--bg--hover: var(--split-button--bg--hover, #dde0ec);
  --splt-btn--color--selected: var(--split-button--color--selected, white);
  --splt-btn--bg--selected: var(--split-button--bg--selected, #494a6c);
  --splt-btn--bg--selected--hover: var(--split-button--bg--selected--hover, #262738);
}

.split-button {
  display: inline-flex;
  flex-shrink: 0;
  border: 1px solid var(--splt-btn--border-color);
  border-radius: var(--splt-btn--border-radius);
  overflow: hidden;
  background: var(--splt-btn--bg);
}

.split-button-part {
  width: var(--splt-btn--part-width);
  padding: var(--splt-btn--part-padding-y) 0;
  border: none;
  font-size: var(--splt-btn--font-size);
  color: var(--splt-btn--color);
  background: transparent;
  cursor: pointer;
  outline: none;
}

.split-button-part:first-child {
  border-radius: calc(var(--splt-btn--border-radius) - 1px) 0 0
    calc(var(--splt-btn--border-radius) - 1px);
}

.split-button-part:last-child {
  border-radius: 0 calc(var(--splt-btn--border-radius) - 1px)
    calc(var(--splt-btn--border-radius) - 1px) 0;
}

.split-button-part + .split-button-part {
  border-left: 1px solid var(--splt-btn--divider-color);
}

.split-button-part--selected {
  color: var(--splt-btn--color--selected);
  background: var(--splt-btn--bg--selected);
}

.split-button-part:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.split-button-part:focus-visible {
  box-shadow: inset 0 0 0 2px #8a9cff;
}

@media (hover: hover) {
  .split-button-part:not(.split-button-part--selected):not(:disabled):hover {
    color: var(--splt-btn--color--hover);
    background: var(--splt-btn--bg--hover);
  }

  .split-button-part--selected:hover {
    background: var(--splt-btn--bg--selected--hover);
  }
}
</style>
