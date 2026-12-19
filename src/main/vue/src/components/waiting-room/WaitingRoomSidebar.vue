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
    <div class="waiting-room-filter">
      <template v-if="UXConfig.showZoomSlider">
        <ZoomSlider v-model:zoom="zoom" />
        <SidebarPartition />
      </template>
      <div class="waiting-room-launch">
        <div class="waiting-room-launch-row">
          <SidebarButton
            text="Move to S1"
            :count="count"
            :disabled="isSuspended"
            :on-click="onMoveToS1"
            primary
          />
          <SidebarAwesomeButton
            icon="fa-solid fa-calendar-week"
            :active="launchScheduleMenuOpenCookie"
            :on-click="toggleLaunchScheduleMenu"
            tooltip="Schedule"
            tooltip-position="bottom-left"
            primary
          />
        </div>
        <span v-if="isSuspended" class="waiting-room-launch-note">
          The flashcard set is suspended
        </span>
      </div>
      <LaunchScheduleMenu v-if="launchScheduleMenuOpenCookie" />
      <SidebarButton text="Practice" :count="count" :on-click="onStartReview" />
      <SidebarPartition />
      <template v-if="hasSelection">
        <SelectedFilter v-model:filter="filter" :counts="counts" />
        <SidebarPartition />
      </template>
      <SearchFilter v-model:filter="filter" />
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
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import ZoomSlider from '@/components/gallery/sidebar/ZoomSlider.vue'
import SidebarPartition from '@/components/gallery/sidebar/SidebarPartition.vue'
import SelectedFilter from '@/components/gallery/sidebar/SelectedFilter.vue'
import SearchFilter from '@/components/gallery/sidebar/SearchFilter.vue'
import MediaFilter from '@/components/gallery/sidebar/MediaFilter.vue'
import SidebarButton from '@/components/gallery/sidebar/SidebarButton.vue'
import SidebarAwesomeButton from '@/components/gallery/sidebar/SidebarAwesomeButton.vue'
import LaunchScheduleMenu from '@/components/waiting-room/LaunchScheduleMenu.vue'
import { UXConfig } from '@/utils/ux-config.ts'
import { launchScheduleMenuOpenCookie } from '@/utils/cookies-ref.ts'
import { useFlashcardStore } from '@/stores/flashcard-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref } from 'vue'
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
  count: number
  onStartReview: () => void | Promise<void>
  onMoveToS1: () => void | Promise<void>
}>()

const { isSuspended } = storeToRefs(useFlashcardStore())

function toggleLaunchScheduleMenu() {
  launchScheduleMenuOpenCookie.value = !launchScheduleMenuOpenCookie.value
}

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
.waiting-room-launch {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.waiting-room-launch-row {
  display: flex;
  flex-direction: row;
  gap: 6px;
}

.waiting-room-filter {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 16px;
}
</style>
