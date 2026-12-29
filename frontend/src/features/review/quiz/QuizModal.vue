<template>
  <Modal
    title="Quiz Settings"
    :visible="quizOpen"
    :exit-button="cancelButton"
    :enter-button="startButton"
  >
    <div class="modal-main-area">
      <NoteParagraph>
        Practice flashcards from selected stages. Missed cards repeat each round until you know them
        all. Doing this will help those tough cards stick better into your long-term memory.
      </NoteParagraph>
      <div v-if="latestUncompletedSession && showBanner" class="quiz-banner">
        <div class="quiz-banner-text">You have an uncompleted quiz session</div>
        <div class="quiz-banner-exit">
          <AwesomeButton icon="fa-solid fa-xmark" label="Dismiss" :on-click="hideBanner" />
        </div>
        <div class="quiz-banner-button">
          <SmartButton text="Continue" :on-click="start" fill-height fill-width auto-blur />
        </div>
      </div>
      <div class="modal-main-area--inner">
        <div class="quiz-stage-grid">
          <div class="quiz-stage-grid-row">
            <div class="quiz-stage-toggle">
              <Toggle v-model="includeWaitingRoom" size="L" track-length="S">
                <span class="quiz-toggle-label">
                  {{ specialStages.WAITING_ROOM.displayName }}
                </span>
              </Toggle>
            </div>
            <div class="quiz-stage-flashcard-count">
              {{ waitingRoomCount }}
            </div>
          </div>
          <div class="quiz-stage-grid-row">
            <div class="quiz-stage-toggle">
              <Toggle v-model="includeAttempted" size="L" track-length="S">
                <span class="quiz-toggle-label">
                  {{ specialStages.ATTEMPTED.displayName }}
                </span>
              </Toggle>
            </div>
            <div class="quiz-stage-flashcard-count">
              {{ attemptedCount }}
            </div>
          </div>
          <div class="quiz-stage-grid-row">
            <div class="quiz-stage-toggle">
              <Toggle v-model="includeOuterSpace" size="L" track-length="S">
                <span class="quiz-toggle-label">
                  {{ specialStages.OUTER_SPACE.displayName }}
                </span>
              </Toggle>
            </div>
            <div class="quiz-stage-flashcard-count">
              {{ outerSpaceCount }}
            </div>
          </div>
        </div>
        <div class="quiz-reversed-area">
          <div class="modal-partition" />
          <Toggle
            :model-value="reversed"
            class="quiz-reversed"
            size="L"
            track-length="S"
            @update:model-value="toggleReversed"
          >
            <span class="quiz-toggle-label">Reversed</span>
          </Toggle>
        </div>
      </div>
      <div class="modal-control-buttons">
        <ThemedButton ref="cancelButton" variant="off" text="Cancel" :on-click="exit" auto-blur />
        <CounterButton
          ref="startButton"
          variant="calm"
          text="Start"
          :count="reviewCount"
          :on-click="startNew"
          :disabled="reviewCount <= 0"
          auto-blur
        />
      </div>
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import NoteParagraph from '@/shared/ui/hints/NoteParagraph.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import CounterButton from '@/shared/ui/buttons/CounterButton.vue'
import Toggle from '@/shared/ui/inputs/Toggle.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import { useReviewToggleStore } from '@/features/review/review-toggle-store.ts'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, ref, watch } from 'vue'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { useReverseMode } from '@/features/review/reverse-mode.ts'
import { getActualLatestUncompletedQuizSession } from '@/features/review/quiz/quiz.ts'
import { QuizReviewSession } from '@/features/review/review-model.ts'
import { countFlashcards } from '@/features/flashcards/flashcard-due.ts'

const router = useRouter()
const toggleStore = useReviewToggleStore()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()

