<template>
  <div class="filter-toggle-row">
    <Toggle v-model="checked" class="filter-toggle" size="M">
      <span class="filter-label">{{ label }}</span>
    </Toggle>
    <FilterCount :count="count" />
  </div>
</template>

<script setup lang="ts">
import Toggle from '@/components/common/Toggle.vue'
import FilterCount from '@/components/gallery/sidebar/FilterCount.vue'

const checked = defineModel<boolean>({ required: true })

defineProps<{
  label: string
  count: number
}>()
</script>

<style scoped>
.filter-toggle-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.filter-toggle {
  --toggle--color-on: #8a9cff;
  --toggle--color-border-on: #8a9cff;
  --toggle--color-off: #575e68;
  --toggle--color-border-off: #575e68;
}

.filter-label {
  color: #e6e8f0;
  font-size: clamp(0.9rem, 2vh, 1rem);
}
</style>
