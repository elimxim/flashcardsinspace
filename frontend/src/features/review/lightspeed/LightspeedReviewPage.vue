<template>
  <div
    :class="['page', 'page--bg--light', 'flex-column', 'flex-center', 'scroll-none', 'touch-none']"
  >
    <ControlBar
      style="z-index: 10"
      :title="flashcardSetName"
      :center-title-padding="100"
      center-title
    >
      <template #left>
        <div class="review-mode">
          <font-awesome-icon :icon="reviewIcons.get(ReviewSessionType.LIGHTSPEED)!!" />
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
              :session-type="ReviewSessionType.LIGHTSPEED"
              :reversed="reversed"
              :can-slide-left="!noOneAvailable"
              :can-slide-right="!noOneAvailable"
              :on-slide-left="stageDown"
              :on-slide-right="stageUp"
              swipe-left-text="Don't know"
              swipe-right-text="Know"
            />
            <div v-if="UXConfig.showNavButtons" class="review-nav">
              <ThemedButton
                text="Don't know"
                class="decision-button"
                variant="danger"
                :disabled="noOneAvailable"
                :hidden="noOneAvailable"
                :on-click="spaceDeck?.slideLeft"
                auto-blur
                rounded
              />
              <ThemedButton
                text="Know"
                class="decision-button"
                variant="safe"
                :disabled="noOneAvailable"
                :hidden="noOneAvailable"
                :on-click="spaceDeck?.slideRight"
                auto-blur
                rounded
              />
            </div>
          </div>
          <template #overlay>
            <LightspeedSummary
              :completed="noOneAvailable"
              :correct="correctCount"
              :incorrect="incorrectCount"
              :total="flashcardsTotal"
              :elapsed-time="elapsedTime"
              :on-back="continueReview"
              :on-finish="finishReviewAndLeave"
            />
          </template>
        </SlideUpOverlay>
      </template>
    </div>
  </div>
  <SpaceToast />
</template>

