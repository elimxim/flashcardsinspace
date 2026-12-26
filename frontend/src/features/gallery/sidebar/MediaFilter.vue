<template>
  <div class="media-filter">
    <FilterToggleRow v-model="pictures" label="With pictures" :count="counts.pictures" />
    <FilterToggleRow v-model="audio" label="With audio" :count="counts.audio" />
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

const pictures = computed({
  get: () => filter.value.pictures,
  set: (value: boolean) => (filter.value = { ...filter.value, pictures: value }),
})

const audio = computed({
  get: () => filter.value.audio,
  set: (value: boolean) => (filter.value = { ...filter.value, audio: value }),
})
</script>

<style scoped>
/* the rows take the sidebar's own spacing */
.media-filter {
  display: contents;
}
</style>
