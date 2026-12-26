<template>
  <div class="launch-schedule-menu">
    <span class="launch-schedule-menu-title">{{ title }}</span>
    <div class="launch-schedule-menu-row">
      <div v-if="nextRunAt" class="launch-schedule-menu-next-run">
        <SidebarDisplay>{{ formatTime(nextRunAt) }}</SidebarDisplay>
        <div class="launch-schedule-menu-countdown">
          <span class="launch-schedule-menu-in">in</span>
          <SidebarDisplay>{{ formatCountdown(nextRunAt, now) }}</SidebarDisplay>
        </div>
      </div>
      <SidebarDisplay v-else class="launch-schedule-menu-status" :faded="loaded && !task">
        <font-awesome-icon
          v-if="task?.status === UserTaskStatus.FROZEN"
          icon="fa-solid fa-snowflake"
        />
        {{ statusText }}
      </SidebarDisplay>
      <SidebarAwesomeButton
        icon="fa-solid fa-gear"
        tooltip="Configure Schedule"
        tooltip-position="bottom-left"
        :disabled="!loaded || (isEmpty && !task)"
        :on-click="toggleStore.toggleLaunchSchedule"
      />
    </div>
  </div>
  <SidebarPartition />
</template>

<script setup lang="ts">
import SidebarAwesomeButton from '@/features/gallery/sidebar/SidebarAwesomeButton.vue'
import SidebarDisplay from '@/features/gallery/sidebar/SidebarDisplay.vue'
import { UserTaskStatus } from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import { useLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { storeToRefs } from 'pinia'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import SidebarPartition from '@/features/gallery/sidebar/SidebarPartition.vue'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'

const MINUTE_MS = 60_000
const HOUR_MS = 60 * MINUTE_MS
const DAY_MS = 24 * HOUR_MS

const flashcardStore = useFlashcardStore()
const launchScheduleStore = useLaunchScheduleStore()
const toggleStore = useGalleryToggleStore()

const { isEmpty } = storeToRefs(flashcardStore)
const { task, state, loaded } = storeToRefs(launchScheduleStore)

const now = ref(new Date())

let clock: ReturnType<typeof setInterval> | undefined

const nextRunAt = computed(() => {
  if (!task.value || task.value.status === UserTaskStatus.FROZEN) return null
  return state.value?.nextRunAt ?? null
})

const title = computed(() => (nextRunAt.value ? formatDay(nextRunAt.value, now.value) : 'Schedule'))

const statusText = computed(() => {
  if (!loaded.value) return ''
  if (task.value?.status === UserTaskStatus.FROZEN) return 'Frozen'
  return 'Nothing scheduled'
})

/** "9:00 AM", "12:30 PM" in the browser's timezone: the 12-hour clock the Launch Schedule modal picks times on */
function formatTime(date: Date): string {
  const hours = date.getHours() % 12 || 12
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${hours}:${minutes} ${date.getHours() < 12 ? 'AM' : 'PM'}`
}

function startOfDay(date: Date): number {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
}

/** "Today", "Tomorrow", "Yesterday", or a short weekday within a week, a short date otherwise */
function formatDay(date: Date, now: Date): string {
  const days = Math.round((startOfDay(date) - startOfDay(now)) / DAY_MS)
  if (days === 0) return 'Today'
  if (days === 1) return 'Tomorrow'
  if (days === -1) return 'Yesterday'
  if (days > 1 && days < 7) return date.toLocaleDateString('en-US', { weekday: 'short' })
  const sameYear = date.getFullYear() === now.getFullYear()
  return date.toLocaleDateString('en-US', {
    day: 'numeric',
    month: 'short',
    year: sameYear ? undefined : 'numeric',
  })
}

/** "25m", "14h", "3d"; "<1m" from a minute before until the engine picks it up */
function formatCountdown(date: Date, now: Date): string {
  const ms = date.getTime() - now.getTime()
  if (ms < MINUTE_MS) return '<1m'
  if (ms < HOUR_MS) return `${Math.floor(ms / MINUTE_MS)}m`
  if (ms < 2 * DAY_MS) return `${Math.floor(ms / HOUR_MS)}h`
  return `${Math.floor(ms / DAY_MS)}d`
}

onMounted(() => {
  clock = setInterval(() => (now.value = new Date()), 30_000)
})

onUnmounted(() => {
  clearInterval(clock)
})
</script>

<style scoped>
.launch-schedule-menu {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.launch-schedule-menu-title {
  color: #e6e8f0;
  font-size: clamp(0.9rem, 2vh, 1rem);
}

.launch-schedule-menu-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.launch-schedule-menu-next-run,
.launch-schedule-menu-status {
  flex: 1;
  min-width: 0;
}

.launch-schedule-menu-next-run {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.launch-schedule-menu-next-run > *,
.launch-schedule-menu-countdown > .sidebar-display {
  flex: 1;
  min-width: 0;
}

.launch-schedule-menu-countdown {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.launch-schedule-menu-in {
  color: #e6e8f0;
}
</style>
