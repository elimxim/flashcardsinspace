<template>
  <div :class="['page', 'page--bg--light', 'flex-row']">
    <FlashcardSetListSidebar
      ref="sidebar"
      style="z-index: 200"
      :on-flashcard-set-changed="onFlashcardSetChanged"
      @new-set-hovered="newSetHovered = $event"
    />
    <div class="control-panel-layout">
      <ControlBar :title="flashcardSetName" shadow>
        <template #left>
          <AwesomeButton
            icon="fa-solid fa-bars"
            label="Flashcard sets"
            class="control-bar-button"
            :on-click="sidebar?.toggle"
            :hidden="controlPanelSidebarExpandedCookie && !isSidebarOverlay"
            :disabled="controlPanelSidebarExpandedCookie && !isSidebarOverlay"
          />
        </template>
        <template #right>
          <AwesomeButton
            icon="fa-solid fa-gear"
            class="control-bar-button"
            tooltip="Edit Flashcard Set"
            tooltip-position="bottom-left"
            :on-click="openFlashcardSetSettings"
            :disabled="!flashcardSet"
          />
        </template>
      </ControlBar>
      <div
        class="control-panel-content scrollbar-hidden"
        :class="{ 'control-panel-content--padding': flashcardSet }"
      >
        <KineticRingSpinner v-if="resolvedLoading" />
        <template v-else-if="!loadingStarted">
          <WidgetBoard
            v-if="flashcardSet"
            :show-info-bar="controlPanelSidebarExpandedCookie && !isSidebarOverlay"
          />
          <OrbitScene
            v-else
            :lit="newSetHovered"
            @launch="toggleStore.toggleFlashcardSetCreationInPlace()"
          />
        </template>
      </div>
    </div>
  </div>
  <FlashcardSetSettingsModal @removed="onFlashcardSetRemoved" />
  <FlashcardSetCreationModal />
  <FlashcardCreationModal />
  <CalendarModal />
  <QuizModal />
  <FlashcardSetUploadModal />
</template>

<script setup lang="ts">
import FlashcardSetListSidebar from '@/features/control-panel/sidebar/FlashcardSetListSidebar.vue'
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import OrbitScene from '@/features/control-panel/orbit/OrbitScene.vue'
import WidgetBoard from '@/features/control-panel/WidgetBoard.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import FlashcardSetSettingsModal from '@/features/flashcards/set-editor/FlashcardSetSettingsModal.vue'
import FlashcardSetCreationModal from '@/features/flashcards/set-editor/FlashcardSetCreationModal.vue'
import FlashcardCreationModal from '@/features/flashcards/card-editor/FlashcardCreationModal.vue'
import CalendarModal from '@/features/calendar/CalendarModal.vue'
import QuizModal from '@/features/review/quiz/QuizModal.vue'
import FlashcardSetUploadModal from '@/features/flashcards/file/FlashcardSetUploadModal.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, ref, watch } from 'vue'
import {
  getCurrFlashcardSet,
  loadFlashcardSetStore,
  loadStoresForCurrFlashcardSet,
} from '@/features/flashcards/flashcard-stores-loading.ts'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { removeReversedReviewsCookie } from '@/features/review/cookies.ts'
import { controlPanelSidebarExpandedCookie } from '@/features/control-panel/cookies-ref.ts'

const flashcardSetStore = useFlashcardSetStore()
const flashcardStore = useFlashcardStore()
const toggleStore = useFlashcardToggleStore()

const { flashcardSet } = storeToRefs(flashcardStore)

const { loadingStarted, resolvedLoading, startLoading, stopLoading, resetLoading } =
  useDeferredLoading()

const flashcardSetName = ref('')
const newSetHovered = ref(false)

const sidebar = ref<InstanceType<typeof FlashcardSetListSidebar>>()
const isSidebarOverlay = computed(() => sidebar.value?.isOverlay ?? false)

function openFlashcardSetSettings() {
  if (flashcardSet.value) {
    toggleStore.toggleFlashcardSetSettings()
  }
}

async function onFlashcardSetChanged(setId: number): Promise<boolean> {
  Log.log(LogTag.DEBUG, `onFlashcardSetChanged: ${setId}`)
  return await openCurrFlashcardSet()
}

async function onFlashcardSetRemoved(setId: number) {
  removeReversedReviewsCookie(setId)
  await openCurrFlashcardSet()
}

async function openCurrFlashcardSet(): Promise<boolean> {
  try {
    flashcardSetName.value = getCurrFlashcardSet()?.name ?? ''
    resetLoading()
    startLoading()
    return await loadStoresForCurrFlashcardSet()
  } finally {
    flashcardSetName.value = flashcardSet.value?.name ?? ''
    await stopLoading()
  }
}

watch(flashcardSet, (newVal) => {
  if (newVal) {
    flashcardSetName.value = newVal.name
  } else if (flashcardSetStore.isNoFlashcardSets) {
    flashcardSetName.value = ''
  }
})

onMounted(async () => {
  try {
    startLoading()
    await loadFlashcardSetStore().then((loaded) => {
      if (loaded) {
        return loadStoresForCurrFlashcardSet()
      }
    })
  } finally {
    flashcardSetName.value = flashcardSet.value?.name ?? ''
    await stopLoading()
  }
})
</script>

<style scoped>
.control-panel-layout {
  flex: 1;
  position: relative;
  display: flex;
  flex-direction: column;
  width: 100%;
}

.control-panel-content {
  flex: 1;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0;
  overflow-y: auto;
  overflow-x: hidden;
  overscroll-behavior: contain;
}

.control-panel-content--padding {
  padding: 14px 10px 10px 10px;
}
</style>
