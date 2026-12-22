import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export const useLaunchedFlashcardsStore = defineStore('launched-flashcards', () => {
  const setId = ref<number>()
  const loadedRunId = ref<number | null>()
  const latestRunId = ref<number | null>()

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
  }

  function consume(runSetId: number, runId: number | null) {
    if (runSetId !== setId.value) return
    if (loadedRunId.value === undefined) loadedRunId.value = runId
    latestRunId.value = runId
  }

  function dismiss() {
    loadedRunId.value = latestRunId.value
  }

  function $reset() {
    setId.value = undefined
    loadedRunId.value = undefined
    latestRunId.value = undefined
  }

  return { setId, launched, loadState, consume, dismiss, $reset }
})
