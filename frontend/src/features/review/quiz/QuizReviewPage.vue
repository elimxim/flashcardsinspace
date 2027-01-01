<template>
  <div
    :class="['page', 'page--bg--light', 'flex-column', 'flex-center', 'scroll-none', 'touch-none']"
  >
    <ControlBar
      style="z-index: 10"
      :title="flashcardSetName"
      :center-title-padding="40"
      center-title
    >
      <template #left>
        <div class="review-mode">
          <font-awesome-icon :icon="reviewIcons.get(ReviewSessionType.QUIZ)!!" />
        </div>
      </template>
      <template #right>
        <AwesomeButton
          icon="fa-solid fa-circle-xmark"
          class="control-bar-button"
          tooltip="Finish review and leave"
          tooltip-position="bottom-left"
          :on-click="requestExit"
        />
      </template>
    </ControlBar>
    <div class="review-layout">
      <KineticRingSpinner v-if="resolvedLoading" :ring-size="240" />
      <ReviewUnavailable v-else-if="sessionFailed" />
      <template v-else-if="!loadingStarted">
        <div class="review-progressbar">
          <Progressbar :progress="progress" height="16px" glide />
        </div>
        <div class="review-info">
          <div class="cp-count-box cp-count-box--big">
            {{ flashcardsSeen }}
          </div>
          <div class="cp-count-box cp-count-box--big">
            {{ flashcardsRemaining }}
          </div>
        </div>
        <SlideUpOverlay :visible="summaryVisible">
          <div class="review-body">
            <SpaceDeck
              ref="spaceDeck"
              :session-type="ReviewSessionType.QUIZ"
              :reversed="reversed"
              :can-slide-left="!noOneAvailable"
              :can-slide-right="!noOneAvailable"
              :on-slide-left="() => quizAnswer(false)"
              :on-slide-right="() => quizAnswer(true)"
              swipe-left-text="Don't know"
              swipe-right-text="Know"
              @removed="finishRoundIfEmpty"
            />
            <div v-if="UXConfig.showNavButtons" class="review-nav">
              <ThemedButton
                class="decision-button"
                variant="danger"
                text="Don't know"
                :disabled="noOneAvailable"
                :hidden="noOneAvailable"
                :on-click="spaceDeck?.slideLeft"
                auto-blur
                rounded
              />
              <ThemedButton
                class="decision-button"
                variant="safe"
                text="Know"
                :disabled="noOneAvailable"
                :hidden="noOneAvailable"
                :on-click="spaceDeck?.slideRight"
                auto-blur
                rounded
              />
            </div>
          </div>
          <template #overlay>
            <QuizSummary
              :elapsed-time="elapsedTime"
              :elapsed-total-time="elapsedPreviousTime + elapsedTime"
              :round="quizRound"
              :overall-correct="quizOverallCorrect"
              :overall-incorrect="quizOverallIncorrect"
              :round-total="flashcardsTotal"
              :round-remaining="flashcardsRemaining"
              :round-incorrect="incorrectFlashcards.length"
              :on-next-round="startNextQuizRound"
              :on-back="continueReview"
              :on-finish="finishReviewAndLeave"
            />
          </template>
        </SlideUpOverlay>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import Progressbar from '@/shared/ui/gauges/Progressbar.vue'
import ReviewUnavailable from '@/features/review/ReviewUnavailable.vue'
import SpaceDeck from '@/features/review/SpaceDeck.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import QuizSummary from '@/features/review/quiz/QuizSummary.vue'
import SlideUpOverlay from '@/shared/ui/overlays/SlideUpOverlay.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { usePageHidden } from '@/features/review/page-hidden.ts'
import { storeToRefs } from 'pinia'
import { Stage } from '@/features/flashcards/flashcard-stages.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { reviewIcons, ReviewSessionType } from '@/features/review/review-session.ts'
import { routeNames } from '@/router/route-names.ts'
import { onBeforeRouteLeave, useRouter } from 'vue-router'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { loadStoresForFlashcardSetId } from '@/features/flashcards/flashcard-stores-loading.ts'
import { sendReviewSessionChildCreateRequest } from '@/features/review/review-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { destroyReviewStore, useReviewStore } from '@/features/review/review-store.ts'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'
import { UXConfig } from '@/shared/ui/ux-config.ts'
import { useRunOnce } from '@/features/review/run-once.ts'
import { createReviewSessionAttendant } from '@/features/review/review-session-attendant.ts'
import { createProgressSync } from '@/features/review/flashcard-progress-sync.ts'
import { FlashcardReview, QuizMetadata, ReviewSession } from '@/features/review/review-model.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { readQuizSession } from '@/features/review/quiz/quiz.ts'
import {
  createReviewQueueForFlashcards,
  createReviewQueueForStages,
  MonoStageReviewQueue,
} from '@/features/review/review-queue.ts'
import { loadSelectedSetIdFromCookies } from '@/features/flashcards/cookies.ts'

