<template>
  <div class="learning-stages-filter">
    <div v-for="stage in learningStageArray" :key="stage.name" class="learning-stages-filter-row">
      <SmartCheckbox
        class="learning-stages-filter-checkbox"
        :model-value="filter.stages.includes(stage.name)"
        :label="stage.displayName"
        @update:model-value="(checked: boolean) => setStage(stage, checked)"
      />
      <FilterCount :count="counts.stages.get(stage.name) ?? 0" />
    </div>
  </div>
</template>

<script setup lang="ts">
import SmartCheckbox from '@/components/common/SmartCheckbox.vue'
import FilterCount from '@/features/gallery/sidebar/FilterCount.vue'
import { type Stage, learningStageArray } from '@/features/flashcards/flashcard-stages.ts'
import { type GalleryFilter, type GalleryFilterCounts } from '@/features/gallery/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })

defineProps<{
  counts: GalleryFilterCounts
}>()

function setStage(stage: Stage, checked: boolean) {
  const others = filter.value.stages.filter((name) => name !== stage.name)
  filter.value = { ...filter.value, stages: checked ? [...others, stage.name] : others }
}
</script>

<style scoped>
.learning-stages-filter {
  display: contents;
}

.learning-stages-filter-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.learning-stages-filter-checkbox {
  --smart-checkbox--size: 22px;
  --smart-checkbox--color-unchecked: #808daa;
  --smart-checkbox--color-unchecked--hover: #b6c1ff;
  --smart-checkbox--color-checked: #8a9cff;
  --smart-checkbox--color-checked--hover: #b6c1ff;
  --smart-checkbox--label--color: #e6e8f0;
}
</style>
