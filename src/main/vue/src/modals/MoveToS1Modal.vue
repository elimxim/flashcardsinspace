<template>
  <Modal title="Ready for liftoff?" :visible="moveToS1Open" :exit-button="cancelButton">
    <div class="modal-main-area">
      <span class="move-to-s1-note">
        <strong>{{ countText }}</strong> will leave the Waiting Room for Stage 1
      </span>
      <FlashcardField
        class="move-to-s1-field"
        :progress="launched ? 1 : slideProgress"
        :card-width="18"
        :card-height="26"
        :scatter="0.5"
        direction="vertical"
        hexagonal
      />
      <div class="move-to-s1-launch">
        <span class="move-to-s1-one-way"> A one-way trip: they won't come back </span>
        <SlideToConfirm
          v-model:progress="slideProgress"
          class="move-to-s1-slider"
          text="Slide to launch"
          icon="fa-solid fa-rocket"
          :disabled="count === 0"
          :on-confirm="confirm"
        />
        <SmartButton
          ref="cancelButton"
          class="move-to-s1-cancel"
          text="Not now"
          :on-click="close"
          auto-blur
        />
      </div>
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/components/common/Modal.vue'
import SmartButton from '@/components/common/SmartButton.vue'
import SlideToConfirm from '@/components/common/SlideToConfirm.vue'
import FlashcardField from '@/components/common/animations/FlashcardField.vue'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref, watch } from 'vue'

const props = defineProps<{
  count: number
  onConfirm: () => Promise<void>
}>()

const toggleStore = useToggleStore()
const { moveToS1Open } = storeToRefs(toggleStore)

const cancelButton = ref<InstanceType<typeof SmartButton>>()
const slideProgress = ref(0)
const launched = ref(false)

const countText = computed(() => (props.count === 1 ? '1 flashcard' : `${props.count} flashcards`))

function close() {
  if (moveToS1Open.value) {
    toggleStore.toggleMoveToS1()
    slideProgress.value = 0
    launched.value = false
  }
}

async function confirm() {
  await props.onConfirm()
  launched.value = true
  close()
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

.move-to-s1-note {
  color: #2f3340;
  font-size: 1.1rem;
  line-height: 1.4;
  text-wrap: balance;
  text-align: center;
}

.move-to-s1-field {
  flex: 1;
  width: 90%;
  min-height: 0;
}

.move-to-s1-one-way {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6b6f7b;
  font-size: 0.9rem;
}

.move-to-s1-launch {
  width: min(340px, 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

.move-to-s1-slider {
  --slide-to-confirm--height: 60px;
  --slide-to-confirm--padding: 5px;
  --slide-to-confirm--text--font-size: 17px;
  width: 100%;
}

.move-to-s1-cancel {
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
