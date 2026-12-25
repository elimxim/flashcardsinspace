<template>
  <Sidebar ref="sidebar" v-model:expanded="expanded" title="FILTERS">
    <template #left>
      <AwesomeButton
        icon="fa-solid fa-filter-circle-xmark"
        class="control-bar-button"
        tooltip="Clear Filters"
        tooltip-position="bottom-right"
        :on-click="clearFilters"
      />
    </template>
    <div class="gallery-filter">
      <template v-if="UXConfig.showZoomSlider">
        <ZoomSlider v-model:zoom="zoom" />
        <SidebarPartition />
      </template>
      <template v-if="hasSelection">
        <SelectedFilter v-model:filter="filter" :counts="counts" />
        <SidebarPartition />
      </template>
      <SearchFilter v-model:filter="filter" />
      <SidebarPartition />
      <DueFilter v-model:filter="filter" :counts="counts" />
      <SidebarPartition />
      <SpecialStageFilter
        v-model:filter="filter"
        :stage="specialStages.WAITING_ROOM"
        :counts="counts"
      />
      <SpecialStageFilter
        v-model:filter="filter"
        :stage="specialStages.ATTEMPTED"
        :counts="counts"
      />
      <SidebarPartition />
      <LearningStagesFilter v-model:filter="filter" :counts="counts" />
      <SidebarPartition />
      <SpecialStageFilter
        v-model:filter="filter"
        :stage="specialStages.OUTER_SPACE"
        :counts="counts"
      />
      <SidebarPartition />
      <MediaFilter v-model:filter="filter" :counts="counts" />
      <SidebarPartition />
      <SidebarButton
        icon="fa-solid fa-filter-circle-xmark"
        text="Clear filters"
        :on-click="clearFilters"
        center-text-only
      />
    </div>
  </Sidebar>
</template>

<script setup lang="ts">
import Sidebar from '@/components/common/Sidebar.vue'
import SidebarButton from '@/components/gallery/sidebar/SidebarButton.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import ZoomSlider from '@/components/gallery/sidebar/ZoomSlider.vue'
import SidebarPartition from '@/components/gallery/sidebar/SidebarPartition.vue'
import SelectedFilter from '@/components/gallery/sidebar/SelectedFilter.vue'
import SearchFilter from '@/components/gallery/sidebar/SearchFilter.vue'
import DueFilter from '@/components/gallery/sidebar/DueFilter.vue'
import SpecialStageFilter from '@/components/gallery/sidebar/SpecialStageFilter.vue'
import LearningStagesFilter from '@/components/gallery/sidebar/LearningStagesFilter.vue'
import MediaFilter from '@/components/gallery/sidebar/MediaFilter.vue'
import { UXConfig } from '@/utils/ux-config.ts'
import { computed, ref } from 'vue'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import {
  type GalleryFilter,
  type GalleryFilterCounts,
  emptyGalleryFilter,
} from '@/utils/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })
const expanded = defineModel<boolean>('expanded', { required: true })
const zoom = defineModel<number | undefined>('zoom', { required: true })

defineProps<{
  counts: GalleryFilterCounts
  hasSelection: boolean
}>()

const sidebar = ref<InstanceType<typeof Sidebar>>()
const isOverlay = computed(() => sidebar.value?.isOverlay ?? false)

function clearFilters() {
  filter.value = emptyGalleryFilter()
}

function toggle() {
  sidebar.value?.toggle()
}

defineExpose({
  toggle,
  isOverlay,
})
</script>

<style scoped>
.gallery-filter {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 16px;
}
</style>
