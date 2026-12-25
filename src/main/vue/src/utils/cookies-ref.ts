import { ref, watch } from 'vue'

export function zoomCookieRef(load: () => number | undefined, save: (value: number) => void) {
  const zoom = ref(load())
  let saveTimeout: ReturnType<typeof setTimeout> | undefined
  watch(zoom, (newVal) => {
    clearTimeout(saveTimeout)
    if (newVal !== undefined) {
      saveTimeout = setTimeout(() => save(newVal), 1000)
    }
  })
  return zoom
}