const { quizOpen } = storeToRefs(toggleStore)
const { flashcardSet } = storeToRefs(flashcardStore)
const { flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const { reversed, toggle: toggleReversed } = useReverseMode(ReviewSessionType.QUIZ)

const includeWaitingRoom = ref(false)
const includeAttempted = ref(false)
const includeOuterSpace = ref(false)

const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const startButton = ref<InstanceType<typeof CounterButton>>()

const reviewStages = (): string[] => {
  const stages = []
  if (includeWaitingRoom.value) {
    stages.push(specialStages.WAITING_ROOM.name)
  }
  if (includeAttempted.value) {
    stages.push(specialStages.ATTEMPTED.name)
  }
  if (includeOuterSpace.value) {
    stages.push(specialStages.OUTER_SPACE.name)
  }
  return stages
}

const waitingRoomCount = computed(() =>
  countFlashcards(flashcards.value, specialStages.WAITING_ROOM, currDay.value),
)
const attemptedCount = computed(() =>
  countFlashcards(flashcards.value, specialStages.ATTEMPTED, currDay.value),
)
const outerSpaceCount = computed(() =>
  countFlashcards(flashcards.value, specialStages.OUTER_SPACE, currDay.value),
)

const reviewCount = computed(() => {
  let count = 0
  if (includeWaitingRoom.value) {
    count += waitingRoomCount.value
  }
  if (includeAttempted.value) {
    count += attemptedCount.value
  }
  if (includeOuterSpace.value) {
    count += outerSpaceCount.value
  }
  return count
})

const latestUncompletedSession = ref<QuizReviewSession | undefined>()
const showBanner = ref(true)

function resetState() {
  includeWaitingRoom.value = false
  includeAttempted.value = false
  includeOuterSpace.value = false
}

function exit() {
  toggleStore.toggleQuiz()
  resetState()
}

function startNew() {
  start(true)
}

function start(fresh: boolean = false) {
  router.push({
    name: routeNames.review,
    query: {
      sessionType: ReviewSessionType.QUIZ,
      sessionId: fresh ? undefined : latestUncompletedSession.value?.id,
      stages: fresh ? reviewStages() : latestUncompletedSession.value?.metadata?.stages,
      reversed: reversed.value ? 'true' : undefined,
    },
  })
  exit()
}

function hideBanner() {
  showBanner.value = false
}

watch(flashcardSet, async (newVal, oldValue) => {
  if (newVal && !oldValue && newVal !== oldValue) {
    latestUncompletedSession.value = await getActualLatestUncompletedQuizSession(
      newVal,
      flashcards.value,
    )
  }
})

onMounted(async () => {
  if (flashcardSet.value) {
    latestUncompletedSession.value = await getActualLatestUncompletedQuizSession(
      flashcardSet.value,
      flashcards.value,
    )
  }
})
</script>

<style scoped>
.modal-main-area {
  --note-paragraph--bg-color: #236bbc;
  --note-paragraph--border-radius: 6px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
}

.modal-main-area--inner {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}

.quiz-stage-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.quiz-stage-grid-row {
  grid-column: span 2;
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 4px;
  transition: border-color 0.2s ease-in-out;
}

.quiz-stage-toggle {
  flex: 1;
  font-size: 1rem;
}

.quiz-stage-flashcard-count {
  font-size: 0.85rem;
  font-weight: 600;
  color: rgba(13, 18, 74, 0.6);
  background: rgb(225, 228, 240);
  border-radius: 3px;
  padding: 2px;
  width: 40px;
  text-align: center;
}

.quiz-banner {
  display: grid;
  grid-template-columns: 1fr auto;
  grid-template-rows: auto auto;
  align-items: center;
  gap: 4px;
  background: #4098f6;
  border-radius: 6px;
  padding: 6px;
}

.quiz-banner-text {
  font-size: 0.9rem;
  line-height: 1.4;
  color: #373737;
  text-align: center;
}

.quiz-banner-button {
  grid-column: 1 / -1;
  width: 100%;
  height: 100%;
  --smart-button--bg: transparent;
  --smart-button--border-color: #236bbc;
  --smart-button--border-width: 2px;
  --smart-button--border-radius: 6px;
  --smart-button--bg--hover: #236bbc;
  --smart-button--padding: 4px;
  padding: 4px;
}

.quiz-banner-exit {
  align-self: flex-start;
  --awesome-button--icon--size: 1rem;
  --awesome-button--icon--color: #9bcdff;
  --awesome-button--icon--color--hover: #cfe9fb;
}

.quiz-reversed-area {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.quiz-reversed {
  align-self: flex-start;
  padding: 4px;
}

.modal-partition {
  height: 1px;
  background: rgba(47, 51, 64, 0.2);
}

.quiz-toggle-label {
  font-size: 1rem;
  color: #45454a;
  line-height: 1.5;
  display: inline-block;
  vertical-align: middle;
  text-wrap: nowrap;
}
</style>
