<template>
  <div
    :class="[
      'page',
      'page--bg--light',
      'flex-column',
      'flex-center',
      'padding-auto',
      'scrollbar-hidden',
    ]"
  >
    <div class="auth-container" :class="{ 'auth-container--error': formInvalid }">
      <form class="auth-form" novalidate @submit.prevent>
        <SmartInput
          id="email"
          v-model="newEmail"
          type="email"
          name="email"
          autocomplete="email"
          :invalid="newEmailInvalid"
          placeholder="New Email"
        />
        <ErrorText
          :errors="[
            {
              when: newEmailWrongFormat,
              text: 'This email seems to be lost in a cosmic dust cloud. Please check the format',
            },
            {
              when: newEmailUnchanged,
              text: 'This is the email you already have. Please enter a different one',
            },
          ]"
        />
        <ThemedButton
          variant="calm"
          text="Send Code"
          type="submit"
          :on-click="changeEmail"
          :disabled="formInvalid"
          auto-blur
          fill-width
        />
        <ThemedButton
          variant="off"
          text="Cancel"
          type="button"
          :on-click="cancel"
          auto-blur
          fill-width
        />
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import SmartInput from '@/shared/ui/inputs/SmartInput.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import ErrorText from '@/shared/ui/hints/ErrorText.vue'
import { computed, ref } from 'vue'
import { useVuelidate } from '@vuelidate/core'
import { email, helpers, required } from '@vuelidate/validators'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { sendEmailChangeRequest } from '@/features/auth/auth-api.ts'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import {
  isLoggedIn,
  VerificationResult,
  VerificationType,
} from '@/shared/auth/auth-logic.ts'

const router = useRouter()
const toaster = useSpaceToaster()
const authStore = useAuthStore()

const newEmail = ref('')

const normalizedEmail = computed(() => newEmail.value.trim().toLowerCase())

const differentEmail = helpers.withParams({ type: 'different' }, () => {
  return normalizedEmail.value !== authStore.user?.email
})

const $v = useVuelidate(
  {
    newEmail: { required, email, differentEmail },
  },
  {
    newEmail: newEmail,
  },
)

const formInvalid = computed(() => $v.value.$errors.length > 0)
const newEmailInvalid = computed(() => $v.value.newEmail.$errors.length > 0)
const newEmailWrongFormat = computed(
  () => $v.value.newEmail.$errors.find((v) => v.$validator === 'email') !== undefined,
)
const newEmailUnchanged = computed(
  () => $v.value.newEmail.$errors.find((v) => v.$validator === 'differentEmail') !== undefined,
)

async function cancel() {
  await router.push({ name: routeNames.codeVerification })
}

async function changeEmail() {
  $v.value.$touch()
  if (formInvalid.value) {
    Log.error(LogTag.LOGIC, 'The form is invalid')
    return
  }

  await sendEmailChangeRequest(normalizedEmail.value)
    .then(async (response) => {
      authStore.setEmail(normalizedEmail.value)
      if (response.data.result === VerificationResult.SKIPPED) {
        authStore.setEmailVerified()
        await router.push({ name: routeNames.user })
      } else {
        await router.push({
          name: routeNames.codeVerification,
          query: { type: VerificationType.REGISTRATION_REQUEST },
        })
      }
    })
    .catch(async (error) => {
      Log.error(LogTag.LOGIC, 'Failed to change the email', error)
      const data = error.response?.data
      if (error.response?.status === 409 && (await isLoggedIn()) && authStore.isEmailVerified) {
        // the email was verified in another tab
        await router.push({ name: routeNames.user })
      } else if (error.response?.status === 409) {
        toaster.bakeError(userApiErrors.USER__ALREADY_EXISTS, data)
      } else if (error.response?.status === 429) {
        toaster.bakeError(userApiErrors.VERIFICATION__TOO_MANY_REQUESTS, data)
      } else {
        toaster.bakeError(userApiErrors.VERIFICATION__EMAIL_CHANGE_FAILED, data)
      }
    })
}
</script>
