<template>
  <div class="viewer">
    <div class="viewer-toolbar">
      <span class="viewer-toolbar-info select-text">{{ infoText }}</span>
      <div class="viewer-toolbar-actions">
        <SmartButton
          class="viewer-button viewer-button--select-all"
          :text="allVisibleSelected ? 'Clear' : 'Select All'"
          :disabled="visibleIds.length === 0"
          :hidden="!selecting"
          :on-click="toggleSelectAll"
          bubble
          clicked
          rounded
          auto-blur
        />
        <SmartButton
          class="viewer-button"
          :text="selecting ? 'Cancel' : 'Select'"
          :clicked="selecting"
          :disabled="!loaded || (!selecting && visibleCount === 0)"
          :on-click="toggleSelecting"
          rounded
          auto-blur
        />
        <GallerySortMenu
          v-model:sort="sort"
          v-model:grouped="grouped"
          v-model:badges="badges"
          inline-target="#gallery-sort-inline"
          :groupable="groupable"
          :sort-keys="sortKeys"
          :default-sort="defaultSort"
          :disabled="!loaded || shownFlashcards.length === 0"
        />
      </div>
    </div>
    <div id="gallery-sort-inline" />
    <FlashcardGrid
      v-model:zoom="zoom"
      :sections="loaded ? sections : []"
      :selected-ids="selectedIds"
      :selecting="selecting"
      :on-tile-click="onTileClick"
      :badge-of="badgeOf"
    >
      <template #empty>
        <KineticRingSpinner v-if="resolvedLoading" class="viewer-spinner" />
        <template v-else-if="!loaded" />
        <div v-else-if="!flashcardSet" class="viewer-empty">No flashcard set selected</div>
        <div v-else-if="shownFlashcards.length === 0" class="viewer-empty">
          {{ emptyText }}
        </div>
        <div v-else class="viewer-empty">
          <span>No flashcards match the filters</span>
          <SmartButton
            class="viewer-button viewer-button--clear-filters"
            text="Clear filters"
            :on-click="clearFilter"
            rounded
            auto-blur
          />
        </div>
      </template>
    </FlashcardGrid>
    <GallerySelectionActions
      v-model:selected-ids="selectedIds"
      :open="selecting"
      :action-keys="selectionActions"
    />
    <ZoomOverlay v-model:open="zoomOpen" :z-index="850">
      <div v-if="zoomedFlashcard" class="viewer-zoomed-card">
        <SpaceCard
          ref="spaceCard"
          :key="zoomedFlashcard.id"
          v-model:auto-play-voice="autoPlayVoice"
          v-model:auto-repeat-voice="autoRepeatVoice"
          :stage="zoomedFlashcard.stage"
          :front-side="zoomedFlashcard.frontSide"
          :back-side="zoomedFlashcard.backSide"
          :front-side-audio="zoomedMedia.frontAudio"
          :back-side-audio="zoomedMedia.backAudio"
          :front-side-picture="zoomedMedia.frontPicture"
          :front-side-picture-loading="zoomedMediaLoading && !!pictureRatio(flashcardSides.FRONT)"
          :front-side-picture-ratio="pictureRatio(flashcardSides.FRONT)"
          :back-side-picture="zoomedMedia.backPicture"
          :back-side-picture-loading="zoomedMediaLoading && !!pictureRatio(flashcardSides.BACK)"
          :back-side-picture-ratio="pictureRatio(flashcardSides.BACK)"
          :viewed-times="zoomedFlashcard.timesReviewed"
          fill-pictures
          :on-edit="openEdit"
        />
      </div>
    </ZoomOverlay>
    <FlashcardEditModal
      v-model:flashcard="editedFlashcard"
      v-model:removed="editedFlashcardRemoved"
      v-model:audio-changed="editedMediaChanged"
      v-model:picture-changed="editedMediaChanged"
    />
  </div>
</template>

<script setup lang="ts">
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import FlashcardGrid, { type FlashcardGridSection } from '@/features/gallery/grid/FlashcardGrid.vue'
import GallerySelectionActions, {
  type SelectionActionKey,
} from '@/features/gallery/GallerySelectionActions.vue'
import GallerySortMenu from '@/features/gallery/sort/GallerySortMenu.vue'
import SpaceCard from '@/features/flashcards/space-card/SpaceCard.vue'
import ZoomOverlay from '@/shared/ui/overlays/ZoomOverlay.vue'
import FlashcardEditModal from '@/features/flashcards/card-editor/FlashcardEditModal.vue'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useFlashcardSetLoading } from '@/features/gallery/flashcard-set-loading.ts'
import { storeToRefs } from 'pinia'
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { allStages } from '@/features/flashcards/flashcard-stages.ts'
import {
  type GalleryFilter,
  emptyGalleryFilter,
  matchesGalleryFilter,
  useGalleryFilterContext,
} from '@/features/gallery/gallery-filter.ts'
import {
  type GallerySort,
  type GallerySortKey,
  gallerySortBadge,
  groupGalleryFlashcards,
  sortGalleryFlashcards,
} from '@/features/gallery/sort/gallery-sort.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import {
  type FlashcardMedia,
  fetchFlashcardMedia,
  NO_MEDIA,
} from '@/features/flashcards/flashcard-media-prefetch.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { usePictureCache } from '@/features/flashcards/picture/picture-cache.ts'
import { usePictureThumbnailStore } from '@/features/flashcards/picture/picture-thumbnail-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { flashcardStageOn } from '@/features/flashcards/flashcard-due.ts'
import { GallerySortSettings } from '@/features/gallery/sort/gallery-sort-settings.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })
const selectedIds = defineModel<number[]>('selectedIds', { required: true })
const zoom = defineModel<number | undefined>('zoom', { required: true })
const sortSettings = defineModel<GallerySortSettings | undefined>('sortSettings', {
  required: true,
})

