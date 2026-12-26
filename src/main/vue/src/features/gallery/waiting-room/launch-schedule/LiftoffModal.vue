<template>
  <Modal
    title="Liftoff!"
    size="S"
    :visible="liftoffOpen"
    :exit-button="notNowButton"
    :enter-button="reloadButton"
    :from-origin="false"
  >
    <div class="modal-main-area">
      <p class="liftoff-text">
        Your launch schedule moved flashcards to Stage 1. Reload to see them.
      </p>
      <LaunchingCards class="liftoff-animation" playing />
    </div>
    <div class="modal-control-buttons">
      <ThemedButton ref="notNowButton" variant="off" text="Not now" :on-click="dismiss" auto-blur />
      <ThemedButton ref="reloadButton" variant="calm" text="Reload" :on-click="reload" auto-blur />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import LaunchingCards from '@/shared/ui/animations/LaunchingCards.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { loadStoresForFlashcardSetId } from '@/features/flashcards/flashcard-stores-loading.ts'
import { storeToRefs } from 'pinia'
import { ref, watch } from 'vue'

const toggleStore = useGalleryToggleStore()
const flashcardStore = useFlashcardStore()
const { liftoffOpen } = storeToRefs(toggleStore)

// kept for another try: a reload that fails halfway leaves the store without a set
let setId: number | undefined

watch(liftoffOpen, (open) => {
  if (open) setId = flashcardStore.flashcardSet?.id
})

const notNowButton = ref<InstanceType<typeof ThemedButton>>()
const reloadButton = ref<InstanceType<typeof ThemedButton>>()

function dismiss() {
  liftoffOpen.value = false
}

async function reload() {
  if (setId !== undefined) {
    const success = await loadStoresForFlashcardSetId(setId, true)
    if (!success) return
  }
  liftoffOpen.value = false
}
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}

.liftoff-animation {
  flex: 1 1 200px;
  min-height: 0;
}

.liftoff-text {
  margin: 0;
  color: #2f3340;
  line-height: 1.4;
  text-align: center;
  text-wrap: balance;
}
</style>
