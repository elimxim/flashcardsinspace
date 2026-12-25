import { ref, watch } from 'vue'
import {
  loadSelectedSetIdFromCookies,
  loadSidebarExpandedFromCookies,
  removeSelectedSetIdCookie,
  saveSelectedSetIdToCookies,
  setSidebarExpandedToCookies,
} from '@/utils/cookies.ts'

const controlPanelSidebarExpandedCookie = ref(loadSidebarExpandedFromCookies())
const selectedSetIdCookie = ref(loadSelectedSetIdFromCookies())

watch(controlPanelSidebarExpandedCookie, (newVal) => {
  setSidebarExpandedToCookies(newVal)
})


watch(selectedSetIdCookie, (newVal) => {
  if (newVal) {
    saveSelectedSetIdToCookies(newVal)
  } else {
    removeSelectedSetIdCookie()
  }
})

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

export { controlPanelSidebarExpandedCookie, selectedSetIdCookie }
