<template>
  <SideBar ref="sidebar" v-model:expanded="expanded" title="FILTERS">
    <template #left>
      <AwesomeButton
        icon="fa-regular fa-circle-xmark"
        class="control-bar-button"
        tooltip="Clear Filters"
        tooltip-position="bottom-right"
        :on-click="clear"
      />
    </template>
    <div class="gallery-filter">
      <template v-if="UXConfig.showZoomSlider">
        <div class="gallery-filter-zoom">
          <font-awesome-icon icon="fa-solid fa-magnifying-glass-minus" />
          <SliderLine v-model="zoomLevel" class="gallery-filter-zoom-slider" label="Zoom" />
          <font-awesome-icon icon="fa-solid fa-magnifying-glass-plus" />
        </div>
        <div class="gallery-filter-partition" />
      </template>
      <template v-if="hasSelection">
        <div class="gallery-filter-row">
          <Toggle v-model="selected" class="gallery-filter-toggle" size="M">
            <span class="gallery-filter-label">Selected</span>
          </Toggle>
          <GalleryFilterCount :count="counts.selected" />
        </div>
        <div class="gallery-filter-partition" />
      </template>
      <SmartInput
        v-model="searchText"
        class="gallery-filter-search"
        type="text"
        placeholder="Search"
        autocomplete="off"
        spellcheck="false"
      />
      <div class="gallery-filter-partition" />
      <span class="gallery-filter-label">To review</span>
      <div class="gallery-filter-row">
        <Toggle v-model="dueToday" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">Today</span>
        </Toggle>
        <GalleryFilterCount :count="counts.dueToday" />
      </div>
      <div class="gallery-filter-row">
        <Toggle v-model="dueTomorrow" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">Tomorrow</span>
        </Toggle>
        <GalleryFilterCount :count="counts.dueTomorrow" />
      </div>
      <div class="gallery-filter-partition" />
      <div class="gallery-filter-row">
        <Toggle v-model="unknown" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">{{ specialStages.UNKNOWN.displayName }}</span>
        </Toggle>
        <GalleryFilterCount :count="countOf(specialStages.UNKNOWN)" />
      </div>
      <div class="gallery-filter-row">
        <Toggle v-model="attempted" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">{{ specialStages.ATTEMPTED.displayName }}</span>
        </Toggle>
        <GalleryFilterCount :count="countOf(specialStages.ATTEMPTED)" />
      </div>
      <div class="gallery-filter-partition" />
      <div v-for="stage in learningStageArray" :key="stage.name" class="gallery-filter-row">
        <SmartCheckbox
          class="gallery-filter-checkbox"
          :model-value="filter.stages.includes(stage.name)"
          :label="stage.displayName"
          @update:model-value="(checked: boolean) => setStage(stage, checked)"
        />
        <GalleryFilterCount :count="countOf(stage)" />
      </div>
      <div class="gallery-filter-partition" />
      <div class="gallery-filter-row">
        <Toggle v-model="outerSpace" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">{{ specialStages.OUTER_SPACE.displayName }}</span>
        </Toggle>
        <GalleryFilterCount :count="countOf(specialStages.OUTER_SPACE)" />
      </div>
      <div class="gallery-filter-partition" />
      <div class="gallery-filter-row">
        <Toggle v-model="pictures" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">With pictures</span>
        </Toggle>
        <GalleryFilterCount :count="counts.pictures" />
      </div>
      <div class="gallery-filter-row">
        <Toggle v-model="audio" class="gallery-filter-toggle" size="M">
          <span class="gallery-filter-label">With audio</span>
        </Toggle>
        <GalleryFilterCount :count="counts.audio" />
      </div>
      <div class="gallery-filter-partition" />
      <SmartButton
        class="gallery-filter-clear-button"
        text="Clear filters"
        fill-width
        auto-blur
        :on-click="clear"
      />
    </div>
  </SideBar>
</template>

<script setup lang="ts">
import SideBar from '@/components/common/SideBar.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import Toggle from '@/components/common/Toggle.vue'
import SmartCheckbox from '@/components/common/SmartCheckbox.vue'
import SliderLine from '@/components/common/SliderLine.vue'
import SmartInput from '@/components/common/SmartInput.vue'
import SmartButton from '@/components/common/SmartButton.vue'
import GalleryFilterCount from '@/components/gallery/GalleryFilterCount.vue'
import { UXConfig } from '@/utils/ux-config.ts'
import { computed, onUnmounted, ref, watch } from 'vue'
import { type Stage, learningStageArray, specialStages } from '@/core-logic/stage-logic.ts'
import {
  type GalleryFilter,
  type GalleryFilterCounts,
  emptyGalleryFilter,
} from '@/utils/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })
const expanded = defineModel<boolean>('expanded', { required: true })
const zoom = defineModel<number | undefined>('zoom', { required: true })

