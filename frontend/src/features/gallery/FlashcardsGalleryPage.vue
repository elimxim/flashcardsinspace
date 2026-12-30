<template>
  <div :class="['page', 'page--bg--light', 'flex-row']">
    <FlashcardsGallery />
  </div>
</template>

<script setup lang="ts">
import FlashcardsGallery from '@/features/gallery/FlashcardsGallery.vue'
import { onMounted } from 'vue'
import { useFlashcardSetLoading } from '@/features/gallery/flashcard-set-loading.ts'

const flashcardSetLoading = useFlashcardSetLoading()

onMounted(async () => {
  await flashcardSetLoading.loadCurrFlashcardSet()
})
</script>
