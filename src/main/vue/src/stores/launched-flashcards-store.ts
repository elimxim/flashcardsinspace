import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export const useLaunchedFlashcardsStore = defineStore('launched-flashcards', () => {
  const setId = ref<number>()
  const loadedRunId = ref<number | null>()
  const latestRunId = ref<number | null>()
  // of the latest launch only
  const launchedCount = ref(0)

  const launched = computed(
    () =>
      loadedRunId.value !== undefined &&
      latestRunId.value !== undefined &&
      latestRunId.value !== loadedRunId.value,
  )

  function loadState(newSetId: number) {
    setId.value = newSetId
    loadedRunId.value = undefined
    latestRunId.value = undefined
    launchedCount.value = 0
  }

  function consume(runSetId: number, runId: number | null, count: number) {
    if (runSetId !== setId.value) return
    if (loadedRunId.value === undefined) loadedRunId.value = runId
    latestRunId.value = runId
    launchedCount.value = count
  }

  function dismiss() {
    loadedRunId.value = latestRunId.value
  }

  function $reset() {
    setId.value = undefined
    loadedRunId.value = undefined
    latestRunId.value = undefined
    launchedCount.value = 0
  }

  return { setId, launched, launchedCount, loadState, consume, dismiss, $reset }
})
