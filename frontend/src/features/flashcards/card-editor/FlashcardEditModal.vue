<template>
  <Modal
    title="Edit Flashcard"
    :visible="toggleStore.flashcardEditOpen"
    :exit-button="cancelButton"
    :enter-button="updateButton"
    :delete-button="removeButton"
  >
    <FlashcardInput
      ref="sidesRef"
      v-model:front-text="frontSide"
      v-model:front-audio="frontSideAudio"
      v-model:front-picture="frontSidePicture"
      v-model:back-text="backSide"
      v-model:back-audio="backSideAudio"
      v-model:back-picture="backSidePicture"
      :inert="saving"
    />

    <div class="modal-control-buttons">
      <ThemedButton
        ref="cancelButton"
        variant="off"
        text="Cancel"
        :on-click="cancel"
        :disabled="saving"
        auto-blur
      />
      <ThemedButton
        ref="removeButton"
        variant="danger"
        text="Remove"
        :hold-time="1.2"
        :on-click="remove"
        :disabled="saving"
        auto-blur
      />
      <ThemedButton
        ref="updateButton"
        variant="calm"
        text="Save"
        :on-click="update"
        :disabled="!stateChanged || sidesRef?.invalid"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import FlashcardInput from '@/features/flashcards/card-editor/FlashcardInput.vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { changedSides, flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { storeToRefs } from 'pinia'
import { sendFlashcardContentUpdateRequest } from '@/features/flashcards/flashcard-api.ts'
import { removeFlashcard as removeFlashcardEverywhere } from '@/features/flashcards/flashcard-operations.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import {
  removeFlashcardAudioBlob,
  requestFlashcardAudioBlob,
  uploadFlashcardAudioBlob,
} from '@/features/flashcards/audio/flashcard-audio-logic.ts'
import {
  removeFlashcardPictureBlob,
  requestFlashcardPictureBlob,
  uploadFlashcardPictureBlob,
} from '@/features/flashcards/picture/flashcard-picture-logic.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'

const flashcard = defineModel<Flashcard | undefined>('flashcard', { default: undefined })
const removed = defineModel<boolean>('removed', { default: false })
const audioChanged = defineModel<boolean>('audioChanged', { default: false })
const pictureChanged = defineModel<boolean>('pictureChanged', { default: false })

const toggleStore = useFlashcardToggleStore()
const flashcardStore = useFlashcardStore()
const audioStore = useAudioStore()
const pictureStore = usePictureStore()
const toaster = useSpaceToaster()

const { flashcardSet } = storeToRefs(flashcardStore)

const frontSide = ref(flashcard.value?.frontSide ?? '')
const frontSideAudioId = ref(audioStore.getAudioId(flashcard.value?.id, flashcardSides.FRONT))
const frontSideAudio = ref<Blob | undefined>()
const frontSideAudioSize = ref<number | undefined>()
const frontSidePicture = ref<Blob | undefined>()
const frontSidePictureId = ref(pictureStore.getPictureId(flashcard.value?.id, flashcardSides.FRONT))
const frontSidePictureSize = ref<number | undefined>()
const backSide = ref(flashcard.value?.backSide ?? '')
const backSideAudioId = ref(audioStore.getAudioId(flashcard.value?.id, flashcardSides.BACK))
const backSideAudio = ref<Blob | undefined>()
const backSideAudioSize = ref<number | undefined>()
const backSidePicture = ref<Blob | undefined>()
const backSidePictureId = ref(pictureStore.getPictureId(flashcard.value?.id, flashcardSides.BACK))
const backSidePictureSize = ref<number | undefined>()
const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const removeButton = ref<InstanceType<typeof ThemedButton>>()
const updateButton = ref<InstanceType<typeof ThemedButton>>()
const sidesRef = ref<InstanceType<typeof FlashcardInput>>()
const saving = ref(false)

const stateChanged = computed(() => {
  return (
    (flashcard.value?.frontSide ?? '') !== frontSide.value ||
    (flashcard.value?.backSide ?? '') !== backSide.value ||
    isFrontSideAudioChanged.value ||
    isBackSideAudioChanged.value ||
    isFrontSidePictureChanged.value ||
    isBackSidePictureChanged.value
  )
})

const isFrontSideAudioChanged = computed(() => {
  if (!frontSideAudioId.value) {
    return frontSideAudio.value !== undefined && frontSideAudio.value?.size > 0
  } else {
    return frontSideAudioSize.value !== frontSideAudio.value?.size
  }
})

