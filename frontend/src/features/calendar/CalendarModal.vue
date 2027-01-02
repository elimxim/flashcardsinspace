<template>
  <Modal :visible="toggleStore.calendarOpen" label="Calendar" :on-exit="exit">
    <template #controls-center>
      <AwesomeButton
        v-if="hasAccess"
        class="awesome-danger"
        icon="fa-solid fa-circle-arrow-left"
        tooltip-position="bottom"
        tooltip="Back to the past"
        :on-click="goPrevDay"
        :disabled="!isDaySwitchPossible"
      />
      <AwesomeButton
        v-if="hasAccess"
        class="awesome-danger"
        icon="fa-solid fa-circle-arrow-right"
        tooltip-position="bottom"
        tooltip="Forward, into the future"
        :on-click="goNextDay"
        :disabled="!isDaySwitchPossible"
      />
    </template>
    <Calendar />
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/shared/ui/overlays/Modal.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import Calendar from '@/features/calendar/Calendar.vue'
import { computed } from 'vue'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { storeToRefs } from 'pinia'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useCalendarToggleStore } from '@/features/calendar/calendar-toggle-store.ts'
import {
  sendChronoSyncNextDay,
  sendChronoSyncPrevDay,
} from '@/features/flashcards/chrono/chrono-api.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useAuthStore, UserRole } from '@/shared/auth/auth-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

const toggleStore = useCalendarToggleStore()
const toaster = useSpaceToaster()
const chronoStore = useChronoStore()
const flashcardStore = useFlashcardStore()
const authStore = useAuthStore()

const { flashcardSet, isStarted } = storeToRefs(flashcardStore)

const hasAccess = computed(() => authStore.hasAccess(UserRole.COMMANDER))

function exit() {
  toggleStore.toggleCalendar()
}

async function goPrevDay() {
  if (!flashcardSet.value) return
  if (!chronoStore.canGoPrev()) return
  await sendChronoSyncPrevDay(flashcardSet.value.id)
    .then(() => window.location.reload())
    .catch((error) => {
      Log.log(LogTag.LOGIC, 'Failed to sync prev day:', error)
      toaster.bakeError(userApiErrors.SCHEDULE__PREV_FAILED, error.response?.data)
    })
}

async function goNextDay() {
  if (!flashcardSet.value) return
  if (!chronoStore.canGoNext()) return
  await sendChronoSyncNextDay(flashcardSet.value.id)
    .then(() => window.location.reload())
    .catch((error) => {
      Log.error(LogTag.LOGIC, 'Failed to sync next day:', error)
      toaster.bakeError(userApiErrors.SCHEDULE__NEXT_FAILED, error.response?.data)
    })
}

const isDaySwitchPossible = computed(() => isStarted.value)
</script>

<style scoped>
</style>
