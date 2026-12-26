<template>
  <Sidebar ref="sidebar" v-model:expanded="controlPanelSidebarExpandedCookie" title="FLASHCARD SETS">
    <template #left>
      <AwesomeButton
        icon="fa-solid fa-plus"
        class="control-bar-button"
        tooltip="Create New Flashcard Set"
        tooltip-position="bottom-right"
        :on-click="toggleStore.toggleFlashcardSetCreation"
      />
    </template>
    <DeferredLoading :wait-for="flashcardSetListAwaitCond">
      <FlashcardSetList
        :on-flashcard-set-changed="onFlashcardSetChanged"
        @new-set-hovered="emit('newSetHovered', $event)"
      />
      <template #fallback>
        <FlashcardSetListSkeleton />
      </template>
    </DeferredLoading>
  </Sidebar>
</template>

<script setup lang="ts">
import Sidebar from '@/shared/ui/layout/Sidebar.vue'
import DeferredLoading from '@/shared/ui/loading/DeferredLoading.vue'
import FlashcardSetList from '@/features/control-panel/sidebar/FlashcardSetList.vue'
import FlashcardSetListSkeleton from '@/features/control-panel/sidebar/FlashcardSetListSkeleton.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { computed, ref } from 'vue'
import { waitUntilStoreLoaded } from '@/shared/pinia/wait-until-store-loaded.ts'
import { controlPanelSidebarExpandedCookie } from '@/features/control-panel/cookies-ref.ts'

defineProps<{
  onFlashcardSetChanged: (setId: number) => Promise<boolean>
}>()

const emit = defineEmits<{ newSetHovered: [hovered: boolean] }>()

const toggleStore = useFlashcardToggleStore()
const languageStore = useLanguageStore()
const flashcardSetStore = useFlashcardSetStore()

const sidebar = ref<InstanceType<typeof Sidebar>>()
const isOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const flashcardSetListAwaitCond = () =>
  Promise.all([waitUntilStoreLoaded(languageStore), waitUntilStoreLoaded(flashcardSetStore)])

function toggle() {
  sidebar.value?.toggle()
}

defineExpose({
  toggle,
  isOverlay,
})
</script>
