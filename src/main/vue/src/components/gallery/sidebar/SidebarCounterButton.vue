<template>
  <SmartButton
    class="counter-button sidebar-counter-button"
    :class="{ 'sidebar-counter-button--primary': primary }"
    :disabled="count === 0"
    :on-click="onClick"
    fill-width
    auto-blur
  >
    <span class="counter-button--layout">
      <span class="sidebar-counter-button-text">
        <font-awesome-icon v-if="icon" :icon="icon" />
        <span>{{ text }}</span>
      </span>
      <span class="counter-button--number sidebar-counter-button-number">{{ count }}</span>
    </span>
  </SmartButton>
</template>

<script setup lang="ts">
import SmartButton from '@/components/common/SmartButton.vue'

withDefaults(
  defineProps<{
    text: string
    count: number
    icon?: string
    primary?: boolean
    onClick: () => void | Promise<void>
  }>(),
  {
    icon: undefined,
    primary: false,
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
}

.sidebar-counter-button-text {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.sidebar-counter-button-number {
  color: #e6e8f0;
  background: rgba(255, 255, 255, 0.12);
}

.sidebar-counter-button--primary .sidebar-counter-button-number {
  color: #1b1f3b;
  background: rgba(255, 255, 255, 0.45);
}

.smart-button--disabled .sidebar-counter-button-number {
  color: #808daa;
  background: rgba(255, 255, 255, 0.06);
}
</style>
