<template>
  <form class="user-info" novalidate @submit.prevent>
    <div class="user-info-item">
      <AwesomeContainer icon="fa-solid fa-user-astronaut" class="user-info-icon">
        <SmartInput
          v-model="username"
          type="text"
          name="name"
          placeholder="Name"
          :invalid="usernameInvalid"
        />
      </AwesomeContainer>
      <ErrorText
        :show="usernameRegexMismatch"
        :errors="[
          {
            when: usernameRegexMismatch,
            text: 'Please use only letters, numbers, dashes, underscores, and spaces',
          },
          {
            when: usernameMaxLengthInvalid,
            text: 'This username is expanding faster than the universe! Please keep it under 64 characters',
          },
        ]"
      />
    </div>
    <div class="user-info-item">
      <AwesomeContainer icon="fa-solid fa-envelope" class="user-info-icon">
        <SmartInput
          v-model="userEmail"
          type="email"
          name="username"
          placeholder="Email"
          :invalid="userEmailInvalid"
          readonly
        />
      </AwesomeContainer>
      <ErrorText
        :when="userEmailWrongFormat"
        text="This email seems to be lost in a cosmic dust cloud. Please check the format"
      />
    </div>
    <div class="user-info-item">
      <AwesomeContainer icon="fa-solid fa-globe" class="user-info-icon">
        <FuzzySelect
          id="language"
          v-model="language"
          :options="languages"
          :option-label="(lang) => lang.name"
          :invalid="languageInvalid"
          option-placeholder="Language"
          search-placeholder="Search..."
        />
      </AwesomeContainer>
    </div>
    <ThemedButton
      text="Save"
      variant="calm"
      type="submit"
      class="user-info-save"
      :on-click="save"
      :disabled="!stateChanged || validationFailed"
      auto-blur
      fill-width
    />
    <div class="user-info-item select-text">
      Registered at: {{ user?.registeredAt ?? 'Unknown' }}
    </div>
    <div class="user-info-item select-text">Timezone: {{ user?.timezone ?? 'Unknown' }}</div>
  </form>
</template>

<script setup lang="ts">
import AwesomeContainer from '@/shared/ui/layout/AwesomeContainer.vue'
import SmartInput from '@/shared/ui/inputs/SmartInput.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import FuzzySelect from '@/shared/ui/inputs/FuzzySelect.vue'
import ErrorText from '@/shared/ui/hints/ErrorText.vue'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref, watch } from 'vue'
import { Language } from '@/shared/language/language.ts'
import { useVuelidate } from '@vuelidate/core'
import { email, helpers, maxLength, required } from '@vuelidate/validators'
import { sendUserUpdateRequest } from '@/shared/auth/user-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { User } from '@/shared/auth/user.ts'

const props = defineProps<{
  user: User | undefined
}>()

const authStore = useAuthStore()
const languageStore = useLanguageStore()
const toaster = useSpaceToaster()

const { languages } = storeToRefs(languageStore)

const username = ref(props.user?.name ?? 'Unknown')
const trimmedName = computed(() => username.value.trim())
const userEmail = ref(props.user?.email ?? 'Unknown')
const language = ref<Language | undefined>(languageStore.getLanguage(props.user?.languageId ?? -1))

const nameChanged = computed(() => trimmedName.value !== props.user?.name)
const languageChanged = computed(() => language.value?.id !== props.user?.languageId)
const stateChanged = computed(() => nameChanged.value || languageChanged.value)

const $v = useVuelidate(
  {
    username: {
      required,
      maxLength: maxLength(64),
      regex: helpers.regex(/^[A-Za-z0-9 _-]+$/),
    },
    userEmail: { required, email },
    language: { required },
  },
  {
    username: trimmedName,
    userEmail: userEmail,
    language: language,
  },
)

const validationFailed = computed(() => $v.value.$errors.length > 0)
const usernameInvalid = computed(() => $v.value.username.$errors.length > 0)
const usernameRegexMismatch = computed(
  () => $v.value.username.$errors.find((v) => v.$validator === 'regex') !== undefined,
)
const usernameMaxLengthInvalid = computed(
  () => $v.value.username.$errors.find((v) => v.$validator === 'maxLength') !== undefined,
)
const userEmailInvalid = computed(() => $v.value.userEmail.$errors.length > 0)
const userEmailWrongFormat = computed(
  () => $v.value.userEmail.$errors.find((v) => v.$validator === 'email') !== undefined,
)
const languageInvalid = computed(() => $v.value.language.$errors.length > 0)

async function save() {
  Log.log(LogTag.LOGIC, 'Saving user info...')
  $v.value.$touch()
  if (validationFailed.value) {
    Log.error(LogTag.LOGIC, 'User info is invalid')
    return
  }

  const typedName = username.value
  const pickedLanguage = language.value
  await sendUserUpdateRequest({
    name: nameChanged.value ? trimmedName.value : undefined,
    languageId: languageChanged.value ? language.value?.id : undefined,
  })
    .then((response) => {
      authStore.setUser(response.data)
      if (username.value === typedName) username.value = response.data.name
      if (language.value === pickedLanguage) {
        language.value = languageStore.getLanguage(response.data.languageId)
      }
      Log.log(LogTag.LOGIC, `User.id=${response.data.id} info saved`)
    })
    .catch((error) => {
      Log.error(LogTag.LOGIC, 'Failed to save user info: ', error)
      toaster.bakeError(userApiErrors.USER__UPDATING_FAILED, error.response?.data)
    })
}

watch(username, () => {
  if (usernameInvalid.value) {
    $v.value.username.$reset()
  }
})

watch(userEmail, () => {
  if (userEmailInvalid.value) {
    $v.value.userEmail.$reset()
  }
})

watch(language, () => {
  if (languageInvalid.value) {
    $v.value.language.$reset()
  }
})
</script>

<style scoped>
.user-info {
  flex: 0 0 auto;
  display: grid;
  grid-template-columns: 1fr;
  grid-template-rows: repeat(6, auto);
  grid-auto-flow: column;
  gap: 10px;
  max-width: 600px;
}

@media (max-width: 600px) {
  .user-info {
    max-width: 100%;
  }
}

.user-info-item {
  align-items: center;
}

.user-info-icon {
  --awesome-container--icon--color: var(--u-page--icon--color);
}

/* as wide as the inputs, next to the icons */
.user-info-save {
  --smart-button--width: auto;
  --smart-button--bg--disabled: rgb(from var(--palette--neutral) r g b / 0.12);
  margin-left: calc(40px + 1rem);
  margin-bottom: 10px;
}
</style>
