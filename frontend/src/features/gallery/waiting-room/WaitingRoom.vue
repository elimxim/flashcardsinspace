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
      :on-launch-flashcards="toggleStore.toggleFlashcardsLaunch"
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
        v-model:sort-settings="waitingRoomSortSettingsCookie"
        :flashcards="waitingFlashcards"
        empty-text="No flashcards are waiting"
        :groupable="false"
        :show-sort-badges="false"
        :default-sort="DEFAULT_SORT"
        :sort-keys="SORT_KEYS"
        :selection-actions="SELECTION_ACTIONS"
      />
    </div>
    <FlashcardsLaunchModal :count="targetIds.length" :on-confirm="moveToS1" />
    <LaunchScheduleModal />
  </div>
</template>

<script setup lang="ts">
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import WaitingRoomSidebar from '@/features/gallery/waiting-room/WaitingRoomSidebar.vue'
import FlashcardsViewer from '@/features/gallery/FlashcardsViewer.vue'
import FlashcardsLaunchModal from '@/features/gallery/waiting-room/launch-schedule/FlashcardsLaunchModal.vue'
import LaunchScheduleModal from '@/features/gallery/waiting-room/launch-schedule/LaunchScheduleModal.vue'
import { type SelectionActionKey } from '@/features/gallery/GallerySelectionActions.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { moveFlashcardsToS1 } from '@/features/flashcards/flashcard-operations.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { type GallerySort, type GallerySortKey } from '@/features/gallery/sort/gallery-sort.ts'
import {
  type GalleryFilter,
  countGalleryFilter,
  emptyGalleryFilter,
  isEmptyGalleryFilter,
  useGalleryFilterContext,
} from '@/features/gallery/gallery-filter.ts'
import {
  waitingRoomSidebarExpandedCookie,
  waitingRoomSortSettingsCookie,
  waitingRoomZoomCookie,
} from '@/features/gallery/waiting-room/cookies-ref.ts'
import { loadLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-loading.ts'

const DEFAULT_SORT: GallerySort = { key: 'alphabetical', direction: 'asc' }
const SORT_KEYS: GallerySortKey[] = ['alphabetical', 'created']
const SELECTION_ACTIONS: SelectionActionKey[] = ['move-to-s1', 'review', 'remove']

const router = useRouter()
const toaster = useSpaceToaster()
const toggleStore = useGalleryToggleStore()
const overlayStore = useOverlayStore()

const { flashcardSet, flashcards, flashcardMap } = storeToRefs(useFlashcardStore())

watch(
  () => flashcardSet.value?.id,
  async (setId) => {
    if (setId) await loadLaunchScheduleStore(setId)
  },
  { immediate: true },
)

const waitingFlashcards = computed(() =>
  flashcards.value.filter((flashcard) => flashcard.stage === specialStages.WAITING_ROOM.name),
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
      sessionType: allWaiting ? ReviewSessionType.WAITING_ROOM : ReviewSessionType.SELECTED,
      flashcardIds: allWaiting ? undefined : targetIds.value.join(','),
      returnTo: routeNames.waitingRoom,
    },
  })
}

// whether the flashcards were moved
async function moveToS1(): Promise<boolean> {
  const setId = flashcardSet.value?.id
  const moving = targetIds.value
    .map((id) => flashcardMap.value.get(id))
    .filter((flashcard): flashcard is Flashcard => flashcard !== undefined)

  if (setId === undefined || moving.length === 0) return false

  let launchedCount: number
  try {
    launchedCount = (await moveFlashcardsToS1(setId, moving)).length
  } catch (error) {
    toaster.bakeError(userApiErrors.FLASHCARD__MOVING_FAILED, errorResponseData(error))
    return false
  }

  const movedIds = new Set(moving.map((flashcard) => flashcard.id))
  selectedIds.value = selectedIds.value.filter((id) => !movedIds.has(id))
  const countText = launchedCount === 1 ? '1 flashcard' : `${launchedCount} flashcards`
  toaster.bakeSuccess(
    'Success',
    launchedCount > 0 ? `${countText} moved to Stage 1` : 'Already in Stage 1',
    200,
  )
  return true
}

async function exit() {
  await router.push({ name: routeNames.controlPanel })
}

const exitButton = ref<InstanceType<typeof AwesomeButton>>()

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
