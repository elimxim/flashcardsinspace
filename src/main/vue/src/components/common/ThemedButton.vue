<template>
  <SmartButton ref="button" :class="variant && `themed-button--${variant}`" v-bind="$attrs">
    <template v-if="$slots.default" #default>
      <slot />
    </template>
  </SmartButton>
</template>

<script lang="ts">
export type ButtonVariant = 'off' | 'calm' | 'safe' | 'space' | 'danger'
</script>

<script setup lang="ts">
import SmartButton from '@/components/common/SmartButton.vue'
import { ref } from 'vue'

defineOptions({ inheritAttrs: false })

defineProps<{
  variant?: ButtonVariant
}>()

const button = ref<InstanceType<typeof SmartButton>>()

defineExpose({
  click: async () => button.value?.click(),
  hold: (event: Event) => button.value?.hold(event),
  release: () => button.value?.release(),
})
</script>

<style scoped>
.themed-button--off {
  --smart-button--bg: var(--off-button--bg-color);
  --smart-button--bg--hover: var(--off-button--bg-color--hover);
}

.themed-button--calm {
  --smart-button--bg: var(--calm-button--bg-color);
  --smart-button--bg--hover: var(--calm-button--bg-color--hover);
  --smart-button--bg--loading: var(--calm-button--bg-color--loading);
  --smart-button--spinner--color: var(--calm-button--spinner--color);
}

.themed-button--safe {
  --smart-button--bg: var(--safe-button--bg-color);
  --smart-button--bg--hover: var(--safe-button--bg-color--hover);
  --smart-button--bg--loading: var(--safe-button--bg-color--disabled);
  --smart-button--spinner--color: var(--safe-button--spinner--color);
}

.themed-button--space {
  --smart-button--bg: var(--space-button--bg-color);
  --smart-button--bg--hover: var(--space-button--bg-color--hover);
  --smart-button--bg--loading: var(--space-button--bg-color--loading);
  --smart-button--spinner--color: var(--space-button--spinner--color);
}

.themed-button--danger {
  --smart-button--bg: var(--dangerous-button--bg-color);
  --smart-button--bg--hover: var(--dangerous-button--bg-color--hover);
  --smart-button--bg--progress: var(--dangerous-button--bg-color--progress);
  --smart-button--bg--loading: var(--dangerous-button--bg-color--disabled);
  --smart-button--spinner--color: var(--dangerous-button--spinner--color);
}
</style>