const props = withDefaults(
  defineProps<{
    /** the flashcards to show; all of the set's when not given */
    flashcards?: Flashcard[]
    /** shown when there are no flashcards to show at all */
    emptyText?: string
    /** groups the flashcards by stage, and offers to turn that off; one untitled section otherwise */
    groupable?: boolean
    showSortBadges?: boolean
    defaultSort?: GallerySort
    /** the sort options offered; all of them when not given */
    sortKeys?: GallerySortKey[]
    /** the actions for the selected flashcards, in this order */
    selectionActions?: SelectionActionKey[]
  }>(),
  {
    flashcards: undefined,
    emptyText: 'This flashcard set has no flashcards yet',
    groupable: true,
    showSortBadges: true,
    defaultSort: undefined,
    sortKeys: undefined,
    selectionActions: undefined,
  },
)

const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()
const pictureStore = usePictureStore()
const toggleStore = useFlashcardToggleStore()

const { flashcardSet, flashcards: setFlashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)
const { flashcardEditOpen } = storeToRefs(toggleStore)
const { resolvedLoading, loaded } = storeToRefs(useFlashcardSetLoading())

const filterContext = useGalleryFilterContext(() => selectedIds.value)

const shownFlashcards = computed(() => props.flashcards ?? setFlashcards.value)

const currentSortSettings = computed<GallerySortSettings>(
  () =>
    sortSettings.value ?? {
      sort: props.defaultSort,
      grouped: props.groupable,
      badges: props.showSortBadges,
    },
)

function sortSetting<K extends keyof GallerySortSettings>(key: K) {
  return computed({
    get: () => currentSortSettings.value[key],
    set: (value: GallerySortSettings[K]) => {
      sortSettings.value = { ...currentSortSettings.value, [key]: value }
    },
  })
}

const sort = sortSetting('sort')
const grouped = sortSetting('grouped')
const badges = sortSetting('badges')

const locale = computed(() => {
  const languageId = flashcardSet.value?.languageId
  return languageId !== undefined ? useLanguageStore().getLanguage(languageId)?.code : undefined
})

const sections = computed<FlashcardGridSection[]>(() => {
  const shown = shownFlashcards.value.filter((f) =>
    matchesGalleryFilter(f, filter.value, filterContext.value),
  )
  if (!grouped.value) {
    if (shown.length === 0) return []
    return [{ key: 'all', flashcards: sortGalleryFlashcards(shown, sort.value, locale.value) }]
  }
  return groupGalleryFlashcards(
    shown,
    (flashcard) => flashcardStageOn(flashcard, currDay.value),
    allStages,
    sort.value,
    locale.value,
  ).map((group) => ({
    key: group.stage.name,
    title: group.stage.displayName,
    flashcards: group.flashcards,
  }))
})

function badgeOf(flashcard: Flashcard) {
  if (!badges.value) return undefined
  return gallerySortBadge(flashcard, sort.value, currDay.value.chronodate)
}

const visibleIds = computed(() =>
  sections.value.flatMap((section) => section.flashcards.map((flashcard) => flashcard.id)),
)

const visibleCount = computed(() => visibleIds.value.length)

const allVisibleSelected = computed(() => {
  if (visibleIds.value.length === 0) return false
  const selected = new Set(selectedIds.value)
  return visibleIds.value.every((id) => selected.has(id))
})

const selecting = ref(false)

const infoText = computed(() => {
  if (!loaded.value) return ''
  if (!selecting.value) {
    const count = visibleCount.value
    if (count === 0) return ''
    return count === 1 ? '1 flashcard' : `${count} flashcards`
  }
  const count = selectedIds.value.length
  return `${count} selected`
})

const spaceCard = ref<InstanceType<typeof SpaceCard>>()
const zoomOpen = ref(false)
const zoomedFlashcard = ref<Flashcard>()
const zoomedMedia = ref<FlashcardMedia>(NO_MEDIA)
const zoomedMediaLoading = ref(false)

let zoomedMediaFlashcardId: number | undefined
let mediaController: AbortController | undefined

const autoPlayVoice = ref(false)
const autoRepeatVoice = ref(false)
const editedFlashcard = ref<Flashcard>()
const editedFlashcardRemoved = ref(false)
const editedMediaChanged = ref(false)

