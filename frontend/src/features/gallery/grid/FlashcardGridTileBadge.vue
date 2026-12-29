<template>
  <span
    class="tile-badge"
    :class="{ 'tile-badge--pill': !!icon && !!text }"
    :role="label ? 'img' : undefined"
    :aria-label="label"
  >
    <font-awesome-icon v-if="icon" :icon="icon" class="tile-badge-icon" />
    <span v-if="text" class="tile-badge-text">{{ text }}</span>
  </span>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    icon?: string
    text?: string
    label?: string
  }>(),
  {
    icon: undefined,
    text: undefined,
    label: undefined,
  },
)
</script>

<style scoped>
.tile-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.35em;
  min-width: 1.9em;
  height: 1.9em;
  border-radius: 0.95em;
  font-size: clamp(8px, 5cqi, 28px);
  color: white;
  background: rgba(47, 51, 64, 0.55);
  user-select: none;
}

.tile-badge--pill {
  padding: 0 0.6em;
}

.tile-badge-text {
  font-weight: 600;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}
</style>
