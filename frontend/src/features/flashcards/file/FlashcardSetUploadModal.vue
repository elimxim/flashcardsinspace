<template>
  <Modal
    title="Upload Flashcards"
    :visible="toggleStore.fileUploadOpen"
    :exit-button="cancelButton"
    :enter-button="uploadButton"
  >
    <div class="modal-main-area">
      <div class="spinner-container">
        <KineticRingSpinner
          class="file-upload-spinner"
          :class="{
            'file-upload-spinner--success': uploadState === 'success',
            'file-upload-spinner--error': uploadState === 'error',
          }"
          :ring-size="160"
          :beam-speed="2.4"
          :freeze="uploadState !== 'parsing'"
        />
        <font-awesome-icon
          v-if="uploadState === 'parsing'"
          icon="fa-solid fa-gears"
          class="spinner-icon spinner-icon--parsing"
        />
        <font-awesome-icon
          v-else-if="uploadState === 'success'"
          icon="fa-solid fa-check"
          class="spinner-icon spinner-icon--success"
        />
        <font-awesome-icon
          v-if="uploadState === 'error'"
          icon="fa-solid fa-xmark"
          class="spinner-icon spinner-icon--error"
        />
      </div>
      <div class="info-section">
        <div class="count-text">
          {{ parsedCount }} flashcard{{ parsedCount !== 1 ? 's' : '' }} parsed
        </div>
        <div v-if="duplicateCount > 0" class="skipped-text">
          {{ duplicateCount }} duplicate{{ duplicateCount !== 1 ? 's' : '' }} skipped
        </div>
        <div v-if="tooLongCount > 0" class="skipped-text">{{ tooLongCount }} too long skipped</div>
      </div>
    </div>
    <div class="modal-control-buttons">
      <ThemedButton
        ref="cancelButton"
        variant="off"
        text="Cancel"
        :on-click="cancel"
        :disabled="uploading"
        auto-blur
      />
      <CounterButton
        ref="uploadButton"
        variant="calm"
        text="Upload"
        :count="uploadCount"
        :on-click="upload"
        :disabled="uploadState !== 'success' || uploadCount <= 0"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import CounterButton from '@/shared/ui/buttons/CounterButton.vue'
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import { computed, onUnmounted, ref } from 'vue'
import { isAxiosError } from 'axios'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { useEventStore } from '@/features/flashcards/file/event-store.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { storeToRefs } from 'pinia'
import { findDuplicates, isTooLong, newFlashcard } from '@/features/flashcards/flashcard-logic.ts'
import {
  sendFlashcardBulkCreationRequest,
  sendFlashcardsGetRequest,
} from '@/features/flashcards/flashcard-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { parseFlashcardsFromFile } from '@/features/flashcards/file/flashcard-file-logic.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { Flashcard, FlashcardContent } from '@/features/flashcards/flashcard-model.ts'
import { sleep } from '@/shared/sleep.ts'

type UploadState = 'parsing' | 'success' | 'error'

const toggleStore = useFlashcardToggleStore()
const eventStore = useEventStore()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()
const flashcardSetStore = useFlashcardSetStore()
const toaster = useSpaceToaster()

const { flashcardSet, flashcards } = storeToRefs(flashcardStore)
const { currDay } = storeToRefs(chronoStore)

const uploadState = ref<UploadState>('parsing')
const parsedCount = ref(0)
const newRows = ref<FlashcardContent[]>([])
const tooLongCount = ref(0)
const uploading = ref(false)
let reading = 0
let answerLost = false

const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const uploadButton = ref<InstanceType<typeof CounterButton>>()

const uploadCount = computed(() => newRows.value.length)
const duplicateCount = computed(() => parsedCount.value - tooLongCount.value - uploadCount.value)

async function parseFile(file: File) {
  uploadState.value = 'parsing'
  parsedCount.value = 0
  newRows.value = []
  tooLongCount.value = 0
  const current = ++reading

  try {
    await sleep(2000)
    const rows = await parseFlashcardsFromFile(file)
    if (current !== reading) return

    const fitting = rows.filter((row) => !isTooLong(row))
    const duplicates = findDuplicates(fitting, flashcards.value)
    parsedCount.value = rows.length
    newRows.value = fitting.filter((_, i) => !duplicates.has(i))
    tooLongCount.value = rows.length - fitting.length

    if (uploadCount.value === 0) {
      uploadState.value = 'error'
      Log.error(LogTag.LOGIC, 'The file has no new flashcards')
      toaster.bakeError(nothingToUploadError())
    } else {
      uploadState.value = 'success'
    }
  } catch {
    if (current !== reading) return
    Log.error(LogTag.LOGIC, 'Failed to parse uploaded file')
    toaster.bakeError(userApiErrors.FLASHCARD__FILE_PARSE_FAILED)
    uploadState.value = 'error'
  }
}

