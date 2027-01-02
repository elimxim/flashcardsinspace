<template>
  <div class="flight">
    <span class="flight-note">
      <strong>{{ countText }}</strong> {{ note }}
    </span>
    <div class="flight-animation">
      <slot :progress="slideProgress" />
    </div>
    <div class="flight-controls">
      <span class="flight-hint">{{ hint }}</span>
      <SlideToConfirm
        v-model:progress="slideProgress"
        class="flight-slider"
        :text="slideText"
        :icon="slideIcon"
        :disabled="shownCount === 0"
        :on-confirm="confirm"
      />
      <SmartButton
        ref="cancelButton"
        class="flight-cancel"
        text="Not now"
        :disabled="saving"
        :on-click="() => emit('close')"
        auto-blur
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import SlideToConfirm from '@/shared/ui/buttons/SlideToConfirm.vue'
import { computed, ref } from 'vue'

const props = defineProps<{
  note: string
  hint: string
  slideText: string
  slideIcon: string
  count: number
  // resolves to whether the flashcards were moved
  onConfirm: () => Promise<boolean>
  // plays the rest of the animation once they are
  fly: () => Promise<void> | undefined
}>()

const emit = defineEmits<{
  close: []
}>()

const cancelButton = ref<InstanceType<typeof SmartButton>>()
const slideProgress = ref(0)
const saving = ref(false)
const flyingCount = ref<number>()

const shownCount = computed(() => flyingCount.value ?? props.count)
const countText = computed(() =>
  shownCount.value === 1 ? '1 flashcard' : `${shownCount.value} flashcards`,
)

async function confirm() {
  flyingCount.value = props.count
  saving.value = true
  let moved = false
  try {
    moved = await props.onConfirm()
  } finally {
    saving.value = false
    if (!moved) flyingCount.value = undefined
  }
  if (!moved) return

  await props.fly()
  emit('close')
}

defineExpose({ cancelButton })
</script>

<style scoped>
.flight {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: start;
  gap: 28px;
  min-height: 0;
}

.flight-note {
  color: #2f3340;
  font-size: 1.1rem;
  line-height: 1.4;
  text-wrap: balance;
  text-align: center;
}

.flight-animation {
  flex: 1;
  width: 100%;
  min-height: 0;
}

.flight-hint {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6b6f7b;
  font-size: 0.9rem;
}

.flight-controls {
  width: min(340px, 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

.flight-slider {
  --slide-to-confirm--height: 60px;
  --slide-to-confirm--padding: 5px;
  --slide-to-confirm--text--font-size: 17px;
  width: 100%;
}

.flight-cancel {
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
