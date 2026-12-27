<template>
  <FilterToggleRow v-model="selected" label="Selected" :count="counts.selected" />
</template>

<script setup lang="ts">
import FilterToggleRow from '@/features/gallery/sidebar/FilterToggleRow.vue'
import { computed } from 'vue'
import { type GalleryFilter, type GalleryFilterCounts } from '@/features/gallery/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })

defineProps<{
  counts: GalleryFilterCounts
}>()

const selected = computed({
  get: () => filter.value.selected,
  set: (value: boolean) => (filter.value = { ...filter.value, selected: value }),
})
</script>