function nothingToUploadError() {
  if (parsedCount.value === 0) return userApiErrors.FLASHCARD__FILE_EMPTY
  if (tooLongCount.value > 0) return userApiErrors.FLASHCARD__NOTHING_TO_UPLOAD
  return userApiErrors.FLASHCARD__ALL_DUPLICATES
}

async function upload() {
  if (!flashcardSet.value) return
  const setId = flashcardSet.value.id
  const today = currDay.value.chronodate

  const newFlashcards = newRows.value.map((r) => newFlashcard(r.frontSide, r.backSide, today))

  uploading.value = true
  const success = await createFlashcards(setId, newFlashcards)
    .then((created) => {
      flashcardSetStore.addExtra(setId)
      for (const flashcard of created) {
        flashcardStore.addNewFlashcard(flashcard)
        flashcardSetStore.incrementFlashcardsNumber(setId)
      }
      toaster.bakeSuccess(
        'Success',
        `${created.length} flashcard${created.length !== 1 ? 's' : ''} uploaded`,
        400,
      )
      return true
    })
    .catch((error) => {
      Log.error(
        LogTag.LOGIC,
        `Failed to bulk-create flashcards for FlashcardSet.id=${setId}`,
        error,
      )
      toaster.bakeError(userApiErrors.FLASHCARD__BULK_CREATION_FAILED, error.response?.data)
      return false
    })
    .finally(() => {
      uploading.value = false
    })

  if (success) {
    toggleStore.toggleFileUpload()
  }
}

async function createFlashcards(setId: number, newFlashcards: Flashcard[]): Promise<Flashcard[]> {
  const savedBefore = answerLost ? await findSaved(setId, newFlashcards) : undefined
  if (savedBefore) return savedBefore

  try {
    return (await sendFlashcardBulkCreationRequest(setId, newFlashcards)).data.flashcards
  } catch (error) {
    if (!isAxiosError(error) || error.response) throw error
    answerLost = true
    const saved = await findSaved(setId, newFlashcards)
    if (!saved) throw error
    return saved
  }
}

async function findSaved(
  setId: number,
  newFlashcards: Flashcard[],
): Promise<Flashcard[] | undefined> {
  const knownIds = new Set(flashcards.value.map(({ id }) => id))
  const added = (await sendFlashcardsGetRequest(setId)).filter(({ id }) => !knownIds.has(id))
  answerLost = false
  return findDuplicates(newFlashcards, added).size === newFlashcards.length ? added : undefined
}

function cancel() {
  reading++
  toggleStore.toggleFileUpload()
}

const unsubscribeFileSelected = eventStore.subscribe('flashcard-file:selected', (file) => {
  parseFile(file)
})

onUnmounted(() => {
  unsubscribeFileSelected()
  if (toggleStore.fileUploadOpen) cancel()
})
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  gap: 16px;
  padding: 10px 0;
}

.spinner-container {
  position: relative;
  width: 160px;
  height: 160px;
}

.spinner-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  font-size: 50px;
  pointer-events: none;
}

.spinner-icon--parsing {
  color: #3498db;
}

.spinner-icon--success {
  color: #10b981;
}

.spinner-icon--error {
  color: #ef4444;
}

.file-upload-spinner {
  --kinetic-ring-spinner--beam--color-1: #3498db;
  --kinetic-ring-spinner--beam--color-2: #3487bf;
}

.file-upload-spinner--success {
  --kinetic-ring-spinner--beam--color-freeze: #10b981;
}

.file-upload-spinner--error {
  --kinetic-ring-spinner--beam--color-freeze: #ef4444;
}

.info-section {
  min-height: 50px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.count-text {
  font-size: 1rem;
  color: #555;
}

.skipped-text {
  font-size: 0.875rem;
  color: #f59e0b;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}
</style>
