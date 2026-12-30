<template>
  <div :class="['page', 'flex-column', 'scroll-none', 'touch-none']">
    <ControlBar
      v-if="pendingEmail"
      :title="pendingEmail"
      center-title
      :center-title-padding="40"
      shadow
    >
      <template #left>
        <AwesomeButton
          icon="fa-solid fa-pen-to-square"
          class="control-bar-button"
          tooltip="Change email"
          tooltip-position="bottom-right"
          :on-click="changeEmail"
        />
      </template>
      <template #right>
        <AwesomeButton
          icon="fa-solid fa-right-from-bracket"
          class="control-bar-button"
          tooltip="Log out"
          tooltip-position="bottom-left"
          :on-click="logout"
        />
      </template>
    </ControlBar>
    <div class="verification-body padding-auto">
      <div v-if="cannotProceedPasswordReset" class="dead-end-section">
        <p class="instructions">Your session has expired. Please try again.</p>
        <div class="start-over-button-wrapper">
          <AwesomeButton
            icon="fa-solid fa-door-closed"
            label="Start over"
            class="start-over-button"
            :on-click="startOverPasswordReset"
            fill-space
            square
          />
        </div>
      </div>
      <div v-else class="verification-section">
        <p v-if="isRegistrationRequest" class="instructions instructions--title">
          Complete your registration.
        </p>
        <p v-else-if="isPasswordResetRequest" class="instructions instructions--title">
          Complete your password reset.
        </p>

        <p v-if="verificationResult === VerificationResult.SUCCESS" class="instructions">
          Your email has been verified.
        </p>
        <p v-else-if="verificationResult === VerificationResult.FOUND" class="instructions">
          Enter the verification code sent to your email. Haven't received it? Press
          <strong>↻</strong> to resend.
        </p>
        <p v-else-if="verificationResult === VerificationResult.NOT_FOUND" class="instructions">
          No valid verification code found. Press <strong>↻</strong> to request a new one.
        </p>
        <p
          v-else-if="verificationResult === VerificationResult.SESSION_EXPIRED"
          class="instructions"
        >
          Your session has expired. Press <strong>↻</strong> to request a new verification code.
        </p>
        <p v-else-if="verificationResult === VerificationResult.EXPIRED" class="instructions">
          The verification code has expired. Press <strong>↻</strong> to request a new one.
        </p>
        <p v-else-if="verificationResult === VerificationResult.INVALID" class="instructions">
          Invalid verification code. Please try again.
        </p>
        <p v-else-if="verificationResult === VerificationResult.USED" class="instructions">
          The verification code has been used. Press <strong>↻</strong> to request a new one.
        </p>
        <p v-else-if="verificationResult === VerificationResult.LOCKED" class="instructions">
          You have reached the maximum number of attempts. Press <strong>↻</strong> to request a new
          one.
        </p>
        <p v-else-if="verificationResult === VerificationResult.LIMITED" class="instructions">
          You have requested too many verification codes. Please try again in a few hours.
        </p>
        <p v-else-if="codeResent" class="instructions">
          A new verification code has been sent to your email. Please check your inbox and enter the
          code below.
        </p>
        <p v-else class="instructions">
          Enter the verification code sent to your email. Haven't received it? Press
          <strong>↻</strong> to resend.
        </p>

        <div class="control-device">
          <CodeVerificationDevice
            ref="ccd"
            :attempts="attempts"
            :verify-code="verifyCode"
            :resend-code="resendCode"
          />
        </div>
      </div>
    </div>
  </div>
  <SpaceToast />
</template>

<script setup lang="ts">
import SpaceToast from '@/shared/ui/toasts/SpaceToast.vue'
import CodeVerificationDevice from '@/features/auth/CodeVerificationDevice.vue'
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import { computed, onMounted, ref } from 'vue'
import {
  sendVerificationCodeRequest,
  sendVerificationContextRequest,
  sendVerificationRequest,
  VerificationIntentResponse,
} from '@/features/auth/auth-api.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import {
  parseVerificationType,
  toVerificationCodeResult,
  VerificationResult,
  VerificationType,
  whoAmI,
} from '@/shared/auth/auth-logic.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'

const props = withDefaults(
  defineProps<{
    type?: VerificationType
  }>(),
  {
    type: undefined,
  },
)

const router = useRouter()
const toaster = useSpaceToaster()
const authStore = useAuthStore()
const { user, isEmailVerified } = storeToRefs(authStore)

const verificationType = ref(props.type)
const attempts = ref(0)
const codeResent = ref(false)
const verificationResult = ref<VerificationResult | undefined>()
const ccd = ref<InstanceType<typeof CodeVerificationDevice>>()

const isRegistrationRequest = computed(
  () => verificationType.value === VerificationType.REGISTRATION_REQUEST,
)

const isPasswordResetRequest = computed(
  () => verificationType.value === VerificationType.PASSWORD_RESET_REQUEST,
)

const pendingEmail = computed(() => {
  if (isPasswordResetRequest.value || isEmailVerified.value) return undefined
  return user.value?.email
})

const cannotProceedPasswordReset = computed(() => {
  const isSessionExpired = verificationResult.value === VerificationResult.SESSION_EXPIRED
  return isPasswordResetRequest.value && isSessionExpired
})

function startOverPasswordReset() {
  router.push({ name: routeNames.emailConfirmation })
}

async function changeEmail() {
  await router.push({ name: routeNames.emailChange })
}

async function logout() {
  await router.push({ name: routeNames.logout })
}

