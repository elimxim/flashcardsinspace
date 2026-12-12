<template>
  <ThemedButton ref="button" class="counter-button" :variant="variant" v-bind="$attrs">
    <span class="counter-button-layout">
      <span class="counter-button-text">
        <slot>{{ text }}</slot>
      </span>
      <span class="counter-button-number">{{ count }}</span>
    </span>
  </ThemedButton>
</template>

<script setup lang="ts">
import ThemedButton, { type ButtonVariant } from '@/components/common/ThemedButton.vue'
import { ref } from 'vue'

defineOptions({ inheritAttrs: false })

withDefaults(
  defineProps<{
    count: number
    text?: string
    variant?: ButtonVariant
  }>(),
  {
    text: '',
    variant: undefined,
  },
)

const button = ref<InstanceType<typeof ThemedButton>>()

defineExpose({
  click: async () => button.value?.click(),
})
</script>

<style scoped>
:where(.counter-button) {
  --smart-button--width: 140px;
  --smart-button--padding: 4px;
}

.counter-button-layout {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 4px;
}

.counter-button-text {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.counter-button-number {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--counter-button--number--color, rgba(13, 18, 74, 0.6));
  background: var(--counter-button--number--bg, rgb(225, 228, 240));
  border-radius: 3px;
  padding: 2px;
  width: 40px;
  text-align: center;
}

.smart-button--disabled .counter-button-number {
  color: var(--counter-button--number--color--disabled, rgba(13, 18, 74, 0.6));
  background: var(--counter-button--number--bg--disabled, rgb(225, 228, 240));
}
</style>
