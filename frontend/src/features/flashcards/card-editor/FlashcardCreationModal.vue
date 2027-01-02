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
        :disabled="flashcardSidesRef?.invalid || flashcardSidesRef?.processing"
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
import { computed, nextTick, onUnmounted, ref, type Ref, watch } from 'vue'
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
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import {
  removeFlashcardAudioBlob,
  uploadFlashcardAudioBlob,
} from '@/features/flashcards/audio/flashcard-audio-logic.ts'
import {
  removeFlashcardPictureBlob,
  uploadFlashcardPictureBlob,
} from '@/features/flashcards/picture/flashcard-picture-logic.ts'
import { storeToRefs } from 'pinia'
import {
  sendFlashcardContentUpdateRequest,
  sendFlashcardDraftCreationRequest,
  sendFlashcardPublishRequest,
} from '@/features/flashcards/flashcard-api.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'

interface FlashcardSideMedia {
  blob: Ref<Blob | undefined>
  uploaded?: Blob
  upload: (set: FlashcardSet, draft: Flashcard, blob: Blob) => Promise<boolean>
  remove: (set: FlashcardSet, draft: Flashcard) => Promise<boolean>
}

const toggleStore = useFlashcardToggleStore()
const chronoStore = useChronoStore()
const flashcardSetStore = useFlashcardSetStore()
const flashcardStore = useFlashcardStore()
const audioStore = useAudioStore()
const pictureStore = usePictureStore()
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
const creating = ref(false)
const duplicateFlashcard = ref<Flashcard | undefined>()
let draft: Flashcard | undefined

const ECHO_DELAY_MS = 300
let echoTimer: ReturnType<typeof setTimeout> | undefined

watch([frontSide, backSide, flashcards], () => {
  clearTimeout(echoTimer)
  const duplicate = findExactDuplicateFlashcard(
    { frontSide: frontSide.value ?? null, backSide: backSide.value ?? null },
    flashcards.value,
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

const medias: FlashcardSideMedia[] = [
  voiceMedia(frontSideAudioBlob, flashcardSides.FRONT),
  voiceMedia(backSideAudioBlob, flashcardSides.BACK),
  pictureMedia(frontSidePictureBlob, flashcardSides.FRONT),
  pictureMedia(backSidePictureBlob, flashcardSides.BACK),
]

function voiceMedia(blob: Ref<Blob | undefined>, side: string): FlashcardSideMedia {
  return {
    blob,
    upload: (set, draft, audio) => uploadFlashcardAudioBlob(set, draft, audio, side),
    remove: async (set, draft) => {
      const id = audioStore.getAudioId(draft.id, side)
      return id === undefined || (await removeFlashcardAudioBlob(set, draft, id, side))
    },
  }
}

function pictureMedia(blob: Ref<Blob | undefined>, side: string): FlashcardSideMedia {
  return {
    blob,
    upload: (set, draft, picture) => uploadFlashcardPictureBlob(set, draft, picture, side),
    remove: async (set, draft) => {
      const id = pictureStore.getPictureId(draft.id, side)
      return id === undefined || (await removeFlashcardPictureBlob(set, draft, id, side))
    },
  }
}

async function syncMedia(
  media: FlashcardSideMedia,
  set: FlashcardSet,
  draft: Flashcard,
): Promise<boolean> {
  const blob = media.blob.value
  if (blob === media.uploaded) return true
  const done = blob ? await media.upload(set, draft, blob) : await media.remove(set, draft)
  if (done) media.uploaded = blob
  return done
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
    await flashcardSidesRef.value?.finishRecording()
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
  const set = flashcardSet.value
  if (!set) return false
  try {
    const flashcard = await saveDraft(set.id)
    const synced = await Promise.all(medias.map((media) => syncMedia(media, set, flashcard)))
    if (!synced.every(Boolean)) return false

    await sendFlashcardPublishRequest(set.id, flashcard.id)
    flashcardStore.addNewFlashcard(flashcard)
    flashcardSetStore.addExtra(set.id)
    flashcardSetStore.incrementFlashcardsNumber(set.id)
    return true
  } catch (error) {
    Log.error(LogTag.LOGIC, `Failed to add a flashcard to FlashcardSet.id=${set.id}`, error)
    toaster.bakeError(userApiErrors.FLASHCARD__CREATION_FAILED, errorResponseData(error))
    return false
  }
}

async function saveDraft(setId: number): Promise<Flashcard> {
  if (!draft) {
    const flashcard = newFlashcard(
      frontSide.value ?? null,
      backSide.value ?? null,
      currDay.value.chronodate,
    )
    const response = await sendFlashcardDraftCreationRequest(setId, flashcard)
    draft = response.data.flashcard
    return draft
  }

  const changes = changedSides(draft, frontSide.value ?? '', backSide.value ?? '')
  if (Object.keys(changes).length > 0) {
    draft = (await sendFlashcardContentUpdateRequest(setId, draft.id, changes)).data
  }
  return draft
}

function resetState() {
  draft = undefined
  medias.forEach((media) => (media.uploaded = undefined))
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
