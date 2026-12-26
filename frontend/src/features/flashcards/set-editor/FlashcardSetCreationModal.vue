<template>
  <Modal
    title="New Flashcard Set"
    :visible="toggleStore.flashcardSetCreationOpen"
    :from-origin="!toggleStore.flashcardSetCreationInPlace"
    :focus-on="nameInput"
    :exit-button="cancelButton"
    :enter-button="createButton"
  >
    <div class="modal-main-area">
      <div class="modal-main-area--inner">
        <SmartInput
          ref="nameInput"
          v-model="name"
          type="text"
          :invalid="nameInvalid"
          placeholder="Name"
        />
        <ErrorText
          :errors="[
            {
              when: nameMaxLengthInvalid,
              text: 'Too long. Maximum 64 characters',
            },
            {
              when: nameRegexMismatch,
              text: 'Please use only letters, numbers, dashes, underscores, and spaces',
            },
          ]"
        />
      </div>
      <div class="modal-main-area--inner">
        <AwesomeContainer icon="fa-solid fa-globe" class="awesome-globe">
          <FuzzySelect
            id="language"
            v-model="language"
            :options="languages"
            :option-label="(lang) => lang.name"
            :invalid="languageInvalid"
            option-placeholder="Language"
            search-placeholder="Search..."
            :right-edge-shift="2"
          />
        </AwesomeContainer>
      </div>
    </div>
    <div class="modal-control-buttons">
      <ThemedButton ref="cancelButton" variant="off" text="Cancel" :on-click="cancel" auto-blur />
      <ThemedButton
        ref="createButton"
        variant="safe"
        text="Create"
        :on-click="create"
        :disabled="formInvalid"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import SmartInput from '@/shared/ui/inputs/SmartInput.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import FuzzySelect from '@/shared/ui/inputs/FuzzySelect.vue'
import AwesomeContainer from '@/shared/ui/layout/AwesomeContainer.vue'
import ErrorText from '@/shared/ui/hints/ErrorText.vue'
import { computed, ref, watch } from 'vue'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { helpers, maxLength, required } from '@vuelidate/validators'
import { useVuelidate } from '@vuelidate/core'
import type { Language } from '@/shared/language/language.ts'
import { storeToRefs } from 'pinia'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import { useFlashcardToggleStore } from '@/features/flashcards/flashcard-toggle-store.ts'
import { createFlashcardSet } from '@/features/flashcards/flashcard-logic.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { sendChronoSyncRequest } from '@/features/flashcards/chrono/chrono-api.ts'
import { sendFlashcardSetCreationRequest } from '@/features/flashcards/flashcard-set-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

import { selectedSetIdCookie } from '@/features/flashcards/cookies-ref.ts'

const toggleStore = useFlashcardToggleStore()
const toaster = useSpaceToaster()
const flashcardSetStore = useFlashcardSetStore()
const flashcardStore = useFlashcardStore()
const chronoStore = useChronoStore()
const languageStore = useLanguageStore()

const { languages } = storeToRefs(languageStore)

const name = ref('')
const nameInput = ref<HTMLElement>()
const language = ref<Language>()
const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const createButton = ref<InstanceType<typeof ThemedButton>>()

const validationRules = {
  name: {
    required,
    maxLength: maxLength(64),
    regex: helpers.regex(/^[A-Za-z0-9 _-]+$/),
  },
  language: { required },
}

const $v = useVuelidate(validationRules, {
  name: name,
  language: language,
})

const formInvalid = computed(() => $v.value.$errors.length > 0)
const nameInvalid = computed(() => $v.value.name.$errors.length > 0)
const nameMaxLengthInvalid = computed(
  () => $v.value.name.$errors.find((v) => v.$validator === 'maxLength') !== undefined,
)
const nameRegexMismatch = computed(
  () => $v.value.name.$errors.find((v) => v.$validator === 'regex') !== undefined,
)
const languageInvalid = computed(() => $v.value.language.$errors.length > 0)

function cancel() {
  toggleStore.toggleFlashcardSetCreation()
  resetState()
}

async function create() {
  $v.value.$touch()
  if (!formInvalid.value) {
    const created = await createNewFlashcardSet()
    if (created) {
      toggleStore.toggleFlashcardSetCreation()
      resetState()
    }
  }
}

async function createNewFlashcardSet(): Promise<boolean> {
  if (!name.value || !language.value) return false

  const newSet = createFlashcardSet(name.value, language.value)
  return await sendFlashcardSetCreationRequest(newSet)
    .then((response) => {
      selectedSetIdCookie.value = response.data.id
      flashcardSetStore.addSet(response.data)
      flashcardStore.loadState(response.data, [])
      return sendChronoSyncRequest(response.data.id)
    })
    .then((response) => {
      chronoStore.loadState(
        response.data.chronodays,
        response.data.currDay,
        response.data.dayStreak,
      )
      return true
    })
    .catch((error) => {
      Log.error(LogTag.LOGIC, `Failed to create FlashcardSet`, error.response?.data)
      toaster.bakeError(userApiErrors.FLASHCARD_SET__CREATION_FAILED, error.response?.data)
      return false
    })
}

function resetState() {
  name.value = ''
  language.value = undefined
  $v.value.$reset()
}

watch(name, () => {
  if (nameInvalid.value) {
    $v.value.name.$reset()
  }
})

watch(language, () => {
  if (languageInvalid.value) {
    $v.value.language.$reset()
  }
})
</script>

<style scoped>
.modal-main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: start;
  gap: 10px;
}

.modal-main-area--inner {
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
</style>
