<template>
  <FilterToggleRow v-model="checked" :label="stage.displayName" :count="count" />
</template>

<script setup lang="ts">
import FilterToggleRow from '@/features/gallery/sidebar/FilterToggleRow.vue'
import { computed } from 'vue'
import { type Stage, specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { type GalleryFilter, type GalleryFilterCounts } from '@/features/gallery/gallery-filter.ts'

type SpecialStageField = 'waitingRoom' | 'attempted' | 'outerSpace'

const FIELDS: Record<string, SpecialStageField> = {
  [specialStages.WAITING_ROOM.name]: 'waitingRoom',
  [specialStages.ATTEMPTED.name]: 'attempted',
  [specialStages.OUTER_SPACE.name]: 'outerSpace',
}

const filter = defineModel<GalleryFilter>('filter', { required: true })

const props = defineProps<{
  stage: Stage
  counts: GalleryFilterCounts
}>()

const field = computed(() => FIELDS[props.stage.name])
const count = computed(() => props.counts.stages.get(props.stage.name) ?? 0)

const checked = computed({
  get: () => filter.value[field.value],
  set: (value: boolean) => (filter.value = { ...filter.value, [field.value]: value }),
})
</script>