const isBackSideAudioChanged = computed(() => {
  if (!backSideAudioId.value) {
    return backSideAudio.value !== undefined && backSideAudio.value?.size > 0
  } else {
    return backSideAudioSize.value !== backSideAudio.value?.size
  }
})

const isFrontSidePictureChanged = computed(() => {
  if (!frontSidePictureId.value) {
    return frontSidePicture.value !== undefined && frontSidePicture.value?.size > 0
  } else {
    return frontSidePictureSize.value !== frontSidePicture.value?.size
  }
})

const isBackSidePictureChanged = computed(() => {
  if (!backSidePictureId.value) {
    return backSidePicture.value !== undefined && backSidePicture.value?.size > 0
  } else {
    return backSidePictureSize.value !== backSidePicture.value?.size
  }
})

async function fetchFlashcardAudioBlob(
  flashcardSetId: number,
  flashcardId: number,
  flashcardSide: string,
): Promise<Blob | undefined> {
  const toaster = useSpaceToaster()

  try {
    return await requestFlashcardAudioBlob(flashcardSetId, flashcardId, flashcardSide)
  } catch (error) {
    Log.error(
      LogTag.LOGIC,
      `Failed to fetch audio for Flashcard.id=${flashcardId}, Flashcard.side=${flashcardSide}`,
      error,
    )
    toaster.bakeError(userApiErrors.AUDIO__FETCHING_FAILED, errorResponseData(error))
    return undefined
  }
}

async function fetchAudio() {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) return

  await Promise.all([
    (async function () {
      if (frontSideAudioId.value) {
        return await fetchFlashcardAudioBlob(set.id, card.id, flashcardSides.FRONT).then((blob) => {
          frontSideAudio.value = blob
          frontSideAudioSize.value = blob?.size
        })
      } else {
        frontSideAudio.value = undefined
        frontSideAudioSize.value = undefined
      }
    })(),
    (async function () {
      if (backSideAudioId.value) {
        return await fetchFlashcardAudioBlob(set.id, card.id, flashcardSides.BACK).then((blob) => {
          backSideAudio.value = blob
          backSideAudioSize.value = blob?.size
        })
      } else {
        backSideAudio.value = undefined
        backSideAudioSize.value = undefined
      }
    })(),
  ])
}

async function uploadAudioIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) {
    Log.error(
      LogTag.LOGIC,
      `Cannot upload audio: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (isFrontSideAudioChanged.value && frontSideAudio.value) {
        return uploadFlashcardAudioBlob(set, card, frontSideAudio.value, flashcardSides.FRONT).then(
          (success) => {
            if (success) {
              frontSideAudioId.value = audioStore.getAudioId(card.id, flashcardSides.FRONT)
              frontSideAudioSize.value = frontSideAudio.value?.size
              audioChanged.value = true
            }
            return success
          },
        )
      } else {
        return true
      }
    })(),
    (async function () {
      if (isBackSideAudioChanged.value && backSideAudio.value) {
        return uploadFlashcardAudioBlob(set, card, backSideAudio.value, flashcardSides.BACK).then(
          (success) => {
            if (success) {
              backSideAudioId.value = audioStore.getAudioId(card.id, flashcardSides.BACK)
              backSideAudioSize.value = backSideAudio.value?.size
              audioChanged.value = true
            }
            return success
          },
        )
      } else {
        return true
      }
    })(),
  ]).then((results) => results.every((v) => v))
}

async function removeAudioIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) {
    Log.error(
      LogTag.LOGIC,
      `Cannot remove audio blobs: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (frontSideAudioId.value && !frontSideAudio.value && frontSideAudioSize.value) {
        return removeFlashcardAudioBlob(
          set,
          card,
          frontSideAudioId.value,
          flashcardSides.FRONT,
        ).then((result) => {
          if (result) {
            frontSideAudioId.value = undefined
            frontSideAudioSize.value = undefined
            audioChanged.value = true
          }
          return result
        })
      } else {
        return true
      }
    })(),
    (async function () {
      if (backSideAudioId.value && !backSideAudio.value && backSideAudioSize.value) {
        return removeFlashcardAudioBlob(set, card, backSideAudioId.value, flashcardSides.BACK).then(
          (result) => {
            if (result) {
              backSideAudioId.value = undefined
              backSideAudioSize.value = undefined
              audioChanged.value = true
            }
            return result
          },
        )
      } else {
        return true
      }
    })(),
  ]).then((result) => result.every((v) => v))
}

