<template>
  <div class="flashcard-set-list">
    <FlashcardSetCard
      v-for="set in flashcardSets"
      :key="set.id"
      :set="set"
      :active="set.id === selectedSetIdCookie"
      :loading="resolvedLoading"
      @click="selectFlashcardSet(set.id)"
    />
    <FlashcardSetCard
      @click="toggleStore.toggleFlashcardSetCreation()"
      @pointerenter="hoverNewSet($event, true)"
      @pointerleave="hoverNewSet($event, false)"
    />
  </div>
</template>

<script setup lang="ts">
import FlashcardSetCard from '@/features/control-panel/sidebar/FlashcardSetCard.vue'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { loadFlashcardSetExtras } from '@/features/flashcards/flashcard-stores-loading.ts'
import { onMounted } from 'vue'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'

import { selectedSetIdCookie } from '@/features/flashcards/cookies-ref.ts'

const props = defineProps<{
  onFlashcardSetChanged: (setId: number) => Promise<boolean>
}>()

const emit = defineEmits<{ newSetHovered: [hovered: boolean] }>()

const toggleStore = useFlashcardToggleStore()
const { flashcardSets } = storeToRefs(useFlashcardSetStore())

const { resolvedLoading, startLoading, stopLoading } = useDeferredLoading()

async function selectFlashcardSet(setId: number) {
  try {
    startLoading()
    selectedSetIdCookie.value = setId
    await props.onFlashcardSetChanged(setId)
  } finally {
    await stopLoading()
  }
}

// a mouse only: a tap leaves no pointer behind to take the hover away
function hoverNewSet(event: PointerEvent, hovered: boolean) {
  if (event.pointerType === 'mouse') emit('newSetHovered', hovered)
}

onMounted(async () => {
  await loadFlashcardSetExtras()
})
</script>

<style scoped>
.flashcard-set-list {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 1rem;
}
</style>
