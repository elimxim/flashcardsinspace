<template>
  <div class="gallery">
    <GalleryFilterSidebar
      ref="sidebar"
      v-model:filter="filter"
      v-model:expanded="gallerySidebarExpandedCookie"
      v-model:zoom="galleryZoomCookie"
      style="z-index: 200"
      :counts="counts"
      :has-selection="selectedIds.length > 0"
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
        v-model:sort-settings="gallerySortSettingsCookie"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import GalleryFilterSidebar from '@/features/gallery/sidebar/GalleryFilterSidebar.vue'
import FlashcardsViewer from '@/features/gallery/FlashcardsViewer.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import {
  type GalleryFilter,
  countGalleryFilter,
  emptyGalleryFilter,
  useGalleryFilterContext,
} from '@/features/gallery/gallery-filter.ts'
import {
  gallerySidebarExpandedCookie,
  gallerySortSettingsCookie,
  galleryZoomCookie,
} from '@/features/gallery/cookies-ref.ts'

const router = useRouter()
const flashcardStore = useFlashcardStore()

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)

const filter = ref<GalleryFilter>(emptyGalleryFilter())

const selectedIds = ref<number[]>([])

// the Selected toggle disappears with the selection, so it mustn't stay on unseen
watch(selectedIds, (ids) => {
  if (ids.length === 0 && filter.value.selected) {
    filter.value = { ...filter.value, selected: false }
  }
})

const sidebar = ref<InstanceType<typeof GalleryFilterSidebar>>()
const isSidebarOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const title = computed(() => flashcardSet.value?.name ?? '')

const filterContext = useGalleryFilterContext(() => selectedIds.value)
const counts = computed(() =>
  countGalleryFilter(flashcards.value, filter.value, filterContext.value),
)

async function exit() {
  await router.push({ name: routeNames.controlPanel })
}

const exitButton = ref<InstanceType<typeof AwesomeButton>>()
const overlayStore = useOverlayStore()

function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'Escape' || overlayStore.isAnyOpen()) return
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
