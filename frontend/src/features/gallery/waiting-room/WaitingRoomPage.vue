<template>
  <div :class="['page', 'page--bg--light', 'flex-row']">
    <WaitingRoom />
  </div>
</template>

<script setup lang="ts">
import WaitingRoom from '@/features/gallery/waiting-room/WaitingRoom.vue'
import { onMounted } from 'vue'
import { useFlashcardSetLoading } from '@/features/gallery/flashcard-set-loading.ts'

const flashcardSetLoading = useFlashcardSetLoading()

onMounted(async () => {
  await flashcardSetLoading.loadCurrFlashcardSet()
})
</script>
