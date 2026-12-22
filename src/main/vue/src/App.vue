<template>
  <div id="app" class="app">
    <Navbar />
    <router-view />
  </div>
  <SpaceToast />
  <FlashcardsLaunchedModal />
</template>

<script setup lang="ts">
import Navbar from '@/components/Navbar.vue'
import SpaceToast from '@/components/common/SpaceToast.vue'
import FlashcardsLaunchedModal from '@/modals/FlashcardsLaunchedModal.vue'
import { onMounted } from 'vue'
import { loadLanguageStore } from '@/utils/store-loading.ts'
import { useLaunchedFlashcardsWatch } from '@/utils/launched-flashcards-check.ts'

useLaunchedFlashcardsWatch()

onMounted(() => {
  loadLanguageStore()
})
</script>

<style scoped></style>
