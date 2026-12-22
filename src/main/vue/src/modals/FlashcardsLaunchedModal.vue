<template>
  <Modal
    :visible="flashcardsLaunchedOpen"
    :exit-button="notNowButton"
    :enter-button="reloadButton"
    offer
  >
    <div class="modal-main-area">
      <p class="launched-offer-text">
        Your launch schedule just moved flashcards to Stage 1. Reload to see them where they are
        now.
      </p>
    </div>
    <div class="modal-control-buttons">
      <ThemedButton ref="notNowButton" variant="off" text="Not now" :on-click="dismiss" auto-blur />
      <ThemedButton ref="reloadButton" variant="calm" text="Reload" :on-click="reload" auto-blur />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/components/common/Modal.vue'
import NoteParagraph from '@/components/common/NoteParagraph.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import { useFlashcardStore } from '@/stores/flashcard-store.ts'
import { useLaunchedFlashcardsStore } from '@/stores/launched-flashcards-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { loadStoresForFlashcardSetId } from '@/utils/store-loading.ts'
import { storeToRefs } from 'pinia'
import { ref } from 'vue'

const toggleStore = useToggleStore()
const launchedStore = useLaunchedFlashcardsStore()
const flashcardStore = useFlashcardStore()
const { flashcardsLaunchedOpen } = storeToRefs(toggleStore)

const notNowButton = ref<InstanceType<typeof ThemedButton>>()
const reloadButton = ref<InstanceType<typeof ThemedButton>>()

// asks again only for a later launch
function dismiss() {
  launchedStore.dismiss()
  flashcardsLaunchedOpen.value = false
}

// the reload starts the check again from the fresh data
async function reload() {
  const setId = flashcardStore.flashcardSet?.id
  if (setId !== undefined) await loadStoresForFlashcardSetId(setId, true)
  launchedStore.dismiss()
  flashcardsLaunchedOpen.value = false
}
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}

.launched-offer-text {
  margin: 0;
  max-width: 240px;
  text-wrap: balance;
}
</style>
