<template>
  <Modal
    title="Review Selected"
    :visible="selectedReviewOpen"
    :exit-button="cancelButton"
    :enter-button="startButton"
  >
    <div class="modal-main-area">
      <div class="review-choices">
        <button
          v-for="choice in CHOICES"
          :key="choice.type"
          type="button"
          class="review-choice"
          :class="{ 'review-choice--selected': chosen === choice.type }"
          :aria-pressed="chosen === choice.type"
          @click="chosen = choice.type"
          @pointerenter="onPointerEnter($event, choice.type)"
          @pointerleave="hovered = undefined"
          @keydown.enter.stop
        >
          <font-awesome-icon
            v-if="chosen === choice.type"
            icon="fa-solid fa-circle-check"
            class="review-choice-check"
          />
          <span class="review-choice-art">
            <component :is="choice.art" :playing="isPlaying(choice.type)" />
          </span>
          <span class="review-choice-label">
            <span class="review-choice-title">{{ choice.title }}</span>
            <span class="review-choice-text">{{ choice.text }}</span>
          </span>
        </button>
      </div>
      <Toggle v-model="reversed" class="review-reversed" size="L" track-length="S">
        <span class="review-reversed-label">Reversed</span>
      </Toggle>
      <div class="modal-control-buttons">
        <SmartButton
          ref="cancelButton"
          class="off-button"
          text="Cancel"
          :on-click="exit"
          auto-blur
        />
        <SmartButton
          ref="startButton"
          class="calm-button counter-button"
          :on-click="start"
          :disabled="!chosen || flashcards.length === 0"
          auto-blur
        >
          <span class="counter-button--layout">
            <span>Start</span>
            <span class="counter-button--number">{{ flashcards.length }}</span>
          </span>
        </SmartButton>
      </div>
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/components/common/Modal.vue'
import SmartButton from '@/components/common/SmartButton.vue'
import Toggle from '@/components/common/Toggle.vue'
import DealingDeck from '@/components/common/animations/DealingDeck.vue'
import FlippingCard from '@/components/common/animations/FlippingCard.vue'
import { type Flashcard } from '@/model/flashcard.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { useChronoStore } from '@/stores/chrono-store.ts'
import { storeToRefs } from 'pinia'
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router'
import { flashcardStageOn, ReviewSessionType } from '@/core-logic/review-logic.ts'

type ChoiceType = ReviewSessionType.SELECTED | ReviewSessionType.QUIZ

const CHOICES = [
  {
    type: ReviewSessionType.SELECTED,
    title: 'Review',
    text: 'Go through them one by one',
    art: DealingDeck,
  },
  {
    type: ReviewSessionType.QUIZ,
    title: 'Quiz',
    text: 'Missed cards repeat each round until you know them all',
    art: FlippingCard,
  },
] as const

const props = defineProps<{
  flashcards: Flashcard[]
}>()

const router = useRouter()
const toggleStore = useToggleStore()
const { selectedReviewOpen } = storeToRefs(toggleStore)
const { currDay } = storeToRefs(useChronoStore())

const reversed = ref(false)
const chosen = ref<ChoiceType>()
const hovered = ref<ChoiceType>()

const cancelButton = ref<InstanceType<typeof SmartButton>>()
const startButton = ref<InstanceType<typeof SmartButton>>()

function isPlaying(type: ChoiceType): boolean {
  return chosen.value === type || hovered.value === type
}

function onPointerEnter(event: PointerEvent, type: ChoiceType) {
  if (event.pointerType === 'mouse') hovered.value = type
}

function exit() {
  toggleStore.toggleSelectedReview()
  reversed.value = false
  chosen.value = undefined
  hovered.value = undefined
}

function quizStages(): string {
  const stages = new Set(props.flashcards.map((f) => flashcardStageOn(f, currDay.value).name))
  return [...stages].join(',')
}

async function start() {
  const sessionType = chosen.value
  if (!sessionType) return
  const query = {
    sessionType: sessionType,
    stages: sessionType === ReviewSessionType.QUIZ ? quizStages() : undefined,
    flashcardIds: props.flashcards.map((flashcard) => flashcard.id).join(','),
    reversed: reversed.value ? 'true' : undefined,
    returnTo: routeNames.flashcardsGallery,
  }
  exit()
  await router.push({ name: routeNames.review, query: query })
}
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  container: review-modal / inline-size;
}

.modal-control-buttons {
  margin-top: auto;
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.review-reversed {
  align-self: flex-start;
}

.review-reversed-label {
  font-size: 1rem;
  color: #45454a;
  line-height: 1.5;
}

/* the panels take the room the toggle and the buttons leave, as the largest squares that fit */
.review-choices {
  --choices--gap: 14px;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: auto auto;
  justify-content: center;
  align-content: center;
  gap: var(--choices--gap);
  container: review-choices / size;
}

.review-choice {
  --choice--accent: var(--calm-button--bg-color, #0056b3);
  position: relative;
  width: min((100cqw - var(--choices--gap)) / 2, 100cqh);
  height: min((100cqw - var(--choices--gap)) / 2, 100cqh);
  container: review-choice / size;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 10px;
  border: 2px solid #dde2ef;
  border-radius: 16px;
  background: linear-gradient(160deg, #f8f9fd 0%, #eef1fa 100%);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.16);
  color: #2f3340;
  font: inherit;
  cursor: pointer;
  outline: none;
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.review-choice:focus-visible {
  border-color: var(--choice--accent);
}

@media (hover: hover) {
  .review-choice:hover {
    transform: translateY(-2px);
    border-color: var(--choice--accent);
    box-shadow: 0 4px 10px rgba(0, 0, 0, 0.22);
  }
}

.review-choice--selected,
.review-choice--selected:hover,
.review-choice:active {
  transform: translateY(2px) scale(0.97);
  border-color: var(--choice--accent);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
}

.review-choice-check {
  position: absolute;
  top: 8px;
  right: 8px;
  font-size: 22px;
  color: var(--choice--accent);
  background: radial-gradient(circle closest-side, white 85%, transparent 86%);
}

.review-choice-art {
  width: min(62cqw, 100cqh - 92px);
  aspect-ratio: 1;
  flex-shrink: 0;
}

.review-choice-title {
  font-size: 1.15rem;
  font-weight: 600;
}

.review-choice-label {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.review-choice-text {
  min-height: 2.6em;
  color: #6b6f7b;
  font-size: 0.85rem;
  line-height: 1.3;
  text-align: center;
}

/* a small panel drops its description, so the art keeps a readable size */
@container review-choice (max-height: 200px) {
  .review-choice-text {
    display: none;
  }

  .review-choice-art {
    width: min(62cqw, 100cqh - 56px);
  }
}

@container review-modal (max-width: 483px) {
  .review-choices {
    grid-template-columns: auto;
  }

  .review-choice {
    width: min(100cqw, (100cqh - var(--choices--gap)) / 2);
    height: min(100cqw, (100cqh - var(--choices--gap)) / 2);
  }
}

@media (prefers-reduced-motion: reduce) {
  .review-choice {
    transition: none;
  }
}
</style>
