<template>
  <button
    type="button"
    class="chip-button chip-button--theme"
    :class="{
      'chip-button--selected': selected,
      'chip-button--icon-only': iconOnly,
    }"
    :aria-pressed="toggle ? selected : undefined"
    :disabled="disabled"
  >
    <span v-if="icon && iconPosition === 'left'" class="chip-button-icon">
      <font-awesome-icon :icon="icon" />
    </span>
    <span v-if="!iconOnly" class="chip-button-text">
      <slot>{{ text }}</slot>
    </span>
    <span v-if="icon && iconPosition === 'right'" class="chip-button-icon">
      <font-awesome-icon :icon="icon" />
    </span>
  </button>
</template>

<script setup lang="ts">
import { computed, useSlots } from 'vue'

const props = withDefaults(
  defineProps<{
    text?: string
    icon?: string
    iconPosition?: 'left' | 'right'
    selected?: boolean
    toggle?: boolean
    disabled?: boolean
  }>(),
  {
    text: undefined,
    icon: undefined,
    iconPosition: 'left',
    selected: false,
    toggle: false,
    disabled: false,
  },
)

const slots = useSlots()
const iconOnly = computed(() => !!props.icon && !props.text && !slots.default)
</script>

<style scoped>
.chip-button--theme {
  --chp-btn--font-size: var(--chip-button--font-size, 13px);
  --chp-btn--padding-y: var(--chip-button--padding-y, 7px);
  --chp-btn--padding-x: var(--chip-button--padding-x, 14px);
  --chp-btn--gap: var(--chip-button--gap, 8px);
  --chp-btn--width: var(--chip-button--width, auto);
  --chp-btn--icon-opacity: var(--chip-button--icon-opacity, 1);
  --chp-btn--border-color: var(--chip-button--border-color, #c5c9d8);
  --chp-btn--border-width: var(--chip-button--border-width, 1px);
  --chp-btn--border-radius: var(--chip-button--border-radius, 8px);
  --chp-btn--color: var(--chip-button--color, #6b6f7b);
  --chp-btn--color--hover: var(--chip-button--color--hover, #1f2230);
  --chp-btn--bg: var(--chip-button--bg, white);
  --chp-btn--bg--hover: var(--chip-button--bg--hover, #dde0ec);
  --chp-btn--color--selected: var(--chip-button--color--selected, white);
  --chp-btn--bg--selected: var(--chip-button--bg--selected, #494a6c);
  --chp-btn--bg--selected--hover: var(--chip-button--bg--selected--hover, #262738);
  --chp-btn--border-color--selected: var(
    --chip-button--border-color--selected,
    var(--chp-btn--bg--selected)
  );
}

.chip-button {
  display: inline-flex;
  width: var(--chp-btn--width);
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  gap: var(--chp-btn--gap);
  padding: var(--chp-btn--padding-y) var(--chp-btn--padding-x);
  border: var(--chp-btn--border-width) solid var(--chp-btn--border-color);
  border-radius: var(--chp-btn--border-radius);
  font-size: var(--chp-btn--font-size);
  line-height: normal;
  color: var(--chp-btn--color);
  background: var(--chp-btn--bg);
  cursor: pointer;
  outline: none;
}

.chip-button--icon-only {
  padding: calc(var(--chp-btn--padding-y) + 1px - var(--chp-btn--border-width));
}

.chip-button--icon-only .chip-button-icon {
  width: 1lh;
  height: 1lh;
}

.chip-button-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  opacity: var(--chp-btn--icon-opacity);
}

.chip-button-icon svg {
  font-size: 0.9em;
}

.chip-button--selected {
  border-color: var(--chp-btn--border-color--selected);
  color: var(--chp-btn--color--selected);
  background: var(--chp-btn--bg--selected);
}

.chip-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.chip-button:focus-visible {
  box-shadow: inset 0 0 0 2px #8a9cff;
}

@media (hover: hover) {
  .chip-button:not(.chip-button--selected):not(:disabled):hover {
    color: var(--chp-btn--color--hover);
    background: var(--chp-btn--bg--hover);
  }

  .chip-button--selected:not(:disabled):hover {
    background: var(--chp-btn--bg--selected--hover);
  }
}
</style>