const zoomLevel = computed({
  get: () => zoom.value ?? 0,
  set: (value: number) => (zoom.value = value),
})

const props = defineProps<{
  counts: GalleryFilterCounts
  hasSelection: boolean
}>()

const sidebar = ref<InstanceType<typeof SideBar>>()
const isOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const selected = computed({
  get: () => filter.value.selected,
  set: (value: boolean) => (filter.value = { ...filter.value, selected: value }),
})

const unknown = computed({
  get: () => filter.value.unknown,
  set: (value: boolean) => (filter.value = { ...filter.value, unknown: value }),
})

const attempted = computed({
  get: () => filter.value.attempted,
  set: (value: boolean) => (filter.value = { ...filter.value, attempted: value }),
})

const outerSpace = computed({
  get: () => filter.value.outerSpace,
  set: (value: boolean) => (filter.value = { ...filter.value, outerSpace: value }),
})

const dueToday = computed({
  get: () => filter.value.dueToday,
  set: (value: boolean) => (filter.value = { ...filter.value, dueToday: value }),
})

const dueTomorrow = computed({
  get: () => filter.value.dueTomorrow,
  set: (value: boolean) => (filter.value = { ...filter.value, dueTomorrow: value }),
})

const pictures = computed({
  get: () => filter.value.pictures,
  set: (value: boolean) => (filter.value = { ...filter.value, pictures: value }),
})

const audio = computed({
  get: () => filter.value.audio,
  set: (value: boolean) => (filter.value = { ...filter.value, audio: value }),
})

const SEARCH_DELAY_MS = 300
const searchText = ref(filter.value.text)
let searchTimer: ReturnType<typeof setTimeout> | undefined

watch(searchText, (text) => {
  clearTimeout(searchTimer)
  if (text === filter.value.text) return
  searchTimer = setTimeout(() => (filter.value = { ...filter.value, text }), SEARCH_DELAY_MS)
})

function setStage(stage: Stage, checked: boolean) {
  const others = filter.value.stages.filter((name) => name !== stage.name)
  filter.value = { ...filter.value, stages: checked ? [...others, stage.name] : others }
}

function countOf(stage: Stage): number {
  return props.counts.stages.get(stage.name) ?? 0
}

function clear() {
  clearTimeout(searchTimer)
  searchText.value = ''
  filter.value = emptyGalleryFilter()
}

function toggle() {
  sidebar.value?.toggle()
}

defineExpose({
  toggle,
  isOverlay,
})

onUnmounted(() => clearTimeout(searchTimer))
</script>

<style scoped>
.gallery-filter {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 16px;
}

.gallery-filter-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.gallery-filter-zoom {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
  color: #808daa;
}

.gallery-filter-zoom-slider {
  flex: 1;
  --slider-line--color-track: #575e68;
  --slider-line--color-fill: #8a9cff;
  --slider-line--color-thumb: #e6e8f0;
}

.gallery-filter-toggle {
  --toggle--color-on: #8a9cff;
  --toggle--color-border-on: #8a9cff;
  --toggle--color-off: #575e68;
  --toggle--color-border-off: #575e68;
}

.gallery-filter-checkbox {
  --smart-checkbox--size: 22px;
  --smart-checkbox--color-unchecked: #808daa;
  --smart-checkbox--color-unchecked--hover: #b6c1ff;
  --smart-checkbox--color-checked: #8a9cff;
  --smart-checkbox--color-checked--hover: #b6c1ff;
  --smart-checkbox--label--color: #e6e8f0;
}

.gallery-filter-search {
  --smart-input--color: #e6e8f0;
  --smart-input--bg-color: rgba(255, 255, 255, 0.06);
  --smart-input--border-color: #575e68;
  --smart-input--border-color--focus: #8a9cff;
  --smart-input--placeholder--color: #808daa;
  --smart-input--border-radius: 8px;
}

.gallery-filter-clear-button {
  --smart-button--height: 40px;
  --smart-button--border-radius: 8px;
  --smart-button--title--font-size: clamp(0.9rem, 2vh, 1rem);
  --smart-button--title--color: #e6e8f0;
  --smart-button--title--color--hover: #b6c1ff;
  --smart-button--bg: rgba(255, 255, 255, 0.06);
  --smart-button--bg--hover: rgba(138, 156, 255, 0.15);
  --smart-button--bg--loading: rgba(255, 255, 255, 0.06);
  --smart-button--border-color: #575e68;
  --smart-button--border-color--hover: #8a9cff;
  --smart-button--spinner--color: #8a9cff;
}

.gallery-filter-label {
  color: #e6e8f0;
  font-size: clamp(0.9rem, 2vh, 1rem);
}

.gallery-filter-partition {
  height: 1px;
  background: rgba(255, 255, 255, 0.15);
  margin: 6px 0;
}
</style>
