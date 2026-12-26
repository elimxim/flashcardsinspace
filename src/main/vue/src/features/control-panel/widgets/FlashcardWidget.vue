<template>
  <div class="flashcard-widget">
    <AwesomeButton
      icon="fa-solid fa-rectangle-list"
      class="cp-widget"
      :disabled="!flashcardSet"
      :on-click="toggleStore.toggleFlashcardCreation"
      await-tap-animation
      fill-space
    >
      <template #below>
        <div class="cp-text">Add<br/> flashcard</div>
      </template>
    </AwesomeButton>
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { storeToRefs } from 'pinia'

const toggleStore = useFlashcardToggleStore()
const flashcardStore = useFlashcardStore()

const { flashcardSet } = storeToRefs(flashcardStore)
</script>

<style scoped>
.flashcard-widget {
  position: relative;
  width: 100%;
  height: 100%;
}
</style>
