<template>
  <Transition name="selection-actions">
    <div v-if="open" class="selection-actions">
      <div class="selection-actions-buttons scrollbar-hidden">
        <span
          v-for="action in actions"
          :key="action.key"
          class="selection-action"
          :class="{ 'selection-action--unavailable': action.unavailableReason !== undefined }"
          @pointerenter="hintedKey = action.key"
          @pointerdown="hintedKey = action.key"
          @pointerleave="onPointerLeave"
        >
          <ThemedButton
            class="selection-action-button"
            :variant="action.variant"
            :disabled="busy || selectedFlashcards.length === 0 || !!action.unavailableReason"
            :hold-time="action.variant === 'danger' ? CONFIRM_HOLD_TIME : 0"
            :on-click="() => run(action)"
            rounded
            auto-blur
          >
            <span class="selection-action-content">
              <font-awesome-icon :icon="action.icon" />
              <span>{{ action.text }}</span>
            </span>
          </ThemedButton>
        </span>
      </div>
      <span class="selection-actions-hint">{{ hint }}</span>
    </div>
  </Transition>
  <SelectedViewModal :flashcards="selectedFlashcards" />
  <FlashcardsLandingModal :count="selectedFlashcards.length" :on-confirm="moveBackSelected" />
</template>

<script lang="ts">
export type SelectionActionKey = 'move-back' | 'move-to-s1' | 'review' | 'remove'
</script>

<script setup lang="ts">
import ThemedButton, { type ButtonVariant } from '@/shared/ui/buttons/ThemedButton.vue'
import SelectedViewModal from '@/features/gallery/SelectedViewModal.vue'
import FlashcardsLandingModal from '@/features/gallery/FlashcardsLandingModal.vue'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref } from 'vue'
import { specialStages, specialStageSet } from '@/features/flashcards/flashcard-stages.ts'
import { moveFlashcardsBack, removeFlashcards } from '@/features/flashcards/flashcard-operations.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { type UserApiError, userApiErrors } from '@/shared/api/user-api-error.ts'
import { flashcardStageOn } from '@/features/flashcards/flashcard-due.ts'

interface SelectionAction {
  key: SelectionActionKey
  text: string
  icon: string
  variant: ButtonVariant
  unavailableReason?: string
  run: () => Promise<void>
}

const CONFIRM_HOLD_TIME = 1.2

const selectedIds = defineModel<number[]>('selectedIds', { required: true })

const props = withDefaults(
  defineProps<{
    open: boolean
    actionKeys?: SelectionActionKey[]
  }>(),
  {
    actionKeys: () => ['review', 'remove', 'move-back'],
  },
)

const galleryToggleStore = useGalleryToggleStore()
const toaster = useSpaceToaster()
const flashcardStore = useFlashcardStore()

const { flashcardSet, flashcardMap, isSuspended } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(useChronoStore())

const busy = ref(false)
const hintedKey = ref<SelectionActionKey>()

const selectedFlashcards = computed(() =>
  selectedIds.value
    .map((id) => flashcardMap.value.get(id))
    .filter((flashcard): flashcard is Flashcard => flashcard !== undefined),
)

const moveBackUnavailableReason = computed(() => {
  const allInOuterSpace = selectedFlashcards.value.every(
    (flashcard) => flashcard.stage === specialStages.OUTER_SPACE.name,
  )
  return allInOuterSpace ? undefined : 'Only flashcards in Outer space can be moved back'
})

const moveToS1UnavailableReason = computed(() => {
  if (isSuspended.value) return 'The flashcard set is suspended'
  const allWaiting = selectedFlashcards.value.every(
    (flashcard) => flashcard.stage === specialStages.WAITING_ROOM.name,
  )
  return allWaiting ? undefined : 'Only flashcards in the Waiting Room can be moved to Stage 1'
})

const reviewUnavailableReason = computed(() => {
  const allSpecial = selectedFlashcards.value.every((flashcard) =>
    specialStageSet.has(flashcardStageOn(flashcard, currDay.value)),
  )
  return allSpecial ? undefined : 'Flashcards from Stage 1–7 can only be reviewed on schedule'
})

