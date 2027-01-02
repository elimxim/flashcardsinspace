<template>
  <Modal
    title="Ready for landing?"
    :visible="flashcardsLandingOpen"
    :exit-button="flight?.cancelButton"
  >
    <FlashcardsFlight
      ref="flight"
      v-slot="{ progress }"
      note="will leave Outer Space for the Waiting Room"
      hint="The journey to Outer Space starts over"
      slide-text="Slide to land"
      slide-icon="fa-solid fa-rotate-left"
      :count="count"
      :on-confirm="onConfirm"
      :fly="() => tower?.land()"
      @close="flashcardsLandingOpen = false"
    >
      <LandingCard ref="tower" :progress="progress" />
    </FlashcardsFlight>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import FlashcardsFlight from '@/features/gallery/FlashcardsFlight.vue'
import LandingCard from '@/shared/ui/animations/LandingCard.vue'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { ref } from 'vue'

defineProps<{
  count: number
  // resolves to whether the flashcards were moved
  onConfirm: () => Promise<boolean>
}>()

const { flashcardsLandingOpen } = storeToRefs(useGalleryToggleStore())

const flight = ref<InstanceType<typeof FlashcardsFlight>>()
const tower = ref<InstanceType<typeof LandingCard>>()
</script>
