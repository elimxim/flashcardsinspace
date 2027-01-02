<template>
  <Modal
    title="Flashcard Set Settings"
    :visible="toggleStore.flashcardSetSettingsOpen"
    :focus-on="nameInput"
    :exit-button="cancelButton"
    :enter-button="updateButton"
    :delete-button="removeButton"
  >
    <div class="modal-main-area">
      <div class="modal-main-area--inner">
        <SmartInput
          ref="nameInput"
          v-model="newName"
          type="text"
          :invalid="curNameInvalid"
          placeholder="Name"
        />
        <ErrorText
          :errors="[
            {
              when: curNameMaxLengthInvalid,
              text: 'Too long. Maximum 64 characters',
            },
            {
              when: curNameRegexMismatch,
              text: 'Please use only letters, numbers, dashes, underscores, and spaces',
            },
          ]"
        />
      </div>
      <div class="modal-main-area--inner">
        <AwesomeContainer icon="fa-solid fa-globe" class="awesome-globe">
          <FuzzySelect
            id="language"
            v-model="newLanguage"
            :options="languages"
            :option-label="(lang) => lang.name"
            option-placeholder="Language"
            search-placeholder="Search..."
            :right-edge-shift="2"
          />
        </AwesomeContainer>
      </div>
      <div class="modal-main-area--toggle">
        <Toggle v-model="newSuspended" size="L" reverse :disabled="!isStarted">
          <span class="toggle-label"> Suspended (vacation mode 🌴) </span>
        </Toggle>
      </div>
      <div class="modal-main-area--actions">
        <FlashcardSetImportExport @file-selected="cancel" />
      </div>
    </div>
    <div class="modal-control-buttons">
      <ThemedButton
        ref="cancelButton"
        variant="off"
        text="Cancel"
        :on-click="cancel"
        :disabled="saving || removing"
        auto-blur
      />
      <ThemedButton
        ref="removeButton"
        variant="danger"
        text="Remove"
        :hold-time="4"
        :on-click="remove"
        :disabled="saving"
        auto-blur
      />
      <ThemedButton
        ref="updateButton"
        variant="calm"
        text="Save"
        :on-click="update"
        :disabled="!stateChanged || formInvalid || removing"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import SmartInput from '@/shared/ui/inputs/SmartInput.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import Toggle from '@/shared/ui/inputs/Toggle.vue'
import FuzzySelect from '@/shared/ui/inputs/FuzzySelect.vue'
import AwesomeContainer from '@/shared/ui/layout/AwesomeContainer.vue'
import ErrorText from '@/shared/ui/hints/ErrorText.vue'
import FlashcardSetImportExport from '@/features/flashcards/file/FlashcardSetImportExport.vue'
import { computed, ref, watch } from 'vue'
import { helpers, maxLength, required } from '@vuelidate/validators'
import { useVuelidate } from '@vuelidate/core'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { storeToRefs } from 'pinia'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { Language } from '@/shared/language/language.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import {
  type FlashcardSetChanges,
  sendFlashcardSetRemovalRequest,
  sendFlashcardSetSuspendRequest,
  sendFlashcardSetUpdateRequest,
} from '@/features/flashcards/flashcard-set-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { flashcardSetStatuses } from '@/features/flashcards/flashcard-logic.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

const emit = defineEmits<{ removed: [setId: number] }>()

const toggleStore = useFlashcardToggleStore()
const toaster = useSpaceToaster()
const languageStore = useLanguageStore()
const flashcardSetStore = useFlashcardSetStore()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()

const { languages } = storeToRefs(languageStore)
const { flashcardSet, isStarted } = storeToRefs(flashcardStore)
const { dayStreak } = storeToRefs(chronoStore)

const language = computed(() => languageStore.getLanguage(flashcardSet.value?.languageId ?? -1))
const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const removeButton = ref<InstanceType<typeof ThemedButton>>()
const updateButton = ref<InstanceType<typeof ThemedButton>>()
const nameInput = ref<HTMLElement>()
const newName = ref<string | undefined>(flashcardSet.value?.name)
const trimmedName = computed(() => newName.value?.trim())
const newLanguage = ref<Language | undefined>(language.value)
const newSuspended = ref<boolean>(flashcardSet.value?.status === flashcardSetStatuses.SUSPENDED)
const wasSuspended = computed(() => flashcardSet.value?.status === flashcardSetStatuses.SUSPENDED)
const saving = ref(false)
const removing = ref(false)
const becameSuspended = computed(() => !wasSuspended.value && newSuspended.value)

const nameChanged = computed(() => flashcardSet.value?.name !== trimmedName.value)
const languageChanged = computed(() => language.value !== newLanguage.value)
const suspendedChanged = computed(() => wasSuspended.value !== newSuspended.value)
const stateChanged = computed(
  () => nameChanged.value || languageChanged.value || suspendedChanged.value,
)

