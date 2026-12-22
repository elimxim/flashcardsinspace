<template>
  <CounterButton
    class="sidebar-counter-button"
    :class="{ 'sidebar-counter-button--primary': primary }"
    :text="text"
    :icon="icon"
    :count="count"
    :center-text-only="centerTextOnly"
    :disabled="disabled || count === 0"
    :on-click="onClick"
    fill-width
    auto-blur
  />
</template>

<script setup lang="ts">
import CounterButton from '@/components/common/CounterButton.vue'

withDefaults(
  defineProps<{
    text: string
    icon?: string
    count?: number | null
    primary?: boolean
    disabled?: boolean
    centerTextOnly?: boolean
    onClick: () => void | Promise<void>
  }>(),
  {
    icon: undefined,
    count: null,
    primary: false,
    disabled: false,
    centerTextOnly: false,
  },
)
</script>

<style scoped>
.sidebar-counter-button {
  --smart-button--width: 100%;
  --smart-button--height: 44px;
  --smart-button--border-radius: 8px;
  --smart-button--title--font-size: clamp(0.9rem, 2vh, 1rem);
  --smart-button--title--color: #e6e8f0;
  --smart-button--title--color--hover: #b6c1ff;
  --smart-button--title--color--disabled: #808daa;
  --smart-button--bg: rgba(255, 255, 255, 0.06);
  --smart-button--bg--hover: rgba(138, 156, 255, 0.15);
  --smart-button--bg--disabled: rgba(255, 255, 255, 0.06);
  --smart-button--bg--loading: rgba(255, 255, 255, 0.06);
  --smart-button--border-color: #575e68;
  --smart-button--border-color--hover: #8a9cff;
  --smart-button--spinner--color: #8a9cff;
  --counter-button--number--color: #e6e8f0;
  --counter-button--number--bg: rgba(255, 255, 255, 0.12);
  --counter-button--number--color--disabled: #808daa;
  --counter-button--number--bg--disabled: rgba(255, 255, 255, 0.06);
}

.sidebar-counter-button--primary {
  --smart-button--title--color: #1b1f3b;
  --smart-button--title--color--hover: #1b1f3b;
  --smart-button--bg: #8a9cff;
  --smart-button--bg--hover: #6c7bc8;
  --smart-button--bg--loading: #8a9cff;
  --smart-button--border-color: transparent;
  --smart-button--border-color--hover: transparent;
  --smart-button--spinner--color: #1b1f3b;
  --counter-button--number--color: #1b1f3b;
  --counter-button--number--bg: rgba(255, 255, 255, 0.45);
}
</style>
