<template>
  <SmartButton
    class="clear-filters-button"
    text="Clear filters"
    fill-width
    auto-blur
    :on-click="clear"
  />
</template>

<script setup lang="ts">
import SmartButton from '@/components/common/SmartButton.vue'
import { type GalleryFilter, emptyGalleryFilter } from '@/utils/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })

function clear() {
  filter.value = emptyGalleryFilter()
}
</script>

<style scoped>
.clear-filters-button {
  --smart-button--height: 40px;
  --smart-button--border-radius: 8px;
  --smart-button--title--font-size: clamp(0.9rem, 2vh, 1rem);
  --smart-button--title--color: #e6e8f0;
  --smart-button--title--color--hover: #b6c1ff;
  --smart-button--bg: rgba(255, 255, 255, 0.06);
  --smart-button--bg--hover: rgba(138, 156, 255, 0.15);
  --smart-button--border-color: #575e68;
  --smart-button--border-color--hover: #8a9cff;
  --smart-button--spinner--color: #8a9cff;
  --smart-button--bg--loading: rgba(255, 255, 255, 0.06);
}
</style>
