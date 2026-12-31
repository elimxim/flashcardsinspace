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
          id="password"
          v-model="newPassword"
          type="password"
          name="new-password"
          autocomplete="new-password"
          :invalid="newPasswordInvalid"
          placeholder="Password"
        />
        <ErrorText
          :errors="[
            {
              when: newPasswordMinLengthInvalid,
              text: 'Your password must be stronger than a piece of space junk. Please use 6 or more characters',
            },
            {
              when: newPasswordMaxLengthInvalid,
              text: 'This secret is expanding faster than the universe! Please keep it under 64 characters',
            },
            {
              when: newPasswordCharsInvalid,
              text: 'Alien symbols detected! Please use only English letters, digits, spaces and keyboard symbols like !@#$%',
            },
          ]"
        />
        <SmartInput
          id="confirm-password"
          v-model="confirmedPassword"
          type="password"
          name="new-password"
          autocomplete="new-password"
          :invalid="confirmPasswordInvalid"
          placeholder="Confirm Password"
        />
        <ErrorText
          :when="confirmPasswordMismatch"
          text="The passwords do not match. Please try again"
        />
        <ThemedButton
          variant="calm"
          text="Submit"
          type="submit"
          :on-click="changePassword"
          :disabled="formInvalid"
          auto-blur
          fill-width
        />
        <p class="auth-link">
          Changed your mind mid-flight?
          <router-link to="/login" @click="cancelReset">Login</router-link>
        </p>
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
import { helpers, maxLength, minLength, required } from '@vuelidate/validators'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import {
  sendPasswordResetCancelRequest,
  sendPasswordResetRequest,
} from '@/features/auth/auth-api.ts'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

const router = useRouter()
const toaster = useSpaceToaster()

const newPassword = ref('')
const confirmedPassword = ref('')

const passwordConfirmed = helpers.withParams({ type: 'confirmed' }, (value) => {
  if (!value) return true
  return value === newPassword.value
})

const $v = useVuelidate(
  {
    newPassword: {
      required,
      minLength: minLength(6),
      maxLength: maxLength(64),
      chars: helpers.regex(/^[A-Za-z0-9 !"#$%&'()*+,./:;<=>?@[\\\]^_`{|}~-]+$/),
    },
    confirmPassword: { required, passwordConfirmed },
  },
  {
    newPassword: computed(() => newPassword.value.trim()),
    confirmPassword: confirmedPassword,
  },
)

const formInvalid = computed(() => $v.value.$errors.length > 0)
const newPasswordInvalid = computed(() => $v.value.newPassword.$errors.length > 0)
const newPasswordMinLengthInvalid = computed(
  () => $v.value.newPassword.$errors.find((v) => v.$validator === 'minLength') !== undefined,
)
const newPasswordMaxLengthInvalid = computed(
  () => $v.value.newPassword.$errors.find((v) => v.$validator === 'maxLength') !== undefined,
)
const newPasswordCharsInvalid = computed(
  () => $v.value.newPassword.$errors.find((v) => v.$validator === 'chars') !== undefined,
)
const confirmPasswordInvalid = computed(() => $v.value.confirmPassword.$errors.length > 0)
const confirmPasswordMismatch = computed(
  () =>
    $v.value.confirmPassword.$errors.find((v) => v.$validator === 'passwordConfirmed') !==
    undefined,
)

async function changePassword() {
  $v.value.$touch()
  if (formInvalid.value) {
    Log.error(LogTag.LOGIC, 'The form is invalid')
    return
  }

  await sendPasswordResetRequest(newPassword.value)
    .then(async () => {
      await router.push({ name: routeNames.login })
    })
    .catch(async (error) => {
      Log.error(LogTag.LOGIC, 'Failed to reset the password', error)
      if (error.response?.status === 401) {
        toaster.bakeError(userApiErrors.PASSWORD_RESET__EXPIRED, error.response?.data)
        await router.push({ name: routeNames.emailConfirmation })
      } else {
        toaster.bakeError(userApiErrors.PASSWORD_RESET__FAILED, error.response?.data)
      }
    })
}

function cancelReset() {
  sendPasswordResetCancelRequest().catch((error) => {
    Log.error(LogTag.LOGIC, 'Failed to cancel the password reset', error)
  })
}
</script>
