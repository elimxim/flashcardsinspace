<template>
  <div class="waiting-room">
    <WaitingRoomSidebar
      ref="sidebar"
      v-model:filter="filter"
      v-model:expanded="waitingRoomSidebarExpandedCookie"
      v-model:zoom="waitingRoomZoomCookie"
      style="z-index: 200"
      :counts="counts"
      :has-selection="selectedIds.length > 0"
      :count="targetIds.length"
      :on-start-review="startReview"
      :on-move-to-s1="moveToS1"
    />
    <div class="waiting-room-main">
      <ControlBar :title="title" shadow>
        <template #left>
          <AwesomeButton
            icon="fa-solid fa-sliders"
            class="control-bar-button"
            tooltip="Filters"
            tooltip-position="bottom-right"
            :on-click="sidebar?.toggle"
            :hidden="waitingRoomSidebarExpandedCookie && !isSidebarOverlay"
            :disabled="waitingRoomSidebarExpandedCookie && !isSidebarOverlay"
          />
        </template>
        <template #right>
          <AwesomeButton
            ref="exitButton"
            icon="fa-solid fa-circle-xmark"
            class="control-bar-button"
            tooltip="Leave the waiting room"
            tooltip-position="bottom-left"
            :on-click="exit"
          />
        </template>
      </ControlBar>
      <FlashcardsViewer
        ref="viewer"
        v-model:filter="filter"
        v-model:selected-ids="selectedIds"
        v-model:zoom="waitingRoomZoomCookie"
        :flashcards="waitingFlashcards"
        empty-text="No flashcards are waiting"
        :groupable="false"
        :showSortBadges="false"
        :default-sort="DEFAULT_SORT"
        :sort-keys="SORT_KEYS"
        :selection-actions="SELECTION_ACTIONS"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import ControlBar from '@/components/ControlBar.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
import WaitingRoomSidebar from '@/components/waiting-room/WaitingRoomSidebar.vue'
import FlashcardsViewer from '@/components/gallery/FlashcardsViewer.vue'
import { type SelectionActionKey } from '@/components/gallery/GallerySelectionActions.vue'
import { useFlashcardStore } from '@/stores/flashcard-store.ts'
import { useChronoStore } from '@/stores/chrono-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { waitingRoomSidebarExpandedCookie, waitingRoomZoomCookie } from '@/utils/cookies-ref.ts'
import { routeNames } from '@/router'
import { isUnknownFlashcard, ReviewSessionType } from '@/core-logic/review-logic.ts'
import { type GallerySort, type GallerySortKey } from '@/utils/gallery-sort.ts'
import {
  type GalleryFilter,
  countGalleryFilter,
  emptyGalleryFilter,
  isEmptyGalleryFilter,
  useGalleryFilterContext,
} from '@/utils/gallery-filter.ts'

const DEFAULT_SORT: GallerySort = { key: 'alphabetical', direction: 'asc' }
const SORT_KEYS: GallerySortKey[] = ['alphabetical', 'created']
const SELECTION_ACTIONS: SelectionActionKey[] = ['move-to-s1', 'review', 'remove']

const router = useRouter()

const { flashcardSet, flashcards } = storeToRefs(useFlashcardStore())
const { currDay } = storeToRefs(useChronoStore())

const waitingFlashcards = computed(() =>
  flashcards.value.filter((flashcard) => isUnknownFlashcard(flashcard, currDay.value)),
)

const filter = ref<GalleryFilter>(emptyGalleryFilter())

const selectedIds = ref<number[]>([])

watch(selectedIds, (ids) => {
  if (ids.length === 0 && filter.value.selected) {
    filter.value = { ...filter.value, selected: false }
  }
})

const sidebar = ref<InstanceType<typeof WaitingRoomSidebar>>()
const isSidebarOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const viewer = ref<InstanceType<typeof FlashcardsViewer>>()

const title = computed(() => flashcardSet.value?.name ?? '')

const filterContext = useGalleryFilterContext(() => selectedIds.value)
const counts = computed(() =>
  countGalleryFilter(waitingFlashcards.value, filter.value, filterContext.value),
)

const targetIds = computed(() =>
  selectedIds.value.length > 0 ? selectedIds.value : (viewer.value?.visibleIds ?? []),
)

async function startReview() {
  if (targetIds.value.length === 0) return
  const allWaiting = selectedIds.value.length === 0 && isEmptyGalleryFilter(filter.value)
  await router.push({
    name: routeNames.review,
    query: {
      sessionType: allWaiting ? ReviewSessionType.UNKNOWN : ReviewSessionType.SELECTED,
      flashcardIds: allWaiting ? undefined : targetIds.value.join(','),
      returnTo: routeNames.waitingRoom,
    },
  })
}

async function moveToS1() {
  // TODO: move the flashcards in targetIds to Stage 1
}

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
.waiting-room {
  flex: 1;
  align-self: stretch;
  display: flex;
  flex-direction: row;
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
}

.waiting-room-main {
  flex: 1;
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}
</style>
