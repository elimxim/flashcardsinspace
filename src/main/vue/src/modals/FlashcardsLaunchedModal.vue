<template>
  <Modal
    title="Liftoff!"
    size="S"
    :visible="flashcardsLaunchedOpen"
    :exit-button="notNowButton"
    :enter-button="reloadButton"
    :from-origin="false"
  >
    <div class="modal-main-area">
      <p class="launched-text">
        Your launch schedule moved <strong>{{ countText }}</strong> to Stage 1. Reload to see them.
      </p>
      <LaunchingCards class="launched-animation" playing />
    </div>
    <div class="modal-control-buttons">
      <ThemedButton ref="notNowButton" variant="off" text="Not now" :on-click="dismiss" auto-blur />
      <ThemedButton ref="reloadButton" variant="calm" text="Reload" :on-click="reload" auto-blur />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/components/common/Modal.vue'
import LaunchingCards from '@/components/common/animations/LaunchingCards.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import { useLaunchedFlashcardsStore } from '@/stores/launched-flashcards-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { loadStoresForFlashcardSetId } from '@/utils/store-loading.ts'
import { storeToRefs } from 'pinia'
import { computed, ref } from 'vue'

const toggleStore = useToggleStore()
const launchedStore = useLaunchedFlashcardsStore()
const { flashcardsLaunchedOpen } = storeToRefs(toggleStore)

const countText = computed(() => {
  const count = launchedStore.launchedCount
  if (!count) return 'flashcards'
  return count === 1 ? '1 flashcard' : `${count} flashcards`
})

const notNowButton = ref<InstanceType<typeof ThemedButton>>()
const reloadButton = ref<InstanceType<typeof ThemedButton>>()

// asks again only for a later launch
function dismiss() {
  launchedStore.dismiss()
  flashcardsLaunchedOpen.value = false
}

// the reload starts the check again from the fresh data
async function reload() {
  const setId = launchedStore.setId
  if (setId !== undefined) {
    const success = await loadStoresForFlashcardSetId(setId, true)
    if (!success) return
  }
  flashcardsLaunchedOpen.value = false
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

.launched-animation {
  flex: 1 1 200px;
  min-height: 0;
}

.launched-text {
  margin: 0;
  color: #2f3340;
  line-height: 1.4;
  text-align: center;
  text-wrap: balance;
}
</style>