async function fetchFlashcardPictureBlob(
  flashcardSetId: number,
  flashcardId: number,
  flashcardSide: string,
): Promise<Blob | undefined> {
  const toaster = useSpaceToaster()

  try {
    return await requestFlashcardPictureBlob(flashcardSetId, flashcardId, flashcardSide)
  } catch (error) {
    Log.error(
      LogTag.LOGIC,
      `Failed to fetch picture for Flashcard.id=${flashcardId}, Flashcard.side=${flashcardSide}`,
      error,
    )
    toaster.bakeError(userApiErrors.PICTURE__FETCHING_FAILED, errorResponseData(error))
    return undefined
  }
}

async function fetchPicture() {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) return

  await Promise.all([
    (async function () {
      if (frontSidePictureId.value) {
        return await fetchFlashcardPictureBlob(set.id, card.id, flashcardSides.FRONT).then(
          (blob) => {
            frontSidePicture.value = blob
            frontSidePictureSize.value = blob?.size
          },
        )
      } else {
        frontSidePicture.value = undefined
        frontSidePictureSize.value = undefined
      }
    })(),
    (async function () {
      if (backSidePictureId.value) {
        return await fetchFlashcardPictureBlob(set.id, card.id, flashcardSides.BACK).then(
          (blob) => {
            backSidePicture.value = blob
            backSidePictureSize.value = blob?.size
          },
        )
      } else {
        backSidePicture.value = undefined
        backSidePictureSize.value = undefined
      }
    })(),
  ])
}