const validationRules = {
  name: {
    required,
    maxLength: maxLength(64),
    regex: helpers.regex(/^[A-Za-z0-9 _-]+$/),
  },
}

const $v = useVuelidate(validationRules, { name: trimmedName })

const formInvalid = computed(() => $v.value.$errors.length > 0)
const curNameInvalid = computed(() => $v.value.name.$errors.length > 0)
const curNameMaxLengthInvalid = computed(
  () => $v.value.name.$errors.find((v) => v.$validator === 'maxLength') !== undefined,
)
const curNameRegexMismatch = computed(
  () => $v.value.name.$errors.find((v) => v.$validator === 'regex') !== undefined,
)

function cancel() {
  toggleStore.toggleFlashcardSetSettings()
  resetState()
}

async function remove() {
  if (!flashcardSet.value) return

  const removedSet = flashcardSet.value
  removing.value = true
  try {
    const removed = await removeFlashcardSet(removedSet.id)
    if (removed) {
      toggleStore.toggleFlashcardSetSettings()
      resetState()
      flashcardSetStore.removeSet(removedSet)
      emit('removed', removedSet.id)
      toaster.bakeSuccess('Success', 'Flashcard Set removed', 400)
    }
  } finally {
    removing.value = false
  }
}

async function update() {
  if (stateChanged.value) {
    $v.value.$touch()
    if (!formInvalid.value) {
      saving.value = true
      try {
        const updated = await updateFlashcardSet()
        if (updated) {
          toggleStore.toggleFlashcardSetSettings()
          resetState()
        }
      } finally {
        saving.value = false
      }
    }
  }
}

function resetState() {
  $v.value.$reset()
  newName.value = flashcardSet.value?.name
  newLanguage.value = language.value
  newSuspended.value = flashcardSet.value?.status === flashcardSetStatuses.SUSPENDED
}

async function removeFlashcardSet(setId: number): Promise<boolean> {
  return await sendFlashcardSetRemovalRequest(setId)
    .then(() => true)
    .catch((error) => {
      // already removed: in another tab, or by a request whose response got lost
      if (error.response?.status === 404) return true
      Log.error(LogTag.LOGIC, `Failed to remove FlashcardSet.id=${setId}`, error)
      toaster.bakeError(userApiErrors.FLASHCARD_SET__REMOVING_FAILED, error.response?.data)
      return false
    })
}

async function updateFlashcardSet(): Promise<boolean> {
  if (!flashcardSet.value) return false

  // only what was edited, to keep what was changed in another tab
  const setId = flashcardSet.value.id
  const changes: FlashcardSetChanges = {}
  if (nameChanged.value) changes.name = trimmedName.value
  if (languageChanged.value) changes.languageId = newLanguage.value?.id
  if (suspendedChanged.value) {
    changes.status = newSuspended.value
      ? flashcardSetStatuses.SUSPENDED
      : flashcardSetStatuses.ACTIVE
  }

  if (becameSuspended.value) {
    return await sendFlashcardSetSuspendRequest(setId, changes)
      .then((response) => {
        flashcardSetStore.updateSet(response.data.flashcardSet)
        flashcardStore.changeSet(response.data.flashcardSet)
        chronoStore.loadState(response.data.chronodays, response.data.currDay, dayStreak.value)
        return true
      })
      .catch((error) => {
        Log.error(LogTag.LOGIC, `Failed to suspend FlashcardSet.id=${setId}`, error)
        toaster.bakeError(userApiErrors.FLASHCARD_SET__SUSPENDING_FAILED, error.response?.data)
        return false
      })
  } else {
    return await sendFlashcardSetUpdateRequest(setId, changes)
      .then((response) => {
        flashcardSetStore.updateSet(response.data)
        flashcardStore.changeSet(response.data)
        return true
      })
      .catch((error) => {
        Log.error(LogTag.LOGIC, `Failed to update FlashcardSet.id=${setId}`, error)
        toaster.bakeError(userApiErrors.FLASHCARD_SET__UPDATING_FAILED, error.response?.data)
        return false
      })
  }
}

watch(flashcardSet, (newVal) => {
  newName.value = newVal?.name
  newSuspended.value = newVal?.status === flashcardSetStatuses.SUSPENDED
})

watch(language, (newVal) => {
  newLanguage.value = newVal
})

watch(newName, () => {
  if (curNameInvalid.value) {
    $v.value.name.$reset()
  }
})
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 10px;
}

.modal-main-area--inner {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.modal-main-area--toggle {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 8px;
  padding-right: 2px;
}

.modal-main-area--actions {
  width: 100%;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}

.toggle-label {
  font-size: 1rem;
  color: #45454a;
  line-height: 1.5;
  display: inline-block;
  vertical-align: middle;
  text-wrap: nowrap;
}
</style>