const props = withDefaults(
  defineProps<{
    sessionId?: number
    stages: Stage[]
    reversed?: boolean
    flashcardIds?: number[]
    returnTo?: string
  }>(),
  {
    sessionId: undefined,
    reversed: false,
    flashcardIds: () => [],
    returnTo: undefined,
  },
)

const router = useRouter()
const toaster = useSpaceToaster()
const overlayStore = useOverlayStore()
const chronoStore = useChronoStore()
const flashcardStore = useFlashcardStore()

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const { loadingStarted, resolvedLoading, startLoading, stopLoading } = useDeferredLoading()

const sessionAttendant = createReviewSessionAttendant(ReviewSessionType.QUIZ, flashcardSet, currDay)

const { elapsedTime } = sessionAttendant

const progressSync = createProgressSync<FlashcardReview & { metadata: QuizMetadata }>({
  send: async (batch) => {
    const metadata = withTotalTime(batch[batch.length - 1].metadata)
    const saved = await sessionAttendant.update(batch, metadata)
    saved.forEach(flashcardStore.changeFlashcard)
  },
  onFailed: (error) =>
    toaster.bakeError(userApiErrors.REVIEW_SESSION__UPDATING_FAILED, errorResponseData(error)),
})

const reviewStore = useReviewStore(ReviewSessionType.QUIZ, flashcardSet)

const {
  reviewQueue,
  flashcardsTotal,
  currFlashcard,
  flashcardsRemaining,
  flashcardsSeen,
  progress,
  noOneAvailable,
  noNextAvailable,
} = storeToRefs(reviewStore)

const { runOnce: startReviewOnce, isPending: reviewStarting } = useRunOnce(startReview)
const { runOnce: finishReviewOnce } = useRunOnce(finishReview)

usePageHidden(() => {
  pauseReview()
  void progressSync.flush()
})

const flashcardSetName = computed(() => flashcardSet.value?.name || '')

const spaceDeck = ref<InstanceType<typeof SpaceDeck>>()

const exitRequested = ref(false)
const sessionFailed = ref(false)
const summaryVisible = computed(() => noOneAvailable.value || exitRequested.value)

// the flashcards can also run out outside the page's own steps (the last one removed in the deck)
watch(noOneAvailable, (noneLeft) => {
  if (noneLeft) sessionAttendant.freeze()
})

const quizRound = ref(1)
const quizOverallCorrect = ref(0)
const quizOverallIncorrect = ref(0)
const elapsedPreviousTime = ref(0)
const incorrectFlashcards = ref<Flashcard[]>([])

let roundFinishing: Promise<void> | undefined

async function startReview() {
  Log.log(LogTag.LOGIC, `Starting review: ${ReviewSessionType.QUIZ}`)
  try {
    startLoading()
    sessionFailed.value = false
    reviewStore.$reset()
    if (!flashcardStore.loaded) {
      Log.log(LogTag.LOGIC, 'Flashcard set is not loaded, loading...')
      const selectedSetId = loadSelectedSetIdFromCookies()
      if (selectedSetId) {
        await loadStoresForFlashcardSetId(selectedSetId)
      } else {
        Log.log(LogTag.LOGIC, 'Flashcard set not found in cookies')
      }
    }
    reviewStore.loadState(
      props.flashcardIds.length > 0
        ? createReviewQueueForFlashcards(flashcards.value, props.flashcardIds)
        : createReviewQueueForStages(flashcards.value, props.stages, currDay.value),
    )

    let resumed = false
    await sessionAttendant.loadOrCreate({
      sessionId: props.sessionId,
      metadata: {
        stages: props.stages.map((v) => v.name),
        currRoundFlashcardIds: reviewQueue.value.remainingFlashcards().map((f) => f.id),
      },
      onboarding: (session) => {
        onboardSession(session)
        resumed = true
      },
    })
    if (!sessionAttendant.sessionId.value) {
      sessionFailed.value = true
      return
    }
    await reviewStore.nextFlashcard()
    if (noOneAvailable.value) sessionAttendant.freeze()
    else if (resumed) pauseReview()

    Log.log(LogTag.LOGIC, `Flashcards TOTAL: ${flashcardsTotal.value}`)
  } finally {
    await stopLoading()
  }
  spaceDeck.value?.setDeckReady()
}

function resetState() {
  exitRequested.value = false
  sessionAttendant.clear()
  reviewStore.$reset()
  incorrectFlashcards.value = []
  quizOverallIncorrect.value = 0
  quizOverallCorrect.value = 0
  elapsedPreviousTime.value = 0
  roundFinishing = undefined
}

async function finishReview() {
  Log.log(LogTag.LOGIC, `Finishing review: ${ReviewSessionType.QUIZ}`)
  if (reviewStarting.value) await startReviewOnce()
  if (sessionFailed.value) return
  await saveAnswers()
  Log.log(LogTag.LOGIC, `Finished review: ${ReviewSessionType.QUIZ}`)
}

async function finishReviewAndLeave() {
  await finishReviewOnce()
  await router.push({ name: props.returnTo ?? routeNames.controlPanel })
}

async function requestExit() {
  if (summaryVisible.value) {
    await finishReviewAndLeave()
  } else {
    pauseReview()
  }
}

