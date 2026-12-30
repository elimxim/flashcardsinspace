<template>
  <div :class="['page', 'page--bg--light', 'flex-column', 'padding-auto', 'scrollbar-hidden']">
    <section class="logout-card" aria-live="polite">
      <template v-if="status === 'logging-out'">
        <h1>Returning to Earth…</h1>
        <p>We’re logging you out. Please stay on board until we touch down.</p>
      </template>
      <template v-else-if="status === 'failed'">
        <h1>Houston, we have a problem — you’re still logged in</h1>
        <p>
          We couldn’t reach Mission Control to log you out. Please check your connection and try
          again.
        </p>
        <SmartButton class="logout-button" text="Try again" :on-click="logOut" />
      </template>
      <template v-else>
        <h1>Mission complete — you’re safely logged out</h1>
        <FilmCountdown v-model="secondsLeft" @done="goToLogin" />
        <span class="logout-redirect" role="timer">
          Preparing next launch window… redirecting to Login in {{ secondsLeft }}s
        </span>
        <SmartButton class="logout-button" text="Log in now" :on-click="goToLogin" />
      </template>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { announceLogout } from '@/shared/auth/session-broadcast.ts'
import { sendLogoutRequest } from '@/features/auth/auth-api.ts'
import FilmCountdown from '@/features/auth/FilmCountdown.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import { Log, LogTag } from '@/shared/logger/logger.ts'

const authStore = useAuthStore()

const secondsLeft = ref(10)
const status = ref<'logging-out' | 'logged-out' | 'failed'>('logging-out')

function goToLogin() {
  window.location.href = '/login'
}

async function logOut() {
  status.value = 'logging-out'
  const wasLoggedIn = authStore.isAuthenticated
  try {
    await sendLogoutRequest()
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to log out: ', error)
    status.value = 'failed'
    return
  }

  if (wasLoggedIn) {
    announceLogout()
    window.location.reload()
    return
  }

  status.value = 'logged-out'
}

onMounted(logOut)
</script>

<style scoped>
.logout-card {
  margin: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 0.25rem;
  background: transparent;
}

.logout-card h1 {
  font-size: clamp(1rem, 2vw, 1.5rem);
  font-weight: 600;
  letter-spacing: 0.02em;
}

.logout-card p {
  font-size: clamp(0.8rem, 2vw, 1rem);
  font-weight: 400;
  letter-spacing: 0.02em;
}

.logout-button {
  --smart-button--width: 140px;
  --smart-button--title--color: var(--film-countdown--bg);
  --smart-button--title--color--hover: var(--film-countdown--bg);
  --smart-button--bg: var(--film-countdown--color);
  --smart-button--bg--hover: var(--film-countdown--color--hover);
  --smart-button--bg--loading: var(--film-countdown--color--muted);
  --smart-button--spinner--color: var(--film-countdown--color);
  margin-top: 1rem;
}

.logout-redirect {
  margin-top: 1rem;
  font-size: clamp(0.8rem, 1.5vw, 0.9rem);
  font-weight: 500;
  letter-spacing: 0.02em;
  font-variant-numeric: tabular-nums;
}
</style>