async function uploadPictureIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) {
    Log.error(
      LogTag.LOGIC,
      `Cannot upload picture: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (isFrontSidePictureChanged.value && frontSidePicture.value) {
        return uploadFlashcardPictureBlob(
          set,
          card,
          frontSidePicture.value,
          flashcardSides.FRONT,
        ).then((success) => {
          if (success) {
            frontSidePictureId.value = pictureStore.getPictureId(card.id, flashcardSides.FRONT)
            frontSidePictureSize.value = frontSidePicture.value?.size
            pictureChanged.value = true
          }
          return success
        })
      } else {
        return true
      }
    })(),
    (async function () {
      if (isBackSidePictureChanged.value && backSidePicture.value) {
        return uploadFlashcardPictureBlob(
          set,
          card,
          backSidePicture.value,
          flashcardSides.BACK,
        ).then((success) => {
          if (success) {
            backSidePictureId.value = pictureStore.getPictureId(card.id, flashcardSides.BACK)
            backSidePictureSize.value = backSidePicture.value?.size
            pictureChanged.value = true
          }
          return success
        })
      } else {
        return true
      }
    })(),
  ]).then((results) => results.every((v) => v))
}

async function removePictureIfRelevant(): Promise<boolean> {
  const set = flashcardSet.value
  const card = flashcard.value

  if (!set || !card) {
    Log.error(
      LogTag.LOGIC,
      `Cannot remove picture blobs: both FlashcardSet.id=${set?.id} and Flashcard.id=${card?.id} must be defined`,
    )
    return true
  }

  return await Promise.all([
    (async function () {
      if (frontSidePictureId.value && !frontSidePicture.value && frontSidePictureSize.value) {
        return removeFlashcardPictureBlob(
          set,
          card,
          frontSidePictureId.value,
          flashcardSides.FRONT,
        ).then((result) => {
          if (result) {
            frontSidePictureId.value = undefined
            frontSidePictureSize.value = undefined
            pictureChanged.value = true
          }
          return result
        })
      } else {
        return true
      }
    })(),
    (async function () {
      if (backSidePictureId.value && !backSidePicture.value && backSidePictureSize.value) {
        return removeFlashcardPictureBlob(
          set,
          card,
          backSidePictureId.value,
          flashcardSides.BACK,
        ).then((result) => {
          if (result) {
            backSidePictureId.value = undefined
            backSidePictureSize.value = undefined
            pictureChanged.value = true
          }
          return result
        })
      } else {
        return true
      }
    })(),
  ]).then((result) => result.every((v) => v))
}

async function cancel() {
  toggleStore.toggleFlashcardEdit()
  await resetState()
  removed.value = false
  audioChanged.value = false
  pictureChanged.value = false
}

async function remove() {
  const done = await removeFlashcard()
  if (done) {
    toggleStore.toggleFlashcardEdit()
    removed.value = true
    audioChanged.value = false
    pictureChanged.value = false
  }
}

async function update() {
  if (!stateChanged.value) return
  sidesRef.value?.validate()
  if (sidesRef.value?.invalid) return
  saving.value = true
  let saved: boolean
  try {
    saved = await saveChanges()
  } finally {
    saving.value = false
  }
  if (!saved) return

  toggleStore.toggleFlashcardEdit()
  await resetState()
}

/**
 * In this order no side is empty if a step fails: a new picture comes before the text it replaces
 * is gone, and an old one stays until the text that replaces it is saved
 */
async function saveChanges(): Promise<boolean> {
  const uploaded = await Promise.all([uploadAudioIfRelevant(), uploadPictureIfRelevant()])
  if (!uploaded.every(Boolean)) return false
  if (!(await updateFlashcard())) return false
  const removed = await Promise.all([removeAudioIfRelevant(), removePictureIfRelevant()])
  return removed.every(Boolean)
}

async function removeFlashcard(): Promise<boolean> {
  if (!flashcardSet.value || !flashcard.value) return false
  return await removeFlashcardEverywhere(flashcardSet.value.id, flashcard.value.id)
    .then(() => {
      frontSideAudio.value = undefined
      backSideAudio.value = undefined
      frontSideAudioId.value = undefined
      backSideAudioId.value = undefined
      frontSideAudioSize.value = undefined
      backSideAudioSize.value = undefined
      frontSidePicture.value = undefined
      backSidePicture.value = undefined
      frontSidePictureId.value = undefined
      backSidePictureId.value = undefined
      frontSidePictureSize.value = undefined
      backSidePictureSize.value = undefined
      toaster.bakeSuccess('Success', 'Flashcard removed', 200)
      return true
    })
    .catch((error) => {
      toaster.bakeError(userApiErrors.FLASHCARD__REMOVING_FAILED, error.response?.data)
      return false
    })
}

async function updateFlashcard(): Promise<boolean> {
  if (!flashcardSet.value || !flashcard.value) return false

  const id = flashcard.value.id
  const changes = changedSides(flashcard.value, frontSide.value, backSide.value)
  if (Object.keys(changes).length === 0) return true // consider it is updated

  return await sendFlashcardContentUpdateRequest(flashcardSet.value.id, id, changes)
    .then((response) => {
      if (flashcard.value) {
        // another tab may have changed a side that isn't edited here
        const edited = changedSides(flashcard.value, frontSide.value, backSide.value)
        if (edited.frontSide === undefined) frontSide.value = response.data.frontSide ?? ''
        if (edited.backSide === undefined) backSide.value = response.data.backSide ?? ''
      }
      flashcardStore.changeFlashcard(response.data)
      if (flashcard.value) {
        flashcard.value.frontSide = response.data.frontSide
        flashcard.value.backSide = response.data.backSide
      }
      return true
    })
    .catch((error) => {
      Log.error(LogTag.LOGIC, `Failed to update Flashcard.id=${id}`, error.response?.data)
      toaster.bakeError(userApiErrors.FLASHCARD__UPDATING_FAILED, error.response?.data)
      return false
    })
}

async function resetState() {
  Log.log(LogTag.LOGIC, 'Resetting state...')
  sidesRef.value?.resetState()
  frontSide.value = flashcard.value?.frontSide ?? ''
  frontSideAudioId.value = audioStore.getAudioId(flashcard.value?.id, flashcardSides.FRONT)
  frontSidePictureId.value = pictureStore.getPictureId(flashcard.value?.id, flashcardSides.FRONT)
  backSide.value = flashcard.value?.backSide ?? ''
  backSideAudioId.value = audioStore.getAudioId(flashcard.value?.id, flashcardSides.BACK)
  backSidePictureId.value = pictureStore.getPictureId(flashcard.value?.id, flashcardSides.BACK)
  await Promise.all([fetchAudio(), fetchPicture()])
}

watch(flashcard, async (newVal) => {
  Log.log(LogTag.DEBUG, 'watch.flashcard', newVal)
  frontSide.value = newVal?.frontSide ?? ''
  frontSideAudioId.value = audioStore.getAudioId(newVal?.id, flashcardSides.FRONT)
  frontSidePictureId.value = pictureStore.getPictureId(newVal?.id, flashcardSides.FRONT)
  backSide.value = newVal?.backSide ?? ''
  backSideAudioId.value = audioStore.getAudioId(newVal?.id, flashcardSides.BACK)
  backSidePictureId.value = pictureStore.getPictureId(newVal?.id, flashcardSides.BACK)
  await Promise.all([fetchAudio(), fetchPicture()])
})

onMounted(async () => {
  await Promise.all([fetchAudio(), fetchPicture()])
})
</script>

<style scoped>
.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}
</style>
