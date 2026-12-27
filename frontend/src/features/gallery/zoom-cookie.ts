import { ref, watch } from 'vue'
import { loadCookie, saveCookie } from '@/shared/cookies.ts'

export function saveZoomCookie(name: string, value: number) {
  saveCookie(name, value.toFixed(3), 365)
}

export function loadZoomCookie(name: string): number | undefined {
  const value = parseFloat(loadCookie(name) ?? '')
  return value >= 0 && value <= 1 ? value : undefined
}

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
