<template>
  <ThemedButton ref="button" class="counter-button" :variant="variant" v-bind="$attrs">
    <span class="counter-button-layout">
      <font-awesome-icon v-if="icon && centerTextOnly" :icon="icon" class="counter-button-icon" />
      <span class="counter-button-text">
        <font-awesome-icon v-if="icon && !centerTextOnly" :icon="icon" />
        <slot>{{ text }}</slot>
      </span>
      <span v-if="count !== null" class="counter-button-number">{{ count }}</span>
    </span>
  </ThemedButton>
</template>

<script setup lang="ts">
import ThemedButton, { type ButtonVariant } from '@/shared/ui/buttons/ThemedButton.vue'
import { ref } from 'vue'

defineOptions({ inheritAttrs: false })

withDefaults(
  defineProps<{
    text?: string
    icon?: string
    count?: number | null
    variant?: ButtonVariant
    centerTextOnly?: boolean
  }>(),
  {
    text: '',
    icon: undefined,
    count: null,
    variant: undefined,
    centerTextOnly: false,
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
  position: relative;
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 4px;
}

.counter-button-icon {
  position: absolute;
  right: 100%;
  margin-right: 4px;
  top: 50%;
  transform: translateY(-50%);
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
