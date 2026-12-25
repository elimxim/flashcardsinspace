<template>
  <div class="zoom-slider">
    <font-awesome-icon icon="fa-solid fa-magnifying-glass-minus" />
    <SliderLine v-model="zoomLevel" class="zoom-slider-line" label="Zoom" />
    <font-awesome-icon icon="fa-solid fa-magnifying-glass-plus" />
  </div>
</template>

<script setup lang="ts">
import SliderLine from '@/components/common/SliderLine.vue'
import { computed } from 'vue'

const zoom = defineModel<number | undefined>('zoom', { required: true })

const zoomLevel = computed({
  get: () => zoom.value ?? 0,
  set: (value: number) => (zoom.value = value),
})
</script>

<style scoped>
.zoom-slider {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
  color: #808daa;
}

.zoom-slider-line {
  flex: 1;
  --slider-line--color-track: #575e68;
  --slider-line--color-fill: #8a9cff;
  --slider-line--color-thumb: #e6e8f0;
}
</style>
