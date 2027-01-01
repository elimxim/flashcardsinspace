<template>
  <Modal
    title="New Flashcard"
    :visible="toggleStore.flashcardCreationOpen"
    :focus-on="flashcardSidesRef"
    :exit-button="cancelButton"
    :enter-button="createButton"
  >
    <template #controls-right>
      <AwesomeButton
        ref="infiniteLoopButtonRef"
        icon="fa-regular fa-circle"
        flip-icon="fa-solid fa-arrows-spin"
        tooltip="Infinite loop"
        tooltip-position="bottom-left"
        spin-when-flipped
      />
    </template>

    <FlashcardInput
      ref="flashcardSidesRef"
      v-model:front-text="frontSide"
      v-model:front-audio="frontSideAudioBlob"
      v-model:front-picture="frontSidePictureBlob"
      v-model:back-text="backSide"
      v-model:back-audio="backSideAudioBlob"
      v-model:back-picture="backSidePictureBlob"
      :echo="echoText"
      :inert="creating"
    />

    <div class="modal-control-buttons">
      <ThemedButton
        ref="cancelButton"
        variant="off"
        text="Cancel"
        :on-click="cancel"
        :disabled="creating"
        auto-blur
      />
      <ThemedButton
        ref="createButton"
        variant="safe"
        text="Create"
        :on-click="create"
        :disabled="flashcardSidesRef?.invalid"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import FlashcardInput from '@/features/flashcards/card-editor/FlashcardInput.vue'
import Modal from '@/shared/ui/overlays/Modal.vue'
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import {
  changedSides,
  findExactDuplicateFlashcard,
  flashcardSides,
  newFlashcard,
} from '@/features/flashcards/flashcard-logic.ts'
import { specialStages, stageNameMap } from '@/features/flashcards/flashcard-stages.ts'
import { uploadFlashcardAudioBlob } from '@/features/flashcards/audio/flashcard-audio-logic.ts'
import { uploadFlashcardPictureBlob } from '@/features/flashcards/picture/flashcard-picture-logic.ts'
import { storeToRefs } from 'pinia'
import {
  sendFlashcardContentUpdateRequest,
  sendFlashcardCreationRequest,
} from '@/features/flashcards/flashcard-api.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

const toggleStore = useFlashcardToggleStore()
const chronoStore = useChronoStore()
const flashcardSetStore = useFlashcardSetStore()
const flashcardStore = useFlashcardStore()
const toaster = useSpaceToaster()

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const frontSide = ref<string>()
const frontSideAudioBlob = ref<Blob | undefined>()
const frontSidePictureBlob = ref<Blob | undefined>()
const backSide = ref<string>()
const backSideAudioBlob = ref<Blob | undefined>()
const backSidePictureBlob = ref<Blob | undefined>()
const flashcardSidesRef = ref<InstanceType<typeof FlashcardInput>>()
const infiniteLoopButtonRef = ref<InstanceType<typeof AwesomeButton>>()
const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const createButton = ref<InstanceType<typeof ThemedButton>>()
const createdFlashcard = ref<Flashcard | undefined>()
const creating = ref(false)
const duplicateFlashcard = ref<Flashcard | undefined>()

const ECHO_DELAY_MS = 300
let echoTimer: ReturnType<typeof setTimeout> | undefined

watch([frontSide, backSide, flashcards], () => {
  clearTimeout(echoTimer)
  const duplicate = findExactDuplicateFlashcard(
    { frontSide: frontSide.value ?? null, backSide: backSide.value ?? null },
    flashcards.value.filter((f) => f.id !== createdFlashcard.value?.id),
  )
  if (!duplicate) {
    duplicateFlashcard.value = undefined
  } else if (duplicate.id !== duplicateFlashcard.value?.id) {
    echoTimer = setTimeout(() => (duplicateFlashcard.value = duplicate), ECHO_DELAY_MS)
  }
})

onUnmounted(() => clearTimeout(echoTimer))

const echoText = computed(() => {
  const dup = duplicateFlashcard.value
  if (!dup) return undefined

  const stage = stageNameMap.get(dup.stage)
  if (specialStages.WAITING_ROOM === stage) {
    return 'Echo detected: this card is already in your set, waiting for its first review.'
  } else if (specialStages.OUTER_SPACE === stage) {
    return 'Echo detected: this card is already drifting in outer space.'
  } else {
    return `Echo detected: this card is already orbiting at ${stage?.displayName}.`
  }
})

