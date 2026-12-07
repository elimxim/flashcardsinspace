<template>
  <div class="widget-count-badge">
    <div class="cp-count-box" :class="{ 'widget-count-badge--disabled': disabled }">
      {{ count }}
    </div>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    count: number
    disabled?: boolean
  }>(),
  {
    disabled: false,
  },
)
</script>

<style scoped>
.widget-count-badge {
  position: absolute;
  top: 4px;
  left: 4px;
  pointer-events: none;
}

.widget-count-badge--disabled {
  color: var(--cp--text--color--inactive);
  background: rgba(255, 255, 255, 0.35);
}
</style>
