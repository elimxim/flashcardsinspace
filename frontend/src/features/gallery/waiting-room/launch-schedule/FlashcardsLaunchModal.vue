<template>
  <Modal
    title="Ready for liftoff?"
    :visible="flashcardsLaunchOpen"
    :exit-button="flight?.cancelButton"
  >
    <FlashcardsFlight
      ref="flight"
      v-slot="{ progress }"
      note="will leave the Waiting Room for Stage 1"
      hint="A one-way trip: they won't come back"
      slide-text="Slide to launch"
      slide-icon="fa-solid fa-rocket"
      :count="count"
      :on-confirm="onConfirm"
      :fly="() => launchPad?.launch()"
      @close="flashcardsLaunchOpen = false"
    >
      <LaunchingCards ref="launchPad" :progress="progress" />
    </FlashcardsFlight>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import FlashcardsFlight from '@/features/gallery/FlashcardsFlight.vue'
import LaunchingCards from '@/shared/ui/animations/LaunchingCards.vue'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { ref } from 'vue'

defineProps<{
  count: number
  // resolves to whether the flashcards were moved
  onConfirm: () => Promise<boolean>
}>()

const { flashcardsLaunchOpen } = storeToRefs(useGalleryToggleStore())

const flight = ref<InstanceType<typeof FlashcardsFlight>>()
const launchPad = ref<InstanceType<typeof LaunchingCards>>()
</script>