const allActions = computed<SelectionAction[]>(() => [
  {
    key: 'move-to-s1',
    text: 'To S1',
    icon: 'fa-solid fa-circle-right',
    variant: 'space',
    unavailableReason: moveToS1UnavailableReason.value,
    run: async () => galleryToggleStore.toggleFlashcardsLaunch(),
  },
  {
    key: 'review',
    text: 'View',
    icon: 'fa-solid fa-eye',
    variant: 'calm',
    unavailableReason: reviewUnavailableReason.value,
    run: async () => galleryToggleStore.toggleSelectedReview(),
  },
  {
    key: 'remove',
    text: 'Remove',
    icon: 'fa-solid fa-trash',
    variant: 'danger',
    run: removeSelected,
  },
  {
    key: 'move-back',
    text: 'Move back',
    icon: 'fa-solid fa-rotate-left',
    variant: 'space',
    unavailableReason: moveBackUnavailableReason.value,
    run: async () => galleryToggleStore.toggleFlashcardsLanding(),
  },
])

const actions = computed(() =>
  props.actionKeys
    .map((key) => allActions.value.find((action) => action.key === key))
    .filter((action): action is SelectionAction => action !== undefined),
)

const hint = computed(() => {
  const reason = actions.value.find((action) => action.key === hintedKey.value)?.unavailableReason
  if (reason) return reason
  if (selectedFlashcards.value.length === 0) return 'Select flashcards to act on them'
  return 'Hold a red button to confirm'
})

// a touch leaves the hint up after the finger lifts, so it can be read
function onPointerLeave(event: PointerEvent) {
  if (event.pointerType === 'mouse') hintedKey.value = undefined
}

async function run(action: SelectionAction) {
  busy.value = true
  try {
    await action.run()
  } finally {
    busy.value = false
  }
}

function countText(count: number): string {
  return count === 1 ? '1 flashcard' : `${count} flashcards`
}

/**
 * Runs the operation on all the selected flashcards in one transaction: on success they
 * leave the selection; on failure nothing changed, and they stay selected to retry.
 * Resolves to whether it succeeded.
 */
async function runOnSelected(
  operation: (setId: number, flashcards: Flashcard[]) => Promise<unknown>,
  doneText: string,
  failure: UserApiError,
): Promise<boolean> {
  const setId = flashcardSet.value?.id
  const flashcards = selectedFlashcards.value
  if (setId === undefined || flashcards.length === 0) return false

  try {
    await operation(setId, flashcards)
  } catch (error) {
    toaster.bakeError(failure, errorResponseData(error))
    return false
  }
  const doneIds = new Set(flashcards.map((flashcard) => flashcard.id))
  selectedIds.value = selectedIds.value.filter((id) => !doneIds.has(id))
  toaster.bakeSuccess('Success', `${countText(doneIds.size)} ${doneText}`, 200)
  return true
}

async function moveBackSelected(): Promise<boolean> {
  const chronodate = currDay.value.chronodate
  return await runOnSelected(
    (setId, flashcards) =>
      moveFlashcardsBack(
        setId,
        flashcards.map((flashcard) => flashcard.id),
        chronodate,
      ),
    'moved back',
    userApiErrors.FLASHCARD__MOVING_FAILED,
  )
}

async function removeSelected() {
  await runOnSelected(
    (setId, flashcards) =>
      removeFlashcards(
        setId,
        flashcards.map((flashcard) => flashcard.id),
      ),
    'removed',
    userApiErrors.FLASHCARD__REMOVING_FAILED,
  )
}
</script>

<style scoped>
.selection-actions {
  height: 100px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 12px 20px 12px;
  border-top: 1px solid rgba(47, 51, 64, 0.15);
}

.selection-actions-enter-active,
.selection-actions-leave-active {
  transition: margin-bottom 0.3s ease-in-out;
}

.selection-actions-enter-from,
.selection-actions-leave-to {
  margin-bottom: -100px;
}

@media (prefers-reduced-motion: reduce) {
  .selection-actions-enter-active,
  .selection-actions-leave-active {
    transition: none;
  }
}

.selection-actions-buttons {
  max-width: 100%;
  display: flex;
  flex-direction: row;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 2px;
}

.selection-action {
  flex-shrink: 0;
}

.selection-action--unavailable .selection-action-button {
  pointer-events: none;
}

.selection-action-button {
  --smart-button--width: fit-content;
  --smart-button--min-width: 100px;
  --smart-button--padding: 0 10px;
  --smart-button--height: 40px;
  --smart-button--title--font-size: 14px;
  --smart-button--bg--disabled: rgba(50, 51, 74, 0.15);
}

.selection-action-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.selection-actions-hint {
  min-height: 1.2em;
  color: #6b6f7b;
  font-size: 0.8rem;
  text-align: center;
}
</style>
