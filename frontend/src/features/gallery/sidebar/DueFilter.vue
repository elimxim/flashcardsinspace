<template>
  <div class="due-filter">
    <span class="due-filter-label">To review</span>
    <FilterToggleRow v-model="dueToday" label="Today" :count="counts.dueToday" />
    <FilterToggleRow v-model="dueTomorrow" label="Tomorrow" :count="counts.dueTomorrow" />
  </div>
</template>

<script setup lang="ts">
import FilterToggleRow from '@/features/gallery/sidebar/FilterToggleRow.vue'
import { computed } from 'vue'
import { type GalleryFilter, type GalleryFilterCounts } from '@/features/gallery/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })

defineProps<{
  counts: GalleryFilterCounts
}>()

const dueToday = computed({
  get: () => filter.value.dueToday,
  set: (value: boolean) => (filter.value = { ...filter.value, dueToday: value }),
})

const dueTomorrow = computed({
  get: () => filter.value.dueTomorrow,
  set: (value: boolean) => (filter.value = { ...filter.value, dueTomorrow: value }),
})
</script>

<style scoped>
/* the rows take the sidebar's own spacing */
.due-filter {
  display: contents;
}

.due-filter-label {
  color: #e6e8f0;
  font-size: clamp(0.9rem, 2vh, 1rem);
}
</style>
