<template>
  <Modal title="Ready for liftoff?" :visible="flashcardsLaunchOpen" :exit-button="cancelButton">
    <div class="modal-main-area">
      <span class="flashcards-launch-note">
        <strong>{{ countText }}</strong> will leave the Waiting Room for Stage 1
      </span>
      <LaunchingCards
        ref="launchPad"
        class="flashcards-launch-animation"
        :progress="slideProgress"
      />
      <div class="flashcards-launch-controls">
        <span class="flashcards-launch-one-way"> A one-way trip: they won't come back </span>
        <SlideToConfirm
          v-model:progress="slideProgress"
          class="flashcards-launch-slider"
          text="Slide to launch"
          icon="fa-solid fa-rocket"
          :disabled="shownCount === 0"
          :on-confirm="confirm"
        />
        <SmartButton
          ref="cancelButton"
          class="flashcards-launch-cancel"
          text="Not now"
          :on-click="close"
          auto-blur
        />
      </div>
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import SlideToConfirm from '@/shared/ui/buttons/SlideToConfirm.vue'
import LaunchingCards from '@/shared/ui/animations/LaunchingCards.vue'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref } from 'vue'

const props = defineProps<{
  count: number
  // resolves to whether the flashcards were moved
  onConfirm: () => Promise<boolean>
}>()

const toggleStore = useGalleryToggleStore()
const { flashcardsLaunchOpen } = storeToRefs(toggleStore)

const cancelButton = ref<InstanceType<typeof SmartButton>>()
const slideProgress = ref(0)
const launchPad = ref<InstanceType<typeof LaunchingCards>>()
// kept for the flight, as the moved flashcards are no longer counted
const launchingCount = ref<number>()

const shownCount = computed(() => launchingCount.value ?? props.count)
const countText = computed(() =>
  shownCount.value === 1 ? '1 flashcard' : `${shownCount.value} flashcards`,
)

function close() {
  if (flashcardsLaunchOpen.value) {
    toggleStore.toggleFlashcardsLaunch()
    slideProgress.value = 0
    launchingCount.value = undefined
  }
}

async function confirm() {
  launchingCount.value = props.count
  if (await props.onConfirm()) {
    await launchPad.value?.launch()
    close()
  } else {
    launchingCount.value = undefined
  }
}
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: start;
  gap: 28px;
  min-height: 0;
}

.flashcards-launch-note {
  color: #2f3340;
  font-size: 1.1rem;
  line-height: 1.4;
  text-wrap: balance;
  text-align: center;
}

.flashcards-launch-animation {
  flex: 1;
  width: 100%;
  min-height: 0;
}

.flashcards-launch-one-way {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6b6f7b;
  font-size: 0.9rem;
}

.flashcards-launch-controls {
  width: min(340px, 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

.flashcards-launch-slider {
  --slide-to-confirm--height: 60px;
  --slide-to-confirm--padding: 5px;
  --slide-to-confirm--text--font-size: 17px;
  width: 100%;
}

.flashcards-launch-cancel {
  --smart-button--width: fit-content;
  --smart-button--min-width: 140px;
  --smart-button--height: 44px;
  --smart-button--padding: 0 24px;
  --smart-button--border-radius: 999px;
  --smart-button--border-color: #dde2ef;
  --smart-button--border-color--hover: #9dcee2;
  --smart-button--title--font-size: 15px;
  --smart-button--title--color: #6b6f7b;
  --smart-button--title--color--hover: #1368aa;
  --smart-button--bg: transparent;
  --smart-button--bg--hover: rgba(19, 104, 170, 0.08);
  --smart-button--bg--loading: transparent;
}
</style>