async function verifyCode(code: string): Promise<void> {
  await sendVerificationCodeRequest(code)
    .then(async (response) => {
      await processVerificationResponse(response.data)
    })
    .catch(async (error) => {
      toaster.bakeError(userApiErrors.VERIFICATION__CODE_FAILED, error.response?.data)
      Log.error(LogTag.LOGIC, 'Failed to test verification code', error)
      await ccd.value?.triggerFailure()
    })
}

async function resendCode(): Promise<void> {
  await sendVerificationRequest()
    .then(async (response) => {
      if (response.data.result === VerificationResult.SKIPPED) {
        await onSuccess()
        return
      }
      attempts.value = 0
      ccd.value?.triggerIdle()
      codeResent.value = true
      verificationResult.value = undefined
    })
    .catch(async (error) => {
      Log.error(LogTag.LOGIC, 'Failed to resend verification code', error)
      if (error.response?.status === 429) {
        toaster.bakeError(userApiErrors.VERIFICATION__TOO_MANY_REQUESTS, error.response?.data)
        // the last code that was sent still works
        if (attempts.value < 3) ccd.value?.triggerIdle()
        else ccd.value?.lock()
      } else if (error.response?.status === 401 && isPasswordResetRequest.value) {
        verificationResult.value = VerificationResult.SESSION_EXPIRED
      } else if (error.response?.status === 401 && (await whoAmI()) && isEmailVerified.value) {
        // the email was verified in another tab
        await router.push({ name: routeNames.user })
      } else {
        toaster.bakeError(userApiErrors.VERIFICATION__REQUEST_FAILED, error.response?.data)
        ccd.value?.triggerFailure()
      }
    })
  console.log('after resend code')
}

async function processVerificationResponse(response: VerificationIntentResponse) {
  Log.log(LogTag.LOGIC, `Verification response: ${JSON.stringify(response)}`)
  if (response.type) {
    verificationType.value = parseVerificationType(response.type)
  }

  const result = toVerificationCodeResult(response.result)
  switch (result) {
    case VerificationResult.LIMITED:
      attempts.value = response.attempts ?? 3
      await ccd.value?.triggerFailure()
      ccd.value?.lock()
      verificationResult.value = result
      break
    case VerificationResult.LOCKED:
    case VerificationResult.SESSION_EXPIRED:
    case VerificationResult.EXPIRED:
    case VerificationResult.USED:
    case VerificationResult.NOT_FOUND:
      attempts.value = response.attempts ?? 3
      await ccd.value?.triggerFailure()
      ccd.value?.switchOff()
      verificationResult.value = result
      break
    case VerificationResult.INVALID:
      attempts.value = response.attempts ?? attempts.value
      await ccd.value?.triggerFailure()
      verificationResult.value = result
      break
    case VerificationResult.SUCCESS:
      attempts.value = response.attempts ?? attempts.value
      await ccd.value?.triggerSuccess()
      verificationResult.value = result
      await onSuccess()
      break
    case VerificationResult.FOUND:
      attempts.value = response.attempts ?? 0
      verificationResult.value = result
      break
    default:
      ccd.value?.triggerIdle()
      break
  }
}

async function onSuccess() {
  Log.log(LogTag.LOGIC, 'Code confirmed')
  if (verificationType.value === VerificationType.REGISTRATION_REQUEST) {
    if (authStore.isAuthenticated) {
      authStore.setEmailVerified()
      await router.push({ name: routeNames.user })
    } else {
      Log.error(LogTag.LOGIC, 'Email verified but user is not authenticated')
      await whoAmI().then((success) => {
        if (success) {
          authStore.setEmailVerified()
        }
      })
    }
  } else if (verificationType.value === VerificationType.PASSWORD_RESET_REQUEST) {
    await router.push({ name: routeNames.passwordReset })
  } else {
    toaster.bakeError(userApiErrors.VERIFICATION__UNKNOWN_TYPE)
    Log.error(LogTag.LOGIC, `Unknown verification intent: ${verificationType.value}`)
  }
}

onMounted(async () => {
  await sendVerificationContextRequest()
    .then(async (response) => {
      await processVerificationResponse(response.data)
    })
    .catch((error) => {
      toaster.bakeError(userApiErrors.VERIFICATION__CONTEXT_FAILED, error.response?.data)
      Log.error(LogTag.LOGIC, 'Failed to get verification code context', error)
    })
})
</script>

<style scoped>
.verification-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.verification-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  gap: 0.5rem;
}

.dead-end-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1rem;
  margin: auto;
}

.start-over-button-wrapper {
  width: 120px;
  height: 120px;
}

.start-over-button {
  --awesome-button--icon--size: 80px;
  --awesome-button--bg: linear-gradient(135deg, rgb(113, 91, 145) 0%, rgb(83, 110, 125) 100%);
  --awesome-button--bg--hover: linear-gradient(
    135deg,
    rgb(161, 130, 205) 0%,
    rgb(137, 180, 204) 100%
  );
  --awesome-button--border: 1px solid var(--cp--border-color);
  --awesome-button--border-radius: 22px;
}

.instructions {
  text-align: center;
  font-size: clamp(0.8rem, 2vw, 1rem);
  letter-spacing: 0.02rem;
  text-wrap: balance;
  color: #fdfbff;
  margin: 0;
}

.instructions--title {
  font-size: clamp(1rem, 2vw, 1.2rem);
}

.instructions strong {
  color: #ff0000;
  font-style: normal;
  font-weight: 600;
}

.control-device {
  height: 75dvh;
  width: 90vw;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