async function uploadAudioIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = createdFlashcard.value

  if (!set || !card) {
    Log.log(
      LogTag.LOGIC,
      `Cannot upload audio: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (frontSideAudioBlob.value) {
        return uploadFlashcardAudioBlob(set, card, frontSideAudioBlob.value, flashcardSides.FRONT)
      } else {
        return true
      }
    })(),
    (async function () {
      if (backSideAudioBlob.value) {
        return uploadFlashcardAudioBlob(set, card, backSideAudioBlob.value, flashcardSides.BACK)
      } else {
        return true
      }
    })(),
  ]).then((results) => results.every((v) => v))
}

async function uploadPictureIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = createdFlashcard.value

  if (!set || !card) {
    Log.log(
      LogTag.LOGIC,
      `Cannot upload picture: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (frontSidePictureBlob.value) {
        return uploadFlashcardPictureBlob(
          set,
          card,
          frontSidePictureBlob.value,
          flashcardSides.FRONT,
        )
      } else {
        return true
      }
    })(),
    (async function () {
      if (backSidePictureBlob.value) {
        return uploadFlashcardPictureBlob(set, card, backSidePictureBlob.value, flashcardSides.BACK)
      } else {
        return true
      }
    })(),
  ]).then((results) => results.every((v) => v))
}

async function cancel() {
  toggleStore.toggleFlashcardCreation()
  resetState()
}

async function create() {
  flashcardSidesRef.value?.validate()
  if (flashcardSidesRef.value?.invalid) return
  creating.value = true
  let created: boolean
  try {
    created = await saveFlashcard()
  } finally {
    creating.value = false
  }
  if (!created) return

  const repeat = infiniteLoopButtonRef.value?.isPressed()
  if (!repeat) toggleStore.toggleFlashcardCreation()
  resetState()
  if (repeat) {
    await nextTick()
    flashcardSidesRef.value?.focus()
  }
}

async function saveFlashcard(): Promise<boolean> {
  // it's there already when only its voice or picture failed to upload
  const saved = createdFlashcard.value
    ? await updateNewFlashcard(createdFlashcard.value)
    : await addNewFlashcard()
  if (!saved) return false

  const uploaded = await Promise.all([uploadAudioIfRelevant(), uploadPictureIfRelevant()])
  return uploaded.every(Boolean)
}

async function updateNewFlashcard(flashcard: Flashcard): Promise<boolean> {
  if (!flashcardSet.value) return false
  const changes = changedSides(flashcard, frontSide.value ?? '', backSide.value ?? '')
  if (Object.keys(changes).length === 0) return true

  return await sendFlashcardContentUpdateRequest(flashcardSet.value.id, flashcard.id, changes)
    .then((response) => {
      createdFlashcard.value = response.data
      flashcardStore.changeFlashcard(response.data)
      return true
    })
    .catch((error) => {
      Log.error(LogTag.LOGIC, `Failed to update Flashcard.id=${flashcard.id}`, error.response?.data)
      toaster.bakeError(userApiErrors.FLASHCARD__UPDATING_FAILED, error.response?.data)
      return false
    })
}

async function addNewFlashcard(): Promise<boolean> {
  if (!flashcardSet.value) return false
  const setId = flashcardSet.value.id
  const flashcard = newFlashcard(
    frontSide.value ?? null,
    backSide.value ?? null,
    currDay.value.chronodate,
  )
  return await sendFlashcardCreationRequest(setId, flashcard)
    .then((response) => {
      createdFlashcard.value = response.data.flashcard
      flashcardStore.addNewFlashcard(response.data.flashcard)
      flashcardSetStore.addExtra(setId)
      flashcardSetStore.incrementFlashcardsNumber(setId)
      return true
    })
    .catch((error) => {
      Log.error(
        LogTag.LOGIC,
        `Failed to add a flashcard to FlashcardSet.id=${setId}`,
        error.response?.data,
      )
      toaster.bakeError(userApiErrors.FLASHCARD__CREATION_FAILED, error.response?.data)
      return false
    })
}

function resetState() {
  createdFlashcard.value = undefined
  frontSideAudioBlob.value = undefined
  frontSidePictureBlob.value = undefined
  backSideAudioBlob.value = undefined
  backSidePictureBlob.value = undefined
  flashcardSidesRef.value?.resetState()
}
</script>

<style scoped>
.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}
</style>
