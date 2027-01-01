<template>
  <div
    :class="[
      'page',
      { 'page--bg--light': !reviewMode.isOuterSpace() },
      'flex-column',
      'flex-center',
      'scroll-none',
      'touch-none',
    ]"
  >
    <ControlBar
      style="z-index: 10"
      :title="flashcardSetName"
      :center-title-padding="100"
      center-title
    >
      <template v-if="reviewMode.topic" #left>
        <div class="review-mode">
          <font-awesome-icon :icon="reviewIcons.get(reviewMode.sessionType)!!" />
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
      <Starfield
        v-if="reviewMode.isOuterSpace()"
        :density="120"
        :star-size="1.8"
        twinkle
        vertical-drift="3px"
      />
      <KineticRingSpinner
        v-if="resolvedLoading"
        :ring-size="240"
        :track-color="reviewMode.isOuterSpace() ? 'rgb(28,20,57)' : '#f1f5f9'"
      />
      <ReviewUnavailable v-else-if="sessionFailed" :outer-space="reviewMode.isOuterSpace()" />
      <template v-else-if="!loadingStarted">
        <div
          :class="[
            'review-progressbar',
            { 'review-progressbar--outer-space': reviewMode.isOuterSpace() },
          ]"
        >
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
              :session-type="reviewMode.sessionType"
              :reversed="reversed"
              :can-slide-left="!noPrevAvailable"
              :can-slide-right="!noOneAvailable"
              slide-left-backward
              :on-slide-left="prev"
              :on-slide-right="next"
              swipe-left-text="Prev"
              swipe-right-text="Next"
              @removed="forgetFlashcard"
            />
            <div v-if="UXConfig.showNavButtons" class="review-nav">
              <ThemedButton
                variant="calm"
                text="Prev"
                :disabled="noPrevAvailable"
                :on-click="slideLeft"
                auto-blur
                rounded
              />
              <ThemedButton
                v-if="reviewMode.isOuterSpace()"
                class="decision-button"
                variant="danger"
                text="Move back"
                :disabled="noOneAvailable"
                :hidden="noOneAvailable"
                :on-click="moveBack"
                :hold-time="1.2"
                auto-blur
                rounded
              />
              <ThemedButton
                variant="calm"
                text="Next"
                :disabled="noOneAvailable"
                :on-click="spaceDeck?.slideRight"
                auto-blur
                rounded
              />
            </div>
            <div v-else-if="reviewMode.isOuterSpace()" class="review-nav review-nav--centered">
              <ThemedButton
                class="decision-button"
                variant="danger"
                text="Move back"
                :disabled="noOneAvailable"
                :on-click="moveBack"
                :hold-time="1.2"
                auto-blur
                rounded
              />
            </div>
          </div>
          <template #overlay>
            <SpecialSummary
              :completed="noOneAvailable"
              :outer-space="reviewMode.isOuterSpace()"
              :total="flashcardsTotal"
              :viewed="viewedFlashcardIds.size"
              :elapsed-time="elapsedTime"
              :on-back="canContinue ? continueReview : undefined"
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
import Starfield from '@/shared/ui/cosmos/Starfield.vue'
import SpecialSummary from '@/features/review/special/SpecialSummary.vue'
import SlideUpOverlay from '@/shared/ui/overlays/SlideUpOverlay.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { usePageHidden } from '@/features/review/page-hidden.ts'
import { storeToRefs } from 'pinia'
import { moveFlashcardBack } from '@/features/review/special/flashcard-move-back.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import {
  reviewIcons,
  ReviewMode,
  reviewSessionTypeToSpecialStage,
} from '@/features/review/review-session.ts'
import { routeNames } from '@/router/route-names.ts'
import { onBeforeRouteLeave, useRouter } from 'vue-router'
import { useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'
import { FlashcardReview } from '@/features/review/review-model.ts'
import { loadStoresForFlashcardSetId } from '@/features/flashcards/flashcard-stores-loading.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { destroyReviewStore, useReviewStore } from '@/features/review/review-store.ts'
import { useDeferredLoading } from '@/shared/ui/loading/deferred-loading.ts'
import { UXConfig } from '@/shared/ui/ux-config.ts'
import { useRunOnce } from '@/features/review/run-once.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { createReviewSessionAttendant } from '@/features/review/review-session-attendant.ts'
import { createProgressSync } from '@/features/review/flashcard-progress-sync.ts'
import {
  createReviewQueueForFlashcards,
  createReviewQueueForStages,
} from '@/features/review/review-queue.ts'
import { loadSelectedSetIdFromCookies } from '@/features/flashcards/cookies.ts'

const props = withDefaults(
  defineProps<{
    sessionId?: number
    reviewMode: ReviewMode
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

const { runOnce: startReviewOnce, isPending: reviewStarting } = useRunOnce(startReview)
const { runOnce: finishReviewOnce } = useRunOnce(finishReview)

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const { loadingStarted, resolvedLoading, startLoading, stopLoading } = useDeferredLoading()

const sessionAttendant = createReviewSessionAttendant(
  props.reviewMode.sessionType,
  flashcardSet,
  currDay,
)
const { elapsedTime } = sessionAttendant

const progressSync = createProgressSync<FlashcardReview>({
  send: async (reviews) => {
    const saved = await sessionAttendant.update(reviews)
    saved.forEach(flashcardStore.changeFlashcard)
  },
  onFailed: (error) =>
    toaster.bakeError(userApiErrors.REVIEW_SESSION__UPDATING_FAILED, errorResponseData(error)),
})

const reviewStore = useReviewStore(props.reviewMode.sessionType, flashcardSet)

const {
  reviewQueue,
  flashcardsTotal,
  currFlashcard,
  flashcardsRemaining,
  flashcardsSeen,
  progress,
  noPrevAvailable,
  noOneAvailable,
} = storeToRefs(reviewStore)

usePageHidden(() => {
  pauseReview()
  void progressSync.flush()
})

const flashcardSetName = computed(() => flashcardSet.value?.name || '')

const spaceDeck = ref<InstanceType<typeof SpaceDeck>>()

const exitRequested = ref(false)
const sessionFailed = ref(false)
const summaryVisible = computed(() => noOneAvailable.value || exitRequested.value)

const canContinue = computed(
  () => !noOneAvailable.value || reviewQueue.value.remainingFlashcards().length > 0,
)

// the flashcards can also run out outside the page's own steps (the last one removed in the deck)
watch(noOneAvailable, (noneLeft) => {
  if (noneLeft) sessionAttendant.freeze()
})

const viewedFlashcardIds = ref(new Set<number>())

async function startReview() {
  Log.log(LogTag.LOGIC, `Starting review: ${props.reviewMode.sessionType}`)
  try {
    startLoading()
    sessionFailed.value = false
    reviewStore.$reset()
    viewedFlashcardIds.value = new Set()
    if (!flashcardStore.loaded) {
      Log.log(LogTag.LOGIC, 'Flashcard set is not loaded, loading...')
      const selectedSetId = loadSelectedSetIdFromCookies()
      if (selectedSetId) {
        await loadStoresForFlashcardSetId(selectedSetId)
      } else {
        Log.log(LogTag.LOGIC, 'Flashcard set not found in cookies')
      }
    }
    if (props.reviewMode.isSelected()) {
      reviewStore.loadState(createReviewQueueForFlashcards(flashcards.value, props.flashcardIds))
    } else {
      const stage =
        reviewSessionTypeToSpecialStage(props.reviewMode.sessionType) ?? specialStages.WAITING_ROOM
      reviewStore.loadState(createReviewQueueForStages(flashcards.value, [stage], currDay.value))
    }

    if (reviewQueue.value.remaining() === 0) {
      Log.log(LogTag.LOGIC, "Can't start review - no flashcards remaining")
    } else {
      await sessionAttendant.create({
        metadata: props.reviewMode.isSelected()
          ? { selectedFlashcardIds: reviewQueue.value.remainingFlashcards().map((f) => f.id) }
          : undefined,
      })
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

async function continueReview() {
  if (sessionFailed.value) return
  if (exitRequested.value) {
    exitRequested.value = false
    sessionAttendant.unfreeze()
  } else if (!noPrevAvailable.value) {
    sessionAttendant.unfreeze()
    await prev()
  }
}

async function finishReview() {
  Log.log(LogTag.LOGIC, `Finishing review: ${props.reviewMode.sessionType}`)
  if (reviewStarting.value) await startReviewOnce()
  if (sessionFailed.value) return
  await progressSync.flush()
  await sessionAttendant.flush({ all: true })
  Log.log(LogTag.LOGIC, `Finished review: ${props.reviewMode.sessionType}`)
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

async function prev() {
  if (noPrevAvailable.value) return
  await reviewStore.prevFlashcard()
}

async function slideLeft() {
  if (noOneAvailable.value) {
    await prev()
  } else {
    await spaceDeck.value?.slideLeft()
  }
}

async function next() {
  if (!currFlashcard.value || noOneAvailable.value) return
  const flashcard = currFlashcard.value
  viewedFlashcardIds.value.add(flashcard.id)
  sessionAttendant.track(flashcard.id)
  progressSync.enqueue({
    flashcardId: flashcard.id,
    reviewDate: currDay.value.chronodate,
    fromStage: flashcard.stage,
    toStage: flashcard.stage,
  })
  await reviewStore.nextFlashcard()
}

function forgetFlashcard(flashcardId: number) {
  viewedFlashcardIds.value.delete(flashcardId)
  progressSync.drop(flashcardId)
}

async function moveBack() {
  await progressSync.flush()
  const session = currFlashcard.value && sessionAttendant.attach([currFlashcard.value.id])
  if (!flashcardSet.value || !currFlashcard.value || !session) {
    Log.error(
      LogTag.LOGIC,
      `moveBack is impossible:`,
      `FlashcardSet.id=${flashcardSet.value?.id ?? 'undefined'}`,
      `current Flashcard.id=${currFlashcard.value?.id ?? 'undefined'}`,
      `ReviewSession.id=${sessionAttendant.sessionId.value ?? 'undefined'}`,
    )
    return
  }
  const success = await moveFlashcardBack(
    flashcardSet.value.id,
    currFlashcard.value.id,
    currDay.value.chronodate,
    session,
  )
    .then((flashcard) => {
      sessionAttendant.track(flashcard.id)
      currFlashcard.value = flashcard
      return true
    })
    .catch((error) => {
      Log.error(
        LogTag.LOGIC,
        `Failed to move back Flashcard.id=${currFlashcard.value?.id}`,
        error.response?.data,
      )
      toaster.bakeError(userApiErrors.FLASHCARD__PROGRESSION_FAILED, error.response?.data)
      return false
    })
  if (success) {
    reviewQueue.value.removeCurrent()
    await spaceDeck.value?.animateOutLeft(true)
    await reviewStore.nextFlashcard()
  }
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
    if (summaryVisible.value) {
      await continueReview()
    } else {
      await slideLeft()
    }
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

.review-progressbar--outer-space {
  --review-progressbar--from: var(--palette--secondary--light);
  --review-progressbar--via: var(--palette--secondary);
  --review-progressbar--to: var(--palette--secondary--dark);
  --review-progressbar--bg-color: rgba(255, 255, 255, 0.15);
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

.review-nav--centered {
  justify-content: center;
}

.decision-button {
  --smart-button--width: 130px;
}
</style>
