<template>
  <div id="app" class="app">
    <Navbar />
    <router-view />
  </div>
  <SpaceToast />
  <LiftoffModal />
</template>

<script setup lang="ts">
import Navbar from '@/components/Navbar.vue'
import SpaceToast from '@/components/common/SpaceToast.vue'
import LiftoffModal from '@/features/gallery/waiting-room/launch-schedule/LiftoffModal.vue'
import { onMounted } from 'vue'
import { loadLanguageStore } from '@/shared/language/language-store-loading.ts'
import { useLaunchedFlashcardsWatch } from '@/features/gallery/waiting-room/launch-schedule/launched-flashcards-check.ts'

useLaunchedFlashcardsWatch()

onMounted(() => {
  loadLanguageStore()
})
</script>

<style scoped></style>
