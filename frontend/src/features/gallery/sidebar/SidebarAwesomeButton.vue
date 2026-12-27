<template>
  <AwesomeButton
    class="sidebar-awesome-button"
    :class="{
      'sidebar-awesome-button--primary': primary,
      'sidebar-awesome-button--secondary': !primary,
    }"
    :icon="icon"
    :active="active"
    :disabled="disabled"
    :tooltip="tooltip"
    :tooltip-position="tooltipPosition"
    :on-click="onClick"
  />
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'

withDefaults(
  defineProps<{
    icon: string
    primary?: boolean
    active?: boolean
    disabled?: boolean
    tooltip?: string
    tooltipPosition?: InstanceType<typeof AwesomeButton>['$props']['tooltipPosition']
    onClick: () => void | Promise<void>
  }>(),
  {
    primary: false,
    active: false,
    disabled: false,
    tooltip: undefined,
    tooltipPosition: 'top',
  },
)
</script>

<style scoped>
.sidebar-awesome-button {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  --awesome-button--icon--size: 22px;
  --awesome-button--icon--color--disabled: #808daa;
  --awesome-button--bg--disabled: rgba(255, 255, 255, 0.06);
  --awesome-button--border-radius: 8px;
}

.sidebar-awesome-button--primary {
  --awesome-button--icon--color: #1b1f3b;
  --awesome-button--icon--color--hover: #1b1f3b;
  --awesome-button--icon--color--active: #1b1f3b;
  --awesome-button--bg: #8a9cff;
  --awesome-button--bg--hover: #6c7bc8;
  --awesome-button--bg--active: #6c7bc8;
  --awesome-button--border: 1px solid transparent;
  --awesome-button--border--hover: 1px solid transparent;
}

.sidebar-awesome-button--secondary {
  --awesome-button--icon--color: #e6e8f0;
  --awesome-button--icon--color--hover: #b6c1ff;
  --awesome-button--icon--color--active: #b6c1ff;
  --awesome-button--bg: rgba(255, 255, 255, 0.06);
  --awesome-button--bg--hover: rgba(138, 156, 255, 0.15);
  --awesome-button--bg--active: rgba(138, 156, 255, 0.15);
  --awesome-button--border: 1px solid #575e68;
  --awesome-button--border--hover: 1px solid #8a9cff;
}
</style>
