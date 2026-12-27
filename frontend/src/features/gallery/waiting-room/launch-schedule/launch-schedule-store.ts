import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  type FlashcardsLaunchTask,
  type UserTaskLimits,
  type UserTaskState,
} from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'

const DEFAULT_LIMITS: UserTaskLimits = {
  maxPerDay: 1,
  scheduleStepMinutes: 10,
  minScheduleGapMinutes: 60,
}

export const useLaunchScheduleStore = defineStore('launch-schedule', () => {
  const setId = ref<number>()
  const task = ref<FlashcardsLaunchTask>()
  const state = ref<UserTaskState>()
  const limits = ref<UserTaskLimits>(DEFAULT_LIMITS)
  const loaded = ref(false)

  function startLoading(newSetId: number) {
    setId.value = newSetId
  }

  function loadState(
    newSetId: number,
    newTask: FlashcardsLaunchTask | undefined,
    newState: UserTaskState | undefined,
    newLimits: UserTaskLimits,
  ) {
    setId.value = newSetId
    task.value = newTask
    state.value = newState
    limits.value = newLimits
    loaded.value = true
  }

  function changeTask(newTask: FlashcardsLaunchTask, newState: UserTaskState | undefined) {
    task.value = newTask
    state.value = newState
  }

  function removeTask() {
    task.value = undefined
    state.value = undefined
  }

  function $reset() {
    setId.value = undefined
    task.value = undefined
    state.value = undefined
    limits.value = DEFAULT_LIMITS
    loaded.value = false
  }

  return {
    setId,
    task,
    state,
    limits,
    loaded,
    startLoading,
    loadState,
    changeTask,
    removeTask,
    $reset,
  }
})
