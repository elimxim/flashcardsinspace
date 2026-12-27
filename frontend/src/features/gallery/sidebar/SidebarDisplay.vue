<template>
  <span class="sidebar-display" :class="{ 'sidebar-display--faded': faded }">
    <slot />
  </span>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    faded?: boolean
  }>(),
  {
    faded: false,
  },
)
</script>

<style scoped>
.sidebar-display {
  height: 44px;
  padding: 0 8px;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px solid #575e68;
  border-radius: 8px;
  color: #e6e8f0;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sidebar-display--faded {
  opacity: 0.4;
}
</style>