function pauseReview() {
  if (summaryVisible.value) return
  exitRequested.value = true
  sessionAttendant.freeze()
}

function continueReview() {
  if (!exitRequested.value) return
  exitRequested.value = false
  sessionAttendant.unfreeze()
}

async function quizAnswer(know: boolean) {
  if (!currFlashcard.value) return

  const flashcard = currFlashcard.value
  sessionAttendant.track(flashcard.id)
  if (know) {
    quizOverallCorrect.value++
  } else {
    quizOverallIncorrect.value++
    incorrectFlashcards.value.push(flashcard)
  }

  const metadata = roundMetadata()
  progressSync.enqueue({
    flashcardId: flashcard.id,
    reviewDate: currDay.value.chronodate,
    fromStage: flashcard.stage,
    toStage: flashcard.stage,
    metadata,
  })
  if (noNextAvailable.value) {
    roundFinishing = finishRound(metadata)
  }

  await reviewStore.nextFlashcard()
}

function roundMetadata(): QuizMetadata {
  return {
    nextRoundFlashcardIds: incorrectFlashcards.value.map((f) => f.id),
    overallCorrectCount: quizOverallCorrect.value,
    overallIncorrectCount: quizOverallIncorrect.value,
  }
}

function finishRoundIfEmpty() {
  if (noOneAvailable.value) roundFinishing = finishRound(roundMetadata())
}

async function finishRound(metadata: QuizMetadata) {
  await progressSync.flush()
  await sessionAttendant.flush({ all: true, metadata: withTotalTime(metadata) })
}

async function saveAnswers() {
  await progressSync.flush()
  await roundFinishing
}

function withTotalTime(metadata: QuizMetadata): QuizMetadata {
  return { ...metadata, elapsedTotalTime: elapsedPreviousTime.value + elapsedTime.value }
}

async function startNextQuizRound() {
  const sessionId = sessionAttendant.sessionId.value

  if (!flashcardSet.value || !sessionId) return
  if (incorrectFlashcards.value.length === 0) {
    Log.error(LogTag.LOGIC, 'Cannot start new round: no flashcards')
    return
  }

  try {
    await saveAnswers()
    const response = await sendReviewSessionChildCreateRequest(flashcardSet.value.id, sessionId, {
      type: ReviewSessionType.QUIZ,
      chronodayId: currDay.value.id,
    })

    Log.log(LogTag.LOGIC, `Child review session ${response.data.id} created, parent: ${sessionId}`)
    await router.replace({
      query: {
        ...router.currentRoute.value.query,
        sessionId: response.data.id,
      },
    })
    resetState()
    onboardSession(response.data)
    sessionAttendant.init(response.data)
    spaceDeck.value?.setDeckReady()
    return reviewStore.nextFlashcard()
  } catch (error) {
    Log.error(LogTag.LOGIC, `Failed to create child review session`, error)
    toaster.bakeError(userApiErrors.QUIZ_SESSION__NEXT_ROUND_FAILED, errorResponseData(error))
  }
}

function onboardSession(session: ReviewSession) {
  const {
    round,
    overallCorrect,
    overallIncorrect,
    elapsedPrevious,
    currRound,
    nextRound,
    forReview,
  } = readQuizSession(session, flashcards.value)

  quizRound.value = round
  quizOverallCorrect.value = overallCorrect
  quizOverallIncorrect.value = overallIncorrect
  elapsedPreviousTime.value = elapsedPrevious
  incorrectFlashcards.value = nextRound

  reviewStore.loadState(new MonoStageReviewQueue(forReview))
  reviewStore.setFlashcardsTotal(currRound.length)

  Log.log(LogTag.LOGIC, `Quiz session ${session.id} onboarded`)
}

onMounted(async () => {
  await startReviewOnce()
  document.addEventListener('keydown', handleKeydown)
})

onBeforeRouteLeave(async () => {
  await finishReviewOnce()
})

onUnmounted(async () => {
  await finishReviewOnce()
  resetState()
  destroyReviewStore(reviewStore)
  document.removeEventListener('keydown', handleKeydown)
})

async function handleKeydown(event: KeyboardEvent) {
  if (overlayStore.isAnyOpen()) return

  if (event.key === 'Escape') {
    event.stopPropagation()
    await requestExit()
  } else if (event.key === 'ArrowLeft') {
    event.stopPropagation()
    if (summaryVisible.value) return
    await spaceDeck?.value?.slideLeft()
  } else if (event.key === 'ArrowRight') {
    event.stopPropagation()
    if (summaryVisible.value) return
    await spaceDeck?.value?.slideRight()
  }
}
</script>

<style scoped>
.review-layout {
  flex: 1;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.review-mode {
  color: rgba(243, 239, 239, 0.7);
  font-size: 18px;
}

.review-info {
  display: flex;
  align-items: start;
  justify-content: space-between;
  width: 100%;
  padding: 2px;
}

.review-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: fit-content;
  gap: 20px;
}

.review-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  height: fit-content;
  gap: 10px;
}

.decision-button {
  --smart-button--width: 130px;
}
</style>