function toggleSelecting() {
  selecting.value = !selecting.value
  if (!selecting.value) {
    selectedIds.value = []
  }
}

function toggleSelectAll() {
  if (allVisibleSelected.value) {
    selectedIds.value = []
  } else {
    const selected = new Set(selectedIds.value)
    selectedIds.value = [
      ...selectedIds.value,
      ...visibleIds.value.filter((id) => !selected.has(id)),
    ]
  }
}

function toggleSelected(id: number) {
  selectedIds.value = selectedIds.value.includes(id)
    ? selectedIds.value.filter((v) => v !== id)
    : [...selectedIds.value, id]
}

function onTileClick(flashcard: Flashcard) {
  if (selecting.value) {
    toggleSelected(flashcard.id)
  } else {
    zoomedFlashcard.value = flashcard
    zoomOpen.value = true
    loadZoomedMedia(flashcard.id)
  }
}

async function loadZoomedMedia(flashcardId: number) {
  mediaController?.abort()
  // refetching the same flashcard keeps showing its current media until the new one arrives
  const refetching = zoomedMediaFlashcardId === flashcardId
  if (!refetching) {
    // the original if it's cached, otherwise the grid's thumbnail until the original arrives
    const frontPicture =
      usePictureCache().getPicture(flashcardId, flashcardSides.FRONT) ??
      usePictureThumbnailStore().getThumbnail(flashcardId, flashcardSides.FRONT) ??
      undefined

    zoomedMedia.value = { ...NO_MEDIA, frontPicture }
    zoomedMediaFlashcardId = undefined
  }
  const setId = flashcardSet.value?.id
  if (!setId) return

  const controller = new AbortController()
  mediaController = controller
  zoomedMediaLoading.value = true
  const media = await fetchFlashcardMedia(setId, flashcardId, controller.signal)
  // the user closed it or opened another flashcard while this was in flight
  if (controller.signal.aborted || zoomedFlashcard.value?.id !== flashcardId) return
  zoomedMediaLoading.value = false

  // a failed fetch keeps the front picture already shown (the thumbnail or the cached original)
  zoomedMedia.value =
    media.error === undefined ? media : { ...media, frontPicture: zoomedMedia.value.frontPicture }

  zoomedMediaFlashcardId = flashcardId

  if (!refetching) {
    await nextTick()
    spaceCard.value?.onCardAnimationComplete()
  }

  if (media.error !== undefined) {
    useSpaceToaster().bakeError(
      userApiErrors.MEDIA__FETCHING_FAILED,
      errorResponseData(media.error),
    )
  }
}

function pictureRatio(side: string): number | undefined {
  if (!zoomedFlashcard.value || !pictureStore.loaded) return undefined
  return pictureStore.getPictureRatio(zoomedFlashcard.value.id, side)
}

// The zoomed flashcard stays open under the edit modal and shows the result
// once the modal closes (or closes too, when the flashcard was removed).
function openEdit() {
  editedFlashcard.value = zoomedFlashcard.value
  toggleStore.toggleFlashcardEdit()
}

watch(zoomOpen, (open) => {
  if (!open) mediaController?.abort()
})

watch(flashcardEditOpen, (open) => {
  if (open) return
  const id = editedFlashcard.value?.id
  const flashcard = id !== undefined ? flashcardStore.flashcardMap.get(id) : undefined
  const mediaChanged = editedMediaChanged.value
  editedFlashcardRemoved.value = false
  editedMediaChanged.value = false
  if (!flashcard) {
    zoomOpen.value = false
    return
  }

  zoomedFlashcard.value = flashcard
  if (mediaChanged) {
    loadZoomedMedia(flashcard.id)
  }
})

function clearFilter() {
  filter.value = emptyGalleryFilter()
}

defineExpose({
  visibleIds,
})

onUnmounted(() => {
  mediaController?.abort()
})
</script>

<style scoped>
.viewer {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.viewer-toolbar {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 12px 6px 12px;
}

.viewer-toolbar-actions {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.viewer-toolbar-info {
  color: #6b6f7b;
  font-size: 0.9rem;
}

.viewer-button {
  --smart-button--title--font-size: 14px;
  --smart-button--width: 80px;
  --smart-button--height: 32px;
  --smart-button--bg: #494a6c;
  --smart-button--bg--hover: #32334a;
  --smart-button--bg--clicked: var(--calm-button--bg-color);
  --smart-button--bg--clicked--hover: var(--calm-button--bg-color--hover);
  --smart-button--bg--disabled: rgba(50, 51, 74, 0.15);
}

.viewer-button--select-all {
  --smart-button--width: 90px;
  --smart-button--bubble--gap: 8px;
}

.viewer-button--clear-filters {
  --smart-button--width: 140px;
}

.viewer-spinner {
  margin: auto;
}

.viewer-empty {
  margin: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: #6b6f7b;
  text-align: center;
}

.viewer-zoomed-card {
  width: clamp(200px, 90vw, 600px);
  height: clamp(290px, 50vh, 450px);
}
</style>
