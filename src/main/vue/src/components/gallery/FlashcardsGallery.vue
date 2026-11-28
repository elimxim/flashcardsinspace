<template>
  <div class="gallery">
    <GalleryFilterSideBar
      ref="sidebar"
      v-model:filter="filter"
      v-model:expanded="gallerySidebarExpandedCookie"
      v-model:zoom="galleryZoomCookie"
      style="z-index: 200"
      :counts="counts"
      :selected-count="selectedIds.length"
      :today-due-count="todayDueCount"
      :tomorrow-due-count="tomorrowDueCount"
      :picture-count="pictureCount"
      :audio-count="audioCount"
    />
    <div class="gallery-main">
      <ControlBar :title="title" shadow>
        <template #left>
          <AwesomeButton
            icon="fa-solid fa-sliders"
            class="control-bar-button"
            tooltip="Filters"
            tooltip-position="bottom-right"
            :on-click="sidebar?.toggle"
            :hidden="gallerySidebarExpandedCookie && !isSidebarOverlay"
            :disabled="gallerySidebarExpandedCookie && !isSidebarOverlay"
          />
        </template>
        <template #right>
          <AwesomeButton
            ref="exitButton"
            icon="fa-solid fa-circle-xmark"
            class="control-bar-button"
            tooltip="Leave the gallery"
            tooltip-position="bottom-left"
            :on-click="exit"
          />
        </template>
      </ControlBar>
      <FlashcardsViewer
        v-model:filter="filter"
        v-model:selected-ids="selectedIds"
        v-model:zoom="galleryZoomCookie"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import ControlBar from '@/components/ControlBar.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import GalleryFilterSideBar from '@/components/gallery/GalleryFilterSideBar.vue'
import FlashcardsViewer, {
  type GalleryFilter,
  emptyGalleryFilter,
} from '@/components/gallery/FlashcardsViewer.vue'
import { useFlashcardStore } from '@/stores/flashcard-store.ts'
import { useChronoStore } from '@/stores/chrono-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { usePictureStore } from '@/stores/picture-store.ts'
import { useAudioStore } from '@/stores/audio-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { gallerySidebarExpandedCookie, galleryZoomCookie } from '@/utils/cookies-ref.ts'
import { routeNames } from '@/router'
import { type Chronoday } from '@/model/chrono.ts'
import { flashcardStageOn, isFlashcardDue } from '@/core-logic/review-logic.ts'
import { nextChronoday } from '@/core-logic/chrono-logic.ts'

const router = useRouter()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()
const pictureStore = usePictureStore()
const audioStore = useAudioStore()

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)
const { currDay, chronodays } = storeToRefs(chronoStore)

const filter = ref<GalleryFilter>(emptyGalleryFilter())

const selectedIds = ref<number[]>([])

// the Selected toggle disappears with the selection, so it mustn't stay on unseen
watch(selectedIds, (ids) => {
  if (ids.length === 0 && filter.value.selected) {
    filter.value = { ...filter.value, selected: false }
  }
})

const sidebar = ref<InstanceType<typeof GalleryFilterSideBar>>()
const isSidebarOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const title = computed(() => flashcardSet.value?.name ?? '')

const counts = computed(() => {
  const counts = new Map<string, number>()
  flashcards.value.forEach((flashcard) => {
    const name = flashcardStageOn(flashcard, currDay.value).name
    counts.set(name, (counts.get(name) ?? 0) + 1)
  })
  return counts
})

function dueCount(day: Chronoday | undefined): number {
  return day ? flashcards.value.filter((flashcard) => isFlashcardDue(flashcard, day)).length : 0
}

const todayDueCount = computed(() => dueCount(currDay.value))
const tomorrowDueCount = computed(() => dueCount(nextChronoday(chronodays.value, currDay.value)))

const pictureCount = computed(
  () => flashcards.value.filter((flashcard) => pictureStore.hasPicture(flashcard.id)).length,
)
const audioCount = computed(
  () => flashcards.value.filter((flashcard) => audioStore.hasAudio(flashcard.id)).length,
)

async function exit() {
  await router.push({ name: routeNames.controlPanel })
}

const exitButton = ref<InstanceType<typeof AwesomeButton>>()
const toggleStore = useToggleStore()

function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'Escape' || toggleStore.isAnyModalOpen()) return
  event.stopPropagation()
  exitButton.value?.press()
}

onMounted(() => {
  document.addEventListener('keydown', onKeydown)
})

onUnmounted(() => {
  document.removeEventListener('keydown', onKeydown)
})
</script>

<style scoped>
.gallery {
  flex: 1;
  align-self: stretch;
  display: flex;
  flex-direction: row;
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
}

.gallery-main {
  flex: 1;
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}
</style>