<script setup lang="ts">
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import Progressbar from '@/shared/ui/gauges/Progressbar.vue'
import ReviewUnavailable from '@/features/review/ReviewUnavailable.vue'
import SpaceDeck from '@/features/review/SpaceDeck.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import SpaceToast from '@/shared/ui/toasts/SpaceToast.vue'
import SlideUpOverlay from '@/shared/ui/overlays/SlideUpOverlay.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { usePageHidden } from '@/features/review/page-hidden.ts'
import { storeToRefs } from 'pinia'
import { nextStage, prevStage, Stage } from '@/features/flashcards/flashcard-stages.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { reviewIcons, ReviewSessionType } from '@/features/review/review-session.ts'
import { routeNames } from '@/router/route-names.ts'
import { onBeforeRouteLeave, useRouter } from 'vue-router'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { FlashcardReview } from '@/features/review/review-model.ts'
import { loadStoresForFlashcardSetId } from '@/features/flashcards/flashcard-stores-loading.ts'
import { sendChronoBulkUpdateRequest } from '@/features/flashcards/chrono/chrono-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import {
  chronodayStatuses,
  chronodayStatusesToCompleteDay,
  chronodayStatusesToProgressDay,
} from '@/features/flashcards/chrono/chrono-logic.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { destroyReviewStore, useReviewStore } from '@/features/review/review-store.ts'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'
import { UXConfig } from '@/shared/ui/ux-config.ts'
import { useRunOnce } from '@/features/review/run-once.ts'
import { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { createReviewSessionAttendant } from '@/features/review/review-session-attendant.ts'
import { createProgressSync } from '@/features/review/flashcard-progress-sync.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import LightspeedSummary from '@/features/review/lightspeed/LightspeedSummary.vue'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { createReviewQueue } from '@/features/review/review-queue.ts'
import { loadSelectedSetIdFromCookies } from '@/features/flashcards/cookies.ts'

withDefaults(
  defineProps<{
    sessionId?: number
    stages: Stage[]
    reversed?: boolean
  }>(),
  {
    sessionId: undefined,
    reversed: false,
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

const sessionAttendant = createReviewSessionAttendant(
  ReviewSessionType.LIGHTSPEED,
  flashcardSet,
  currDay,
)
const { elapsedTime } = sessionAttendant

const progressSync = createProgressSync<FlashcardReview>({
  send: saveReviews,
  onFailed: (error) =>
    toaster.bakeError(userApiErrors.FLASHCARD__PROGRESSION_FAILED, errorResponseData(error)),
})

const reviewStore = useReviewStore(ReviewSessionType.LIGHTSPEED, flashcardSet)

const {
  reviewQueue,
  flashcardsTotal,
  currFlashcard,
  flashcardsRemaining,
  flashcardsSeen,
  progress,
  noOneAvailable,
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

const correctCount = ref(0)
const incorrectCount = ref(0)

let dayInProgressMarking: Promise<void> | undefined

async function startReview() {
  Log.log(LogTag.LOGIC, `Starting review: ${ReviewSessionType.LIGHTSPEED}`)
  try {
    sessionAttendant.clear()
    startLoading()
    sessionFailed.value = false
    reviewStore.$reset()
    correctCount.value = 0
    incorrectCount.value = 0
    if (!flashcardStore.loaded) {
      Log.log(LogTag.LOGIC, 'Flashcard set is not loaded, loading...')
      const selectedSetId = loadSelectedSetIdFromCookies()
      if (selectedSetId) {
        await loadStoresForFlashcardSetId(selectedSetId)
      } else {
        Log.log(LogTag.LOGIC, 'Flashcard set not found in cookies')
      }
    }
    reviewStore.loadState(createReviewQueue(flashcards.value, currDay.value))

    if (reviewQueue.value.remaining() === 0) {
      Log.log(LogTag.LOGIC, "Can't start review - no flashcards remaining")
    } else {
      await sessionAttendant.create()
      if (!sessionAttendant.sessionId.value) {
        sessionFailed.value = true
        return
      }
      await reviewStore.nextFlashcard()
      Log.log(LogTag.LOGIC, `Flashcards TOTAL: ${flashcardsTotal.value}`)
    }
  } finally {
    await stopLoading()
  }
  spaceDeck.value?.setDeckReady()
}

async function finishReview() {
  Log.log(LogTag.LOGIC, `Finishing review: ${ReviewSessionType.LIGHTSPEED}`)
  if (reviewStarting.value) await startReviewOnce()
  if (sessionFailed.value) return
  const progressSaved = await progressSync.flush()
  await sessionAttendant.flush({ all: true })
  await dayInProgressMarking
  if (progressSaved && flashcardSet.value && noOneAvailable.value) {
    await markDaysAsCompleted(flashcardSet.value, currDay.value)
  }
  Log.log(LogTag.LOGIC, `Finished review: ${ReviewSessionType.LIGHTSPEED}`)
}

async function finishReviewAndLeave() {
  await finishReviewOnce()
  await router.push({ name: routeNames.controlPanel })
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

async function stageDown() {
  if (!currFlashcard.value) return
  enqueueAnswer(currFlashcard.value, prevStage(currFlashcard.value.stage))
  incorrectCount.value++
  await getNextOrRequestFinish()
}

async function stageUp() {
  if (!currFlashcard.value) return
  enqueueAnswer(currFlashcard.value, nextStage(currFlashcard.value.stage))
  correctCount.value++
  await getNextOrRequestFinish()
}

function enqueueAnswer(flashcard: Flashcard, toStage: Stage) {
  progressSync.enqueue({
    flashcardId: flashcard.id,
    reviewDate: currDay.value.chronodate,
    fromStage: flashcard.stage,
    toStage: toStage.name,
  })
}

async function getNextOrRequestFinish() {
  if (!(await reviewStore.nextFlashcard())) {
    void finishReviewOnce()
  }
}

async function saveReviews(reviews: FlashcardReview[]) {
  const saved = await sessionAttendant.update(reviews)
  saved.forEach((flashcard) => {
    flashcardStore.changeFlashcard(flashcard)
    sessionAttendant.track(flashcard.id)
  })
  if (flashcardSet.value) {
    dayInProgressMarking ??= markDaysAsInProgress(flashcardSet.value, currDay.value)
  }
}

function warnAboutUnsavedProgress(event: BeforeUnloadEvent) {
  if (progressSync.pendingCount.value === 0) return
  event.preventDefault()
}

async function markDaysAs(
  flashcardSetId: number,
  currDay: Chronoday,
  status: string,
  acceptedStatuses: Set<string>,
) {
  if (!acceptedStatuses.has(currDay.status)) return
  if (currDay.status === status) return

  await sendChronoBulkUpdateRequest(flashcardSetId, status, [currDay])
    .then((response) => {
      chronoStore.updateDays(response.data.chronodays)
      chronoStore.updateDayStreak(response.data.dayStreak)
    })
    .catch((error) => {
      Log.error(
        LogTag.LOGIC,
        `Failed to mark days as ${status} for FlashcardSet.id=${flashcardSetId}`,
        error.response?.data,
      )
      toaster.bakeError(userApiErrors.SCHEDULE__UPDATING_FAILED, error.response?.data)
    })
}

async function markDaysAsInProgress(flashcardSet: FlashcardSet, currDay: Chronoday) {
  await markDaysAs(
    flashcardSet.id,
    currDay,
    chronodayStatuses.IN_PROGRESS,
    chronodayStatusesToProgressDay,
  )
}

async function markDaysAsCompleted(flashcardSet: FlashcardSet, currDay: Chronoday) {
  await markDaysAs(
    flashcardSet.id,
    currDay,
    chronodayStatuses.COMPLETED,
    chronodayStatusesToCompleteDay,
  )
}

onMounted(async () => {
  window.addEventListener('beforeunload', warnAboutUnsavedProgress)
  await startReviewOnce()
  document.addEventListener('keydown', handleKeydown)
})

onBeforeRouteLeave(async () => {
  await finishReviewOnce()
})

onUnmounted(async () => {
  window.removeEventListener('beforeunload', warnAboutUnsavedProgress)
  await finishReviewOnce()
  sessionAttendant.clear()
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
